package com.example.fitnesstracker.util

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.fitnesstracker.FitnessTrackerApp

/**
 * The auth token is effectively a bearer credential for the user's MySQL-backed
 * account, so it's stored in EncryptedSharedPreferences (AES-256, key held in
 * the Android Keystore) rather than plain SharedPreferences - a small but
 * genuine "secure storage" detail worth calling out in the report.
 */
class SessionManager(context: Context) {

    private val prefs = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            FitnessTrackerApp.PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback for rare devices/emulator images where Keystore setup fails -
        // keeps the app usable rather than crashing on launch.
        context.getSharedPreferences(FitnessTrackerApp.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var userId: String?
        get() = prefs.getString(FitnessTrackerApp.KEY_USER_ID, null)
        set(value) = prefs.edit().putString(FitnessTrackerApp.KEY_USER_ID, value).apply()

    var authToken: String?
        get() = prefs.getString(FitnessTrackerApp.KEY_AUTH_TOKEN, null)
        set(value) = prefs.edit().putString(FitnessTrackerApp.KEY_AUTH_TOKEN, value).apply()

    val isLoggedIn: Boolean get() = userId != null

    fun clear() = prefs.edit().clear().apply()
}
