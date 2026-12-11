package com.example.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.domain.model.UserSettings
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val PERIODIC_WORK_NAME = "sub0_periodic_renewal_check"
    private const val IMMEDIATE_WORK_NAME = "sub0_immediate_renewal_check"
    private const val DEFERRED_MORNING_WORK_NAME = "sub0_deferred_morning_renewal_check"
    private const val THREE_DAY_WORK_PREFIX = "sub0_3day_reminder_"
    const val TAG_THREE_DAY_REMINDER = "sub0_3day_reminder"

    fun schedulePeriodicReminders(context: Context) {
        val request = PeriodicWorkRequestBuilder<RenewalReminderWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val request = OneTimeWorkRequestBuilder<RenewalReminderWorker>()
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleAfterQuietHours(context: Context, delayMinutes: Long) {
        val safeDelay = delayMinutes.coerceIn(5L, 720L)
        val request = OneTimeWorkRequestBuilder<RenewalReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            DEFERRED_MORNING_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleThreeDayReminder(
        context: Context,
        subscription: Subscription,
        settings: UserSettings = UserSettings()
    ) {
        if (subscription.id.isBlank()) return
        if (subscription.statusEnum != SubscriptionStatus.ACTIVE) {
            cancelSubscriptionReminders(context, subscription.id)
            return
        }

        val delayMillis = computeThreeDayReminderDelayMillis(
            nextRenewalDateMillis = subscription.nextRenewalDateMillis,
            nowMillis = System.currentTimeMillis(),
            quietHoursEnabled = settings.quietHoursEnabled,
            quietEndHour = settings.quietEndHour
        ) ?: run {
            cancelSubscriptionReminders(context, subscription.id)
            return
        }

        val request = OneTimeWorkRequestBuilder<RenewalReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    RenewalReminderWorker.KEY_SUBSCRIPTION_ID to subscription.id,
                    RenewalReminderWorker.KEY_FORCE_THREE_DAY to true
                )
            )
            .addTag(TAG_THREE_DAY_REMINDER)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "$THREE_DAY_WORK_PREFIX${subscription.id}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelSubscriptionReminders(context: Context, subscriptionId: String) {
        if (subscriptionId.isBlank()) return
        WorkManager.getInstance(context).cancelUniqueWork("$THREE_DAY_WORK_PREFIX$subscriptionId")
    }

    fun syncSubscriptionThreeDayReminders(
        context: Context,
        subscriptions: List<Subscription>,
        settings: UserSettings = UserSettings()
    ) {
        subscriptions.forEach { subscription ->
            if (subscription.statusEnum == SubscriptionStatus.ACTIVE) {
                scheduleThreeDayReminder(context, subscription, settings)
            } else {
                cancelSubscriptionReminders(context, subscription.id)
            }
        }
    }

    fun computeThreeDayReminderDelayMillis(
        nextRenewalDateMillis: Long,
        nowMillis: Long,
        quietHoursEnabled: Boolean = true,
        quietEndHour: Long = 8L,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (nextRenewalDateMillis <= 0L) return null
        val renewalDate = Instant.ofEpochMilli(nextRenewalDateMillis).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val daysRemaining = ChronoUnit.DAYS.between(today, renewalDate)
        if (daysRemaining < 0L) return null

        val targetHour = if (quietHoursEnabled) {
            maxOf(9, quietEndHour.coerceIn(0L, 23L).toInt())
        } else {
            9
        }
        val threeDaysBeforeDate = renewalDate.minusDays(3L)
        val targetMillis = threeDaysBeforeDate
            .atTime(targetHour, 0)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()

        return if (targetMillis <= nowMillis) {
            if (daysRemaining in 0L..3L) 0L else null
        } else {
            targetMillis - nowMillis
        }
    }
}
