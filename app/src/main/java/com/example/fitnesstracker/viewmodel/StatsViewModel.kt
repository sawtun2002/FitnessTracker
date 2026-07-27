package com.example.fitnesstracker.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asLiveData
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.repository.WeightEntry
import com.example.fitnesstracker.data.repository.WeightRepository
import com.example.fitnesstracker.data.repository.WorkoutRepository
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.util.SessionManager
import kotlinx.coroutines.flow.combine

data class StatsUiState(
    val totalWorkouts: Int,
    val totalCalories: Int,
    val totalDistanceKm: Double,
    val caloriesByDayOfWeek: Map<Int, Double>, // Calendar.DAY_OF_WEEK -> kcal
    val countByType: Map<ActivityType, Int>,
    val insight: String,
    val weeklyTotals: List<WeeklyPoint>,
    val weeklyPace: List<PacePoint>,
    val personalBests: List<PersonalBest>,
    val weightHistory: List<WeightEntry>
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkoutRepository(application)
    private val weightRepository = WeightRepository(application)
    private val userDao = AppDatabase.getInstance(application).userDao()
    private val session = SessionManager(application)

    val uiState = session.userId?.let { userId ->
        combine(
            repository.getAllForUser(userId),
            userDao.getByIdFlow(userId),
            weightRepository.getAllForUser(userId)
        ) { workouts, user, weightHistory ->
            StatsCalculator.buildState(workouts, user?.weightKg ?: DEFAULT_WEIGHT_KG, weightHistory)
        }.asLiveData()
    }

    companion object {
        // Last-resort fallback only: used if the user row is somehow missing.
        private const val DEFAULT_WEIGHT_KG = 70.0
    }
}
