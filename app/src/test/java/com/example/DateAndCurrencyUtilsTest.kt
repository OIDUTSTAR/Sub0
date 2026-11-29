package com.example

import com.example.domain.model.BillingCycle
import com.example.domain.model.CurrencyCode
import com.example.domain.model.Payment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.util.DateAndCurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateAndCurrencyUtilsTest {

    @Test
    fun `monthly and yearly equivalents compute accurately across cycles`() {
        val weekly = Subscription(price = 100.0, billingCycle = BillingCycle.WEEKLY.name, status = SubscriptionStatus.ACTIVE.name)
        val monthly = Subscription(price = 500.0, billingCycle = BillingCycle.MONTHLY.name, status = SubscriptionStatus.ACTIVE.name)
        val quarterly = Subscription(price = 900.0, billingCycle = BillingCycle.QUARTERLY.name, status = SubscriptionStatus.ACTIVE.name)
        val yearly = Subscription(price = 2400.0, billingCycle = BillingCycle.YEARLY.name, status = SubscriptionStatus.ACTIVE.name)
        val paused = Subscription(price = 999.0, billingCycle = BillingCycle.MONTHLY.name, status = SubscriptionStatus.PAUSED.name)

        assertEquals(100.0 * 52.0 / 12.0, DateAndCurrencyUtils.monthlyEquivalent(weekly), 0.01)
        assertEquals(500.0, DateAndCurrencyUtils.monthlyEquivalent(monthly), 0.01)
        assertEquals(300.0, DateAndCurrencyUtils.monthlyEquivalent(quarterly), 0.01)
        assertEquals(200.0, DateAndCurrencyUtils.monthlyEquivalent(yearly), 0.01)
        assertEquals(0.0, DateAndCurrencyUtils.monthlyEquivalent(paused), 0.01)

        assertEquals(5200.0, DateAndCurrencyUtils.yearlyEquivalent(weekly), 0.01)
        assertEquals(6000.0, DateAndCurrencyUtils.yearlyEquivalent(monthly), 0.01)
        assertEquals(3600.0, DateAndCurrencyUtils.yearlyEquivalent(quarterly), 0.01)
        assertEquals(2400.0, DateAndCurrencyUtils.yearlyEquivalent(yearly), 0.01)
        assertEquals(0.0, DateAndCurrencyUtils.yearlyEquivalent(paused), 0.01)
    }

    @Test
    fun `multi-currency conversion normalizes USD subscriptions into INR`() {
        val usdSub = Subscription(
            price = 10.0,
            currency = CurrencyCode.USD.name,
            billingCycle = BillingCycle.MONTHLY.name,
            status = SubscriptionStatus.ACTIVE.name
        )
        val inInr = DateAndCurrencyUtils.monthlyEquivalentIn(usdSub, CurrencyCode.INR)
        assertEquals(840.0, inInr, 0.01)
        assertEquals(10080.0, DateAndCurrencyUtils.yearlyEquivalentIn(usdSub, CurrencyCode.INR), 0.01)
    }

    @Test
    fun `computeInitialNextRenewal advances past dates and keeps future start dates`() {
        val today = LocalDate.of(2026, 3, 15)

        val futureStart = DateAndCurrencyUtils.localDateToMillis(LocalDate.of(2026, 4, 2))
        val futureNext = DateAndCurrencyUtils.computeInitialNextRenewal(futureStart, BillingCycle.MONTHLY, today)
        assertEquals(LocalDate.of(2026, 4, 2), DateAndCurrencyUtils.millisToLocalDate(futureNext))

        val todayStart = DateAndCurrencyUtils.localDateToMillis(today)
        val todayNext = DateAndCurrencyUtils.computeInitialNextRenewal(todayStart, BillingCycle.MONTHLY, today)
        assertEquals(LocalDate.of(2026, 4, 15), DateAndCurrencyUtils.millisToLocalDate(todayNext))

        val pastStart = DateAndCurrencyUtils.localDateToMillis(LocalDate.of(2025, 11, 31.coerceAtMost(30)))
        val pastNext = DateAndCurrencyUtils.computeInitialNextRenewal(pastStart, BillingCycle.MONTHLY, today)
        assertEquals(LocalDate.of(2026, 3, 30), DateAndCurrencyUtils.millisToLocalDate(pastNext))
    }

    @Test
    fun `advanceDateByCycle preserves anchor day 31 across February into March`() {
        val feb28 = DateAndCurrencyUtils.localDateToMillis(LocalDate.of(2026, 2, 28))
        val today = LocalDate.of(2026, 2, 28)
        val marchNext = DateAndCurrencyUtils.advanceDateByCycle(
            fromMillis = feb28,
            cycle = BillingCycle.MONTHLY,
            today = today,
            anchorDayOfMonth = 31
        )
        assertEquals(LocalDate.of(2026, 3, 31), DateAndCurrencyUtils.millisToLocalDate(marchNext))
    }

    @Test
    fun `formatEditablePrice preserves non-integer decimals cleanly`() {
        assertEquals("649", DateAndCurrencyUtils.formatEditablePrice(649.0))
        assertEquals("19.99", DateAndCurrencyUtils.formatEditablePrice(19.99))
        assertEquals("0", DateAndCurrencyUtils.formatEditablePrice(-5.0))
        assertEquals("0", DateAndCurrencyUtils.formatEditablePrice(Double.NaN))
    }

    @Test
    fun `sixMonthTrend converts logged payment currency into target currency`() {
        val nowMillis = System.currentTimeMillis()
        val subs = listOf(
            Subscription(
                id = "s1",
                price = 10.0,
                currency = CurrencyCode.USD.name,
                billingCycle = BillingCycle.MONTHLY.name,
                status = SubscriptionStatus.ACTIVE.name
            )
        )
        val payments = listOf(
            Payment(id = "p1", subscriptionId = "s1", amount = 10.0, currency = CurrencyCode.USD.name, paidOnMillis = nowMillis)
        )
        val trend = DateAndCurrencyUtils.computeSixMonthTrend(subs, payments, CurrencyCode.INR)
        assertEquals(6, trend.size)
        assertTrue(trend.last().amount >= 839.0)
    }
}
