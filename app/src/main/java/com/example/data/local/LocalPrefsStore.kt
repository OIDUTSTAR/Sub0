package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.CurrencyCode
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sub0DataStore: DataStore<Preferences> by preferencesDataStore(name = "sub0_prefs")

class LocalPrefsStore(private val context: Context) {
    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_COMPLETED_QUICK_PICK = booleanPreferencesKey("has_completed_quick_pick")
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")

        val DISPLAY_NAME = stringPreferencesKey("guest_display_name")
        val MONTHLY_BUDGET = doublePreferencesKey("guest_monthly_budget")
        val CURRENCY = stringPreferencesKey("guest_currency")
        val PREFERRED_PAY_PKG = stringPreferencesKey("guest_preferred_pay_pkg")
        val PREFERRED_PAY_NAME = stringPreferencesKey("guest_preferred_pay_name")
        val REMINDER_DAYS = longPreferencesKey("guest_reminder_days")
        val TRIAL_ALERTS = booleanPreferencesKey("guest_trial_alerts")
        val QUIET_HOURS = booleanPreferencesKey("guest_quiet_hours")
        val QUIET_START = longPreferencesKey("guest_quiet_start")
        val QUIET_END = longPreferencesKey("guest_quiet_end")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val SENT_REMINDER_STAGES = stringSetPreferencesKey("sent_reminder_stages")
        val PENDING_SIGN_IN_EMAIL = stringPreferencesKey("pending_sign_in_email")
    }

    val hasCompletedOnboarding: Flow<Boolean> = context.sub0DataStore.data.map {
        it[Keys.HAS_COMPLETED_ONBOARDING] ?: false
    }

    val hasCompletedQuickPick: Flow<Boolean> = context.sub0DataStore.data.map {
        it[Keys.HAS_COMPLETED_QUICK_PICK] ?: false
    }

    val isGuestMode: Flow<Boolean> = context.sub0DataStore.data.map {
        it[Keys.IS_GUEST_MODE] ?: false
    }

    val appThemeMode: Flow<ThemeMode> = context.sub0DataStore.data.map {
        ThemeMode.fromRaw(it[Keys.THEME_MODE])
    }

    val guestSettingsFlow: Flow<UserSettings> = context.sub0DataStore.data.map { prefs ->
        UserSettings(
            id = "preferences",
            userId = "guest",
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Guest",
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 5000.0,
            currency = prefs[Keys.CURRENCY] ?: CurrencyCode.INR.name,
            preferredPayAppPackage = prefs[Keys.PREFERRED_PAY_PKG] ?: "",
            preferredPayAppName = prefs[Keys.PREFERRED_PAY_NAME] ?: "",
            reminderDays = (prefs[Keys.REMINDER_DAYS] ?: 3L).coerceIn(1L, 3L),
            trialAlertsEnabled = prefs[Keys.TRIAL_ALERTS] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: true,
            quietStartHour = prefs[Keys.QUIET_START] ?: 22L,
            quietEndHour = prefs[Keys.QUIET_END] ?: 8L,
            themeMode = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        )
    }

    suspend fun getGuestSettingsSnapshot(): UserSettings = guestSettingsFlow.first()
    suspend fun isGuestModeSnapshot(): Boolean = isGuestMode.first()
    suspend fun getAppThemeModeSnapshot(): ThemeMode = appThemeMode.first()
    suspend fun getPendingSignInEmailSnapshot(): String? =
        context.sub0DataStore.data.first()[Keys.PENDING_SIGN_IN_EMAIL]?.takeIf { it.isNotBlank() }

    suspend fun setPendingSignInEmail(email: String?) {
        context.sub0DataStore.edit { prefs ->
            val cleaned = email?.trim().orEmpty()
            if (cleaned.isEmpty()) {
                prefs.remove(Keys.PENDING_SIGN_IN_EMAIL)
            } else {
                prefs[Keys.PENDING_SIGN_IN_EMAIL] = cleaned
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.sub0DataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    suspend fun setQuickPickCompleted(completed: Boolean) {
        context.sub0DataStore.edit { it[Keys.HAS_COMPLETED_QUICK_PICK] = completed }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.sub0DataStore.edit { it[Keys.IS_GUEST_MODE] = enabled }
    }

    suspend fun setAppThemeMode(themeMode: ThemeMode) {
        context.sub0DataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun saveGuestSettings(settings: UserSettings) {
        context.sub0DataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = settings.displayName.ifBlank { "Guest" }
            prefs[Keys.MONTHLY_BUDGET] = settings.monthlyBudget
            prefs[Keys.CURRENCY] = settings.currencyEnum.name
            prefs[Keys.PREFERRED_PAY_PKG] = settings.preferredPayAppPackage
            prefs[Keys.PREFERRED_PAY_NAME] = settings.preferredPayAppName
            prefs[Keys.REMINDER_DAYS] = settings.reminderDays.coerceIn(1L, 3L)
            prefs[Keys.TRIAL_ALERTS] = settings.trialAlertsEnabled
            prefs[Keys.QUIET_HOURS] = settings.quietHoursEnabled
            prefs[Keys.QUIET_START] = settings.quietStartHour
            prefs[Keys.QUIET_END] = settings.quietEndHour
            prefs[Keys.THEME_MODE] = settings.themeModeEnum.name
        }
    }

    suspend fun hasSentReminderForStage(stageKey: String): Boolean {
        val sent = context.sub0DataStore.data.first()[Keys.SENT_REMINDER_STAGES].orEmpty()
        return stageKey in sent
    }

    suspend fun markReminderSentForStage(stageKey: String) {
        context.sub0DataStore.edit { prefs ->
            val current = prefs[Keys.SENT_REMINDER_STAGES].orEmpty().toMutableList()
            if (stageKey !in current) {
                current.add(stageKey)
            }
            prefs[Keys.SENT_REMINDER_STAGES] = current.takeLast(150).toSet()
        }
    }
}
