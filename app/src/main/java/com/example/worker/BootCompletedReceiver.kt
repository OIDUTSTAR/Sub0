package com.example.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Reschedules SUB0 periodic and immediate renewal checks after device reboot or app update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ReminderScheduler.schedulePeriodicReminders(context)
            ReminderScheduler.triggerImmediateCheck(context)
        }
    }
}
