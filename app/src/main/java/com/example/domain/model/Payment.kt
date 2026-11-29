package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class Payment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subscriptionId: String = "",
    val subscriptionName: String = "",
    val amount: Double = 0.0,
    val currency: String = CurrencyCode.INR.name,
    val paidOnMillis: Long = 0L,
    val paymentAppName: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "subscriptionId" to subscriptionId,
        "subscriptionName" to subscriptionName.trim().take(80),
        "amount" to amount.coerceIn(0.0, 10_000_000.0),
        "currency" to CurrencyCode.fromRaw(currency).name,
        "paidOnMillis" to paidOnMillis.coerceAtLeast(1L),
        "paymentAppName" to paymentAppName.trim().take(80),
        "createdAt" to FieldValue.serverTimestamp()
    )
}
