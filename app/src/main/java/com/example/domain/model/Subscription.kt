package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

enum class SubscriptionCategory(val label: String) {
    STREAMING("Streaming"),
    MUSIC("Music"),
    AI_PRODUCTIVITY("AI & Work"),
    FITNESS("Fitness"),
    GAMING("Gaming"),
    CLOUD("Cloud"),
    UTILITIES("Utilities"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): SubscriptionCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class BillingCycle(val label: String, val shortLabel: String) {
    WEEKLY("Weekly", "/wk"),
    MONTHLY("Monthly", "/mo"),
    QUARTERLY("Quarterly", "/qtr"),
    YEARLY("Yearly", "/yr");

    companion object {
        fun fromRaw(raw: String?): BillingCycle =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class CurrencyCode(val symbol: String, val label: String) {
    INR("₹", "INR (₹)"),
    USD("$", "USD ($)"),
    EUR("€", "EUR (€)"),
    GBP("£", "GBP (£)");

    companion object {
        fun fromRaw(raw: String?): CurrencyCode =
            entries.firstOrNull { it.name == raw } ?: INR
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ThemeMode(val label: String) {
    DARK("Carbon Dark"),
    LIGHT("Light"),
    SYSTEM("System");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DARK
    }
}

enum class PaymentMethod(val label: String) {
    UPI("UPI"),
    CREDIT_CARD("Credit Card"),
    DEBIT_CARD("Debit Card"),
    NET_BANKING("NetBanking"),
    WALLET("Wallet"),
    APP_STORE("App Store / Play"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

@Keep
@IgnoreExtraProperties
data class Subscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = SubscriptionCategory.OTHER.name,
    val price: Double = 0.0,
    val currency: String = CurrencyCode.INR.name,
    val billingCycle: String = BillingCycle.MONTHLY.name,
    val startDateMillis: Long = 0L,
    val nextRenewalDateMillis: Long = 0L,
    @get:PropertyName("isTrial")
    @PropertyName("isTrial")
    val isTrial: Boolean = false,
    val trialEndDateMillis: Long? = null,
    val upiId: String = "",
    val cancelUrl: String = "",
    val paymentUrl: String = "",
    val domain: String = "",
    val logoUrl: String = "",
    val logoKey: String = "",
    val planName: String = "",
    val paymentMethod: String = PaymentMethod.UPI.name,
    @get:PropertyName("isUnused")
    @PropertyName("isUnused")
    val isUnused: Boolean = false,
    val notes: String = "",
    val status: String = SubscriptionStatus.ACTIVE.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val categoryEnum: SubscriptionCategory get() = SubscriptionCategory.fromRaw(category)
    val billingCycleEnum: BillingCycle get() = BillingCycle.fromRaw(billingCycle)
    val currencyEnum: CurrencyCode get() = CurrencyCode.fromRaw(currency)
    val statusEnum: SubscriptionStatus get() = SubscriptionStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)

    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to ownerUid,
            "name" to name.trim().take(80),
            "category" to categoryEnum.name,
            "price" to price.coerceIn(0.0, 10_000_000.0),
            "currency" to currencyEnum.name,
            "billingCycle" to billingCycleEnum.name,
            "startDateMillis" to startDateMillis.coerceAtLeast(0L),
            "nextRenewalDateMillis" to nextRenewalDateMillis.coerceAtLeast(0L),
            "isTrial" to isTrial,
            "trialEndDateMillis" to trialEndDateMillis,
            "upiId" to upiId.trim().take(120),
            "cancelUrl" to cancelUrl.trim().take(300),
            "paymentUrl" to paymentUrl.trim().take(300),
            "domain" to domain.trim().take(120),
            "logoUrl" to logoUrl.trim().take(300),
            "logoKey" to logoKey.trim().take(60),
            "planName" to planName.trim().take(80),
            "paymentMethod" to paymentMethodEnum.name,
            "isUnused" to isUnused,
            "notes" to notes.trim().take(500),
            "status" to statusEnum.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    fun toUpdateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "name" to name.trim().take(80),
            "category" to categoryEnum.name,
            "price" to price.coerceIn(0.0, 10_000_000.0),
            "currency" to currencyEnum.name,
            "billingCycle" to billingCycleEnum.name,
            "startDateMillis" to startDateMillis.coerceAtLeast(0L),
            "nextRenewalDateMillis" to nextRenewalDateMillis.coerceAtLeast(0L),
            "isTrial" to isTrial,
            "trialEndDateMillis" to (trialEndDateMillis ?: FieldValue.delete()),
            "upiId" to upiId.trim().take(120),
            "cancelUrl" to cancelUrl.trim().take(300),
            "paymentUrl" to paymentUrl.trim().take(300),
            "domain" to domain.trim().take(120),
            "logoUrl" to logoUrl.trim().take(300),
            "logoKey" to logoKey.trim().take(60),
            "planName" to planName.trim().take(80),
            "paymentMethod" to paymentMethodEnum.name,
            "isUnused" to isUnused,
            "notes" to notes.trim().take(500),
            "status" to statusEnum.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }
}
