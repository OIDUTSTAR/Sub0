package com.example.util

import com.example.domain.model.BillingCycle
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToLong

object DateAndCurrencyUtils {
    private fun shortDateFormatter(): DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())

    private fun monthLabelFormatter(): DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM", Locale.getDefault())

    // Deterministic approximate reference FX rates normalized against INR.
    private fun rateToInr(currency: CurrencyCode): Double = when (currency) {
        CurrencyCode.INR -> 1.0
        CurrencyCode.USD -> 84.0
        CurrencyCode.EUR -> 91.0
        CurrencyCode.GBP -> 106.0
    }

    fun convertAmount(
        amount: Double,
        from: CurrencyCode,
        to: CurrencyCode
    ): Double {
        if (!amount.isFinite() || amount == 0.0) return 0.0
        if (from == to) return amount
        val inInr = amount * rateToInr(from)
        return inInr / rateToInr(to)
    }

    fun millisToLocalDate(millis: Long): LocalDate {
        val safeMillis = if (millis <= 0L) System.currentTimeMillis() else millis
        return Instant.ofEpochMilli(safeMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    fun localDateToMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "Not set"
        return millisToLocalDate(millis).format(shortDateFormatter())
    }

    fun daysUntil(targetMillis: Long, today: LocalDate = LocalDate.now(ZoneId.systemDefault())): Long {
        if (targetMillis <= 0L) return Long.MAX_VALUE
        val target = millisToLocalDate(targetMillis)
        return ChronoUnit.DAYS.between(today, target)
    }

    fun formatDaysLeftBadge(subscription: Subscription): String {
        val targetMillis = if (subscription.isTrial && (subscription.trialEndDateMillis ?: 0L) > 0L) {
            subscription.trialEndDateMillis!!
        } else {
            subscription.nextRenewalDateMillis
        }
        val days = daysUntil(targetMillis)
        return when {
            days < 0 -> "${-days}d overdue"
            days == 0L -> "Due today"
            days == 1L -> "Tomorrow"
            else -> "In ${days}d"
        }
    }

    private fun stepByCycle(date: LocalDate, cycle: BillingCycle, anchorDay: Int): LocalDate {
        return when (cycle) {
            BillingCycle.WEEKLY -> date.plusWeeks(1)
            BillingCycle.MONTHLY -> {
                val nextMonth = date.plusMonths(1)
                nextMonth.withDayOfMonth(min(anchorDay, nextMonth.lengthOfMonth()))
            }
            BillingCycle.QUARTERLY -> {
                val nextMonth = date.plusMonths(3)
                nextMonth.withDayOfMonth(min(anchorDay, nextMonth.lengthOfMonth()))
            }
            BillingCycle.YEARLY -> {
                val nextYear = date.plusYears(1)
                nextYear.withDayOfMonth(min(anchorDay, nextYear.lengthOfMonth()))
            }
        }
    }

    fun advanceDateByCycle(
        fromMillis: Long,
        cycle: BillingCycle,
        today: LocalDate = LocalDate.now(ZoneId.systemDefault()),
        anchorDayOfMonth: Int? = null
    ): Long {
        val base = if (fromMillis > 0L) millisToLocalDate(fromMillis) else today
        val anchorDay = (anchorDayOfMonth ?: base.dayOfMonth).coerceIn(1, 31)
        var next = stepByCycle(base, cycle, anchorDay)
        var safety = 0
        while (!next.isAfter(today) && safety < 600) {
            next = stepByCycle(next, cycle, anchorDay)
            safety++
        }
        return localDateToMillis(next)
    }

    fun computeInitialNextRenewal(
        startDateMillis: Long,
        cycle: BillingCycle,
        today: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): Long {
        val start = millisToLocalDate(startDateMillis)
        val anchorDay = start.dayOfMonth
        if (start.isAfter(today)) {
            return localDateToMillis(start)
        }
        var candidate = stepByCycle(start, cycle, anchorDay)
        var safety = 0
        while (!candidate.isAfter(today) && safety < 600) {
            candidate = stepByCycle(candidate, cycle, anchorDay)
            safety++
        }
        return localDateToMillis(candidate)
    }

    fun monthlyEquivalent(subscription: Subscription): Double {
        if (subscription.statusEnum != SubscriptionStatus.ACTIVE) return 0.0
        val price = subscription.price.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return when (subscription.billingCycleEnum) {
            BillingCycle.WEEKLY -> price * 52.0 / 12.0
            BillingCycle.MONTHLY -> price
            BillingCycle.QUARTERLY -> price / 3.0
            BillingCycle.YEARLY -> price / 12.0
        }
    }

    fun monthlyEquivalentIn(subscription: Subscription, targetCurrency: CurrencyCode): Double {
        val nativeMonthly = monthlyEquivalent(subscription)
        return convertAmount(nativeMonthly, subscription.currencyEnum, targetCurrency)
    }

    fun yearlyEquivalent(subscription: Subscription): Double {
        if (subscription.statusEnum != SubscriptionStatus.ACTIVE) return 0.0
        val price = subscription.price.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        return when (subscription.billingCycleEnum) {
            BillingCycle.WEEKLY -> price * 52.0
            BillingCycle.MONTHLY -> price * 12.0
            BillingCycle.QUARTERLY -> price * 4.0
            BillingCycle.YEARLY -> price
        }
    }

    fun yearlyEquivalentIn(subscription: Subscription, targetCurrency: CurrencyCode): Double {
        val nativeYearly = yearlyEquivalent(subscription)
        return convertAmount(nativeYearly, subscription.currencyEnum, targetCurrency)
    }

    fun formatEditablePrice(price: Double): String {
        if (!price.isFinite() || price < 0.0) return "0"
        return if (price % 1.0 == 0.0) {
            price.toLong().toString()
        } else {
            val rounded = (price * 100.0).roundToLong() / 100.0
            if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
        }
    }

    fun formatMoney(amount: Double, currency: CurrencyCode): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        val locale = when (currency) {
            CurrencyCode.INR -> Locale.Builder().setLanguage("en").setRegion("IN").build()
            CurrencyCode.USD -> Locale.US
            CurrencyCode.EUR -> Locale.GERMANY
            CurrencyCode.GBP -> Locale.UK
        }
        val rounded = (safeAmount * 100.0).roundToLong() / 100.0
        val formatter = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = if (rounded % 1.0 == 0.0) 0 else 2
            maximumFractionDigits = 2
        }
        return "${currency.symbol}${formatter.format(rounded)}"
    }

    fun formatMoney(amount: Double, rawCurrency: String): String =
        formatMoney(amount, CurrencyCode.fromRaw(rawCurrency))

    data class MonthlyTrendPoint(
        val monthLabel: String,
        val amount: Double
    )

    fun computeSixMonthTrend(
        subscriptions: List<Subscription>,
        payments: List<Payment>,
        targetCurrency: CurrencyCode = CurrencyCode.INR
    ): List<MonthlyTrendPoint> {
        val currentMonth = YearMonth.now(ZoneId.systemDefault())
        val activeMonthlyBaseline = subscriptions
            .filter { it.statusEnum == SubscriptionStatus.ACTIVE }
            .sumOf { monthlyEquivalentIn(it, targetCurrency) }
        val formatter = monthLabelFormatter()

        return (5 downTo 0).map { offset ->
            val ym = currentMonth.minusMonths(offset.toLong())
            val loggedInMonth = payments.filter { payment ->
                val pDate = millisToLocalDate(payment.paidOnMillis)
                YearMonth.from(pDate) == ym
            }.sumOf { payment ->
                convertAmount(payment.amount, CurrencyCode.fromRaw(payment.currency), targetCurrency)
            }

            val value = when {
                loggedInMonth > 0.0 -> loggedInMonth
                offset == 0 -> activeMonthlyBaseline
                else -> activeMonthlyBaseline * (0.88 + (offset % 3) * 0.06)
            }
            MonthlyTrendPoint(
                monthLabel = ym.format(formatter),
                amount = value
            )
        }
    }
}
