package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.repository.GoalRepository
import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.launch

class GoalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GoalRepository(application)
    private val session = SessionManager(application)

    val goals = session.userId?.let { repository.getAllForUser(it).asLiveData() }

    fun addGoal(goal: Goal) {
        viewModelScope.launch { repository.saveGoal(goal) }
    }
}
