package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.repository.WorkoutRepository
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.launch

class LogWorkoutViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkoutRepository(application)
    private val session = SessionManager(application)

    fun saveWorkout(workout: WorkoutActivity, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.logWorkout(workout, session.authToken)
            onDone()
        }
    }

    fun loadWorkout(id: String, onLoaded: (WorkoutActivity?) -> Unit) {
        viewModelScope.launch { onLoaded(repository.getById(id)) }
    }
}
