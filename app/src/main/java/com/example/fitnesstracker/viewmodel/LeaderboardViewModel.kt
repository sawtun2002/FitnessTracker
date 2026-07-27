package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.repository.LeaderboardRepository
import com.example.fitnesstracker.data.repository.LeaderboardResult
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.launch

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LeaderboardRepository(application)
    private val session = SessionManager(application)

    private val _result = MutableLiveData<LeaderboardResult>()
    val result: LiveData<LeaderboardResult> = _result

    fun load(days: Int = 7) {
        viewModelScope.launch {
            _result.value = repository.fetchLeaderboard(days, session.authToken)
        }
    }
}
