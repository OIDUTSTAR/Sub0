package com.example.domain.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CatalogServicePlan(
    val planName: String = "",
    val priceInr: Double = 0.0,
    val billingCycle: String = BillingCycle.MONTHLY.name
) {
    val billingCycleEnum: BillingCycle get() = BillingCycle.fromRaw(billingCycle)
}

@Keep
@IgnoreExtraProperties
data class CatalogService(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = SubscriptionCategory.OTHER.name,
    val domain: String = "",
    val logoUrl: String = "",
    val brandColorHex: String = "#C8FF2E",
    val defaultPriceInr: Double = 0.0,
    val defaultCycle: String = BillingCycle.MONTHLY.name,
    val plans: List<CatalogServicePlan> = emptyList(),
    val cancelUrl: String = "",
    val paymentUrl: String = "",
    val upiId: String = ""
) {
    val categoryEnum: SubscriptionCategory get() = SubscriptionCategory.fromRaw(category)
    val defaultCycleEnum: BillingCycle get() = BillingCycle.fromRaw(defaultCycle)

    val brandColor: Color
        get() = parseHexColor(brandColorHex) ?: Color(0xFFC8FF2E)

    val shortBadge: String
        get() = name.trim().take(1).uppercase().ifBlank { "S" }

    companion object {
        fun parseHexColor(hex: String): Color? {
            val cleaned = hex.trim().removePrefix("#")
            return try {
                when (cleaned.length) {
                    6 -> Color(("FF$cleaned").toLong(16))
                    8 -> Color(cleaned.toLong(16))
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
