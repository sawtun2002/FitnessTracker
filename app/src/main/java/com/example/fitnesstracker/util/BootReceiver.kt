package com.example.fitnesstracker.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * AlarmManager.setRepeating alarms don't survive a device reboot - the OS
 * clears them - so the daily reminder needs to be re-armed here, otherwise it
 * silently stops firing until the user happens to reopen the app.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (SessionManager(context).isLoggedIn && SettingsManager(context).notificationsEnabled) {
            AlarmScheduler.scheduleDailyReminder(context, SettingsManager(context).reminderHour)
        }
    }
}
