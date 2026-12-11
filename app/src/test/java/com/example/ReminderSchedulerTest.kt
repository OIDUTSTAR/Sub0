package com.example

import com.example.worker.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderSchedulerTest {

    private val zone = ZoneId.of("Asia/Kolkata")

    @Test
    fun `three day reminder schedules 3 days prior at 9am for future renewal`() {
        val nowMillis = LocalDateTime.of(2026, 11, 10, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val renewalMillis = LocalDateTime.of(2026, 11, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()

        val delay = ReminderScheduler.computeThreeDayReminderDelayMillis(
            nextRenewalDateMillis = renewalMillis,
            nowMillis = nowMillis,
            zoneId = zone
        )

        val expectedTargetMillis = LocalDateTime.of(2026, 11, 17, 9, 0).atZone(zone).toInstant().toEpochMilli()
        assertNotNull(delay)
        assertEquals(expectedTargetMillis - nowMillis, delay)
    }

    @Test
    fun `three day reminder fires immediately when already within 3 day window`() {
        val nowMillis = LocalDateTime.of(2026, 11, 17, 15, 0).atZone(zone).toInstant().toEpochMilli()
        val renewalMillis = LocalDateTime.of(2026, 11, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()

        val delay = ReminderScheduler.computeThreeDayReminderDelayMillis(
            nextRenewalDateMillis = renewalMillis,
            nowMillis = nowMillis,
            zoneId = zone
        )

        assertEquals(0L, delay)
    }

    @Test
    fun `three day reminder returns null for past renewal dates`() {
        val nowMillis = LocalDateTime.of(2026, 11, 21, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val renewalMillis = LocalDateTime.of(2026, 11, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()

        val delay = ReminderScheduler.computeThreeDayReminderDelayMillis(
            nextRenewalDateMillis = renewalMillis,
            nowMillis = nowMillis,
            zoneId = zone
        )

        assertNull(delay)
    }

    @Test
    fun `three day reminder respects quiet end hour later than 9am`() {
        val nowMillis = LocalDateTime.of(2026, 11, 10, 10, 0).atZone(zone).toInstant().toEpochMilli()
        val renewalMillis = LocalDateTime.of(2026, 11, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()

        val delay = ReminderScheduler.computeThreeDayReminderDelayMillis(
            nextRenewalDateMillis = renewalMillis,
            nowMillis = nowMillis,
            quietHoursEnabled = true,
            quietEndHour = 10L,
            zoneId = zone
        )

        val expectedTargetMillis = LocalDateTime.of(2026, 11, 17, 10, 0).atZone(zone).toInstant().toEpochMilli()
        assertNotNull(delay)
        assertTrue(delay!! > 0L)
        assertEquals(expectedTargetMillis - nowMillis, delay)
    }
}
