package com.example.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val PERIODIC_WORK_NAME = "sub0_periodic_renewal_check"
    private const val IMMEDIATE_WORK_NAME = "sub0_immediate_renewal_check"
    private const val DEFERRED_MORNING_WORK_NAME = "sub0_deferred_morning_renewal_check"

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
}
