package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.UserEntity
import com.example.fitnesstracker.data.repository.AuthRepository
import com.example.fitnesstracker.data.repository.ProfileUpdateResult
import com.example.fitnesstracker.util.AlarmScheduler
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.util.SettingsManager
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)
    private val userDao = AppDatabase.getInstance(application).userDao()
    private val session = SessionManager(application)
    private val settings = SettingsManager(application)

    val user: LiveData<UserEntity?> = session.userId?.let { userDao.getByIdFlow(it).asLiveData() }
        ?: MutableLiveData(null)

    val notificationsEnabled: Boolean get() = settings.notificationsEnabled
    val reminderHour: Int get() = settings.reminderHour
    val themeMode: String get() = settings.themeMode

    private val _saveResult = MutableLiveData<ProfileUpdateResult?>()
    val saveResult: LiveData<ProfileUpdateResult?> = _saveResult

    fun saveSettings(
        notificationsEnabled: Boolean, reminderHour: Int, showOnLeaderboard: Boolean, themeMode: String
    ) {
        settings.notificationsEnabled = notificationsEnabled
        settings.reminderHour = reminderHour
        settings.themeMode = themeMode
        val app = getApplication<android.app.Application>()
        if (notificationsEnabled) {
            AlarmScheduler.scheduleDailyReminder(app, reminderHour)
        } else {
            AlarmScheduler.cancel(app)
        }
        AppCompatDelegate.setDefaultNightMode(settings.nightModeFlag())

        val userId = session.userId ?: return
        val current = user.value ?: return
        viewModelScope.launch {
            _saveResult.value = repository.updateProfile(
                userId, current.username, current.weightKg, current.heightCm,
                showOnLeaderboard, session.authToken
            )
        }
    }
}
