package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Payment
import com.example.domain.model.PaymentMethod
import com.example.domain.model.Subscription
import java.util.UUID

@Entity(tableName = "guest_subscriptions")
data class GuestSubscriptionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val name: String,
    val category: String,
    val price: Double,
    val currency: String,
    val billingCycle: String,
    val startDateMillis: Long,
    val nextRenewalDateMillis: Long,
    val isTrial: Boolean,
    val trialEndDateMillis: Long?,
    val upiId: String,
    val cancelUrl: String,
    val paymentUrl: String = "",
    val domain: String = "",
    val logoUrl: String = "",
    val logoKey: String,
    val planName: String = "",
    val paymentMethod: String = PaymentMethod.UPI.name,
    val isUnused: Boolean = false,
    val notes: String,
    val status: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): Subscription = Subscription(
        id = id,
        userId = "guest",
        name = name,
        category = category,
        price = price,
        currency = currency,
        billingCycle = billingCycle,
        startDateMillis = startDateMillis,
        nextRenewalDateMillis = nextRenewalDateMillis,
        isTrial = isTrial,
        trialEndDateMillis = trialEndDateMillis,
        upiId = upiId,
        cancelUrl = cancelUrl,
        paymentUrl = paymentUrl,
        domain = domain,
        logoUrl = logoUrl,
        logoKey = logoKey,
        planName = planName,
        paymentMethod = paymentMethod,
        isUnused = isUnused,
        notes = notes,
        status = status
    )

    companion object {
        fun fromDomain(sub: Subscription): GuestSubscriptionEntity = GuestSubscriptionEntity(
            id = sub.id.ifBlank { UUID.randomUUID().toString().replace("-", "") },
            name = sub.name,
            category = sub.categoryEnum.name,
            price = sub.price,
            currency = sub.currencyEnum.name,
            billingCycle = sub.billingCycleEnum.name,
            startDateMillis = sub.startDateMillis,
            nextRenewalDateMillis = sub.nextRenewalDateMillis,
            isTrial = sub.isTrial,
            trialEndDateMillis = sub.trialEndDateMillis,
            upiId = sub.upiId,
            cancelUrl = sub.cancelUrl,
            paymentUrl = sub.paymentUrl,
            domain = sub.domain,
            logoUrl = sub.logoUrl,
            logoKey = sub.logoKey,
            planName = sub.planName,
            paymentMethod = sub.paymentMethodEnum.name,
            isUnused = sub.isUnused,
            notes = sub.notes,
            status = sub.statusEnum.name
        )
    }
}

@Entity(tableName = "guest_payments")
data class GuestPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString().replace("-", ""),
    val subscriptionId: String,
    val subscriptionName: String,
    val amount: Double,
    val currency: String,
    val paidOnMillis: Long,
    val paymentAppName: String
) {
    fun toDomain(): Payment = Payment(
        id = id,
        userId = "guest",
        subscriptionId = subscriptionId,
        subscriptionName = subscriptionName,
        amount = amount,
        currency = currency,
        paidOnMillis = paidOnMillis,
        paymentAppName = paymentAppName
    )

    companion object {
        fun fromDomain(payment: Payment): GuestPaymentEntity = GuestPaymentEntity(
            id = payment.id.ifBlank { UUID.randomUUID().toString().replace("-", "") },
            subscriptionId = payment.subscriptionId,
            subscriptionName = payment.subscriptionName,
            amount = payment.amount,
            currency = payment.currency,
            paidOnMillis = payment.paidOnMillis,
            paymentAppName = payment.paymentAppName
        )
    }
}
