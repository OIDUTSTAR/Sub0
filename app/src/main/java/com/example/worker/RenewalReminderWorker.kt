package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.Sub0Application
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserSettings
import com.example.util.DateAndCurrencyUtils
import com.example.util.NotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

class RenewalReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? Sub0Application ?: return Result.success()
        val container = app.container
        val prefsStore = container.localPrefsStore

        val currentUser = Firebase.auth.currentUser
        val isGuest = prefsStore.isGuestModeSnapshot()

        val (subscriptions, settings) = try {
            if (currentUser != null) {
                val uid = currentUser.uid
                val subsQuery = container.firestore
                    .collection("users").document(uid).collection("subscriptions")
                val subsSnap = try {
                    subsQuery.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                        subsQuery.get(Source.CACHE).await()
                    } else {
                        throw e
                    }
                }
                val subs = subsSnap.toObjects(
                    Subscription::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val settingsRef = container.firestore
                    .collection("users").document(uid).collection("settings")
                    .document("preferences")
                val settingsSnap = try {
                    settingsRef.get().await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                        runCatching { settingsRef.get(Source.CACHE).await() }.getOrNull()
                    } else {
                        throw e
                    }
                }
                val userSettings = settingsSnap?.toObject(
                    UserSettings::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserSettings()
                subs to userSettings
            } else if (isGuest) {
                val subs = container.guestDao.getAllSubscriptionsOnce().map { it.toDomain() }
                val userSettings = prefsStore.getGuestSettingsSnapshot()
                subs to userSettings
            } else {
                return Result.success()
            }
        } catch (_: Exception) {
            return Result.retry()
        }

        val targetSubscriptionId = inputData.getString(KEY_SUBSCRIPTION_ID)
        val forceThreeDay = inputData.getBoolean(KEY_FORCE_THREE_DAY, false)

        if (targetSubscriptionId == null) {
            ReminderScheduler.syncSubscriptionThreeDayReminders(
                context = applicationContext,
                subscriptions = subscriptions,
                settings = settings
            )
        }

        if (isInQuietHours(settings)) {
            val delayMinutes = minutesUntilQuietEnd(settings)
            ReminderScheduler.scheduleAfterQuietHours(applicationContext, delayMinutes)
            return Result.success()
        }

        val uidScope = currentUser?.uid ?: "guest"

        // Always support 3-day-prior reminders alongside 1-day and day-of (0-day) milestones.
        val maxWindow = settings.reminderDays.coerceIn(1L, 3L)
        val activeStages = buildSet {
            add(0L)
            add(1L)
            add(3L)
            if (maxWindow >= 2L) add(maxWindow)
            if (forceThreeDay) add(3L)
        }

        val targetSubscriptions = subscriptions
            .filter { it.statusEnum == SubscriptionStatus.ACTIVE }
            .let { active ->
                if (!targetSubscriptionId.isNullOrBlank()) {
                    active.filter { it.id == targetSubscriptionId }
                } else {
                    active
                }
            }

        for (sub in targetSubscriptions) {
            if (sub.isTrial && settings.trialAlertsEnabled && (sub.trialEndDateMillis ?: 0L) > 0L) {
                val trialTarget = sub.trialEndDateMillis!!
                val trialDays = DateAndCurrencyUtils.daysUntil(trialTarget)
                if (trialDays in activeStages) {
                    val stageKey = "${uidScope}_trial_${sub.id}_${trialTarget}_d$trialDays"
                    if (!prefsStore.hasSentReminderForStage(stageKey)) {
                        val whenText = when (trialDays) {
                            0L -> "ends today"
                            1L -> "ends tomorrow"
                            else -> "ends in $trialDays days"
                        }
                        NotificationHelper.showRenewalNotification(
                            context = applicationContext,
                            subscriptionId = sub.id,
                            title = "${sub.name} trial $whenText",
                            body = "Cancel or pay ${DateAndCurrencyUtils.formatMoney(sub.price, sub.currency)} before auto-charge.",
                            stageTag = "trial_d$trialDays"
                        )
                        prefsStore.markReminderSentForStage(stageKey)
                    }
                    continue
                }
            }

            val renewalTarget = sub.nextRenewalDateMillis
            val renewalDays = DateAndCurrencyUtils.daysUntil(renewalTarget)
            if (renewalDays in activeStages) {
                val stageKey = "${uidScope}_renew_${sub.id}_${renewalTarget}_d$renewalDays"
                if (!prefsStore.hasSentReminderForStage(stageKey)) {
                    val whenText = when (renewalDays) {
                        0L -> "is due today"
                        1L -> "renews tomorrow"
                        else -> "renews in $renewalDays days"
                    }
                    NotificationHelper.showRenewalNotification(
                        context = applicationContext,
                        subscriptionId = sub.id,
                        title = "${sub.name} $whenText",
                        body = "Renewal on ${DateAndCurrencyUtils.formatDate(renewalTarget)} · ${DateAndCurrencyUtils.formatMoney(sub.price, sub.currency)} via ${sub.paymentMethodEnum.label}.",
                        stageTag = "renew_d$renewalDays"
                    )
                    prefsStore.markReminderSentForStage(stageKey)
                }
            }
        }

        return Result.success()
    }

    private fun isInQuietHours(settings: UserSettings): Boolean {
        if (!settings.quietHoursEnabled) return false
        val currentHour = LocalTime.now().hour.toLong()
        val start = settings.quietStartHour.coerceIn(0L, 23L)
        val end = settings.quietEndHour.coerceIn(0L, 23L)
        return if (start <= end) {
            currentHour in start until end
        } else {
            currentHour >= start || currentHour < end
        }
    }

    private fun minutesUntilQuietEnd(settings: UserSettings): Long {
        val now = LocalDateTime.now()
        val endHour = settings.quietEndHour.coerceIn(0L, 23L).toInt()
        var target = now.withHour(endHour).withMinute(5).withSecond(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMinutes().coerceAtLeast(15L)
    }

    companion object {
        const val KEY_SUBSCRIPTION_ID = "subscription_id"
        const val KEY_FORCE_THREE_DAY = "force_three_day"
    }
}
