package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.repository.AuthRepository
import com.example.fitnesstracker.data.repository.PasswordResetResult
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)

    private val _requestCodeResult = MutableLiveData<PasswordResetResult?>()
    val requestCodeResult: LiveData<PasswordResetResult?> = _requestCodeResult

    private val _resetResult = MutableLiveData<PasswordResetResult?>()
    val resetResult: LiveData<PasswordResetResult?> = _resetResult

    fun requestCode(email: String) {
        viewModelScope.launch { _requestCodeResult.value = repository.requestPasswordReset(email) }
    }

    fun resetPassword(email: String, code: String, newPassword: String) {
        viewModelScope.launch { _resetResult.value = repository.resetPassword(email, code, newPassword) }
    }
}
