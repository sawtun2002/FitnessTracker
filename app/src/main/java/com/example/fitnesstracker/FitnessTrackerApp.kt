package com.example.fitnesstracker

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import com.example.fitnesstracker.util.SettingsManager

class FitnessTrackerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        // Must happen before any Activity is created, or the first screen flashes the
        // wrong theme before recreating into the user's chosen one.
        AppCompatDelegate.setDefaultNightMode(SettingsManager(this).nightModeFlag())
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "fitness_reminders",
                "Workout Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Reminders to log workouts and goal achievement alerts" }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val PREFS_NAME = "fitness_tracker_prefs"
        const val KEY_USER_ID = "user_id"
        const val KEY_AUTH_TOKEN = "auth_token"

        lateinit var instance: FitnessTrackerApp
            private set
    }
}
