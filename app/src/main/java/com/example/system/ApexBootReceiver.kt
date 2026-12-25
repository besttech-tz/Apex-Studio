package com.example.system

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Dedicated exported receiver strictly limited to Android system-protected broadcasts
 * so daily workout alarms automatically re-arm after device reboot, app update,
 * or exact-alarm permission grant—while keeping internal alarm trigger actions private
 * in [ApexOperationReceiver] (exported="false").
 */
class ApexBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val allowedSystemAction =
            action == Intent.ACTION_BOOT_COMPLETED ||
                action == Intent.ACTION_MY_PACKAGE_REPLACED ||
                action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        if (!allowedSystemAction) return

        runCatching {
            ApexNotificationScheduler.syncScheduledRemindersIfArmed(context)
        }
    }
}
