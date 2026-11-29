package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "preferences",
    val userId: String = "",
    val displayName: String = "",
    val monthlyBudget: Double = 5000.0,
    val currency: String = CurrencyCode.INR.name,
    val preferredPayAppPackage: String = "",
    val preferredPayAppName: String = "",
    val reminderDays: Long = 3L,
    val trialAlertsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Long = 22L,
    val quietEndHour: Long = 8L,
    val themeMode: String = ThemeMode.DARK.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val currencyEnum: CurrencyCode get() = CurrencyCode.fromRaw(currency)
    val themeModeEnum: ThemeMode get() = ThemeMode.fromRaw(themeMode)

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "displayName" to displayName.trim().take(80),
        "monthlyBudget" to monthlyBudget.coerceIn(0.0, 100_000_000.0),
        "currency" to currencyEnum.name,
        "preferredPayAppPackage" to preferredPayAppPackage.trim().take(160),
        "preferredPayAppName" to preferredPayAppName.trim().take(80),
        "reminderDays" to reminderDays.coerceIn(1L, 3L),
        "trialAlertsEnabled" to trialAlertsEnabled,
        "quietHoursEnabled" to quietHoursEnabled,
        "quietStartHour" to quietStartHour.coerceIn(0L, 23L),
        "quietEndHour" to quietEndHour.coerceIn(0L, 23L),
        "themeMode" to themeModeEnum.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.trim().take(80),
        "monthlyBudget" to monthlyBudget.coerceIn(0.0, 100_000_000.0),
        "currency" to currencyEnum.name,
        "preferredPayAppPackage" to preferredPayAppPackage.trim().take(160),
        "preferredPayAppName" to preferredPayAppName.trim().take(80),
        "reminderDays" to reminderDays.coerceIn(1L, 3L),
        "trialAlertsEnabled" to trialAlertsEnabled,
        "quietHoursEnabled" to quietHoursEnabled,
        "quietStartHour" to quietStartHour.coerceIn(0L, 23L),
        "quietEndHour" to quietEndHour.coerceIn(0L, 23L),
        "themeMode" to themeModeEnum.name,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
