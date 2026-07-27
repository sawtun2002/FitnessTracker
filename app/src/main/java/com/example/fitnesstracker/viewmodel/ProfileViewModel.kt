package com.example.fitnesstracker.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.UserEntity
import com.example.fitnesstracker.data.repository.AccountDeletionResult
import com.example.fitnesstracker.data.repository.AuthRepository
import com.example.fitnesstracker.data.repository.ProfileUpdateResult
import com.example.fitnesstracker.data.repository.WeightRepository
import com.example.fitnesstracker.util.DataExporter
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.launch

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)
    private val weightRepository = WeightRepository(application)
    private val userDao = AppDatabase.getInstance(application).userDao()
    private val session = SessionManager(application)

    val user: LiveData<UserEntity?> = session.userId?.let { userDao.getByIdFlow(it).asLiveData() }
        ?: MutableLiveData(null)

    private val _updateResult = MutableLiveData<ProfileUpdateResult?>()
    val updateResult: LiveData<ProfileUpdateResult?> = _updateResult

    private val _passwordResult = MutableLiveData<ProfileUpdateResult?>()
    val passwordResult: LiveData<ProfileUpdateResult?> = _passwordResult

    private val _deletionResult = MutableLiveData<AccountDeletionResult?>()
    val deletionResult: LiveData<AccountDeletionResult?> = _deletionResult

    private val _exportUri = MutableLiveData<Uri?>()
    val exportUri: LiveData<Uri?> = _exportUri

    fun updateProfile(username: String, weightKg: Double, heightCm: Double) {
        val userId = session.userId ?: return
        val previousWeightKg = user.value?.weightKg
        val showOnLeaderboard = user.value?.showOnLeaderboard ?: true
        viewModelScope.launch {
            _updateResult.value = repository.updateProfile(userId, username, weightKg, heightCm, showOnLeaderboard, session.authToken)
            if (previousWeightKg != null && previousWeightKg != weightKg) {
                weightRepository.recordWeight(userId, weightKg)
            }
        }
    }

    fun updateProfilePhoto(photoPath: String) {
        val userId = session.userId ?: return
        viewModelScope.launch {
            _updateResult.value = repository.updateProfilePhoto(userId, photoPath)
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        val userId = session.userId ?: return
        viewModelScope.launch {
            _passwordResult.value = repository.changePassword(userId, currentPassword, newPassword, session.authToken)
        }
    }

    fun logOut() = session.clear()

    fun deleteAccount(password: String) {
        val userId = session.userId ?: return
        viewModelScope.launch {
            val result = repository.deleteAccount(userId, password, session.authToken)
            if (result is AccountDeletionResult.Success) session.clear()
            _deletionResult.value = result
        }
    }

    fun exportData() {
        val userId = session.userId ?: return
        viewModelScope.launch {
            _exportUri.value = DataExporter.exportUserData(getApplication(), userId)
        }
    }
}
