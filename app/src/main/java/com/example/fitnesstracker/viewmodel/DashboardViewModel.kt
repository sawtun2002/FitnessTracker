package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.repository.WorkoutRepository
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkoutRepository(application)
    private val userDao = AppDatabase.getInstance(application).userDao()
    private val session = SessionManager(application)

    val workouts = session.userId?.let { repository.getAllForUser(it).asLiveData() }

    val userWeightKg: LiveData<Double> = session.userId?.let { userId ->
        userDao.getByIdFlow(userId).map { it?.weightKg ?: DEFAULT_WEIGHT_KG }.asLiveData()
    } ?: MutableLiveData(DEFAULT_WEIGHT_KG)

    val userPhotoPath: LiveData<String?> = session.userId?.let { userId ->
        userDao.getByIdFlow(userId).map { it?.photoPath }.asLiveData()
    } ?: MutableLiveData(null)

    init {
        // Offline-first: attempt to push anything logged while disconnected.
        viewModelScope.launch { repository.syncPendingWorkouts(session.authToken) }
    }

    fun deleteWorkout(workout: WorkoutActivity) {
        viewModelScope.launch { repository.deleteWorkout(workout) }
    }

    companion object {
        // Last-resort fallback only: used if the user row is somehow missing.
        private const val DEFAULT_WEIGHT_KG = 70.0
    }
}
