package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.repository.AuthRepository
import com.example.fitnesstracker.data.repository.AuthResult
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.launch

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application)
    private val session = SessionManager(application)

    private val _authState = MutableLiveData<AuthResult?>()
    val authState: LiveData<AuthResult?> = _authState

    fun register(username: String, email: String, password: String, weightKg: Double, heightCm: Double) {
        viewModelScope.launch {
            val result = repository.register(username, email, password, weightKg, heightCm)
            handleResult(result)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            val result = repository.login(email, password)
            handleResult(result)
        }
    }

    private fun handleResult(result: AuthResult) {
        if (result is AuthResult.Success) {
            session.userId = result.user.id
            session.authToken = result.user.authToken
        }
        _authState.value = result
    }
}
