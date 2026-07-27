package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.local.toDomain
import com.example.fitnesstracker.data.local.toEntity
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.RetrofitClient
import com.example.fitnesstracker.data.remote.toDto
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.NetworkUtil
import com.example.fitnesstracker.widget.StreakWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Task 1(a) offline-accessibility, made real: the UI only ever talks to this class,
 * which only ever reads from/writes to Room. Network sync happens underneath,
 * opportunistically, so logging a workout works identically with or without a
 * connection - the RecyclerView / ViewModel layer doesn't need to know or care.
 *
 * dao/api are constructor params (defaulted to the real singletons) rather than
 * looked up internally, so tests can substitute fakes without a DI framework. Same
 * reasoning for onDataChanged - it touches AppWidgetManager, a real Android service
 * plain JVM unit tests can't call, so it's swappable for a no-op in tests.
 */
class WorkoutRepository(
    context: Context,
    private val dao: WorkoutDao = AppDatabase.getInstance(context).workoutDao(),
    private val api: FitnessApiService = RetrofitClient.api,
    private val onDataChanged: (Context) -> Unit = { ctx -> StreakWidgetProvider.requestUpdate(ctx) }
) {

    private val appContext = context.applicationContext

    fun getAllForUser(userId: String): Flow<List<WorkoutActivity>> =
        dao.getAllForUser(userId).map { list -> list.map { it.toDomain() } }

    fun getByType(userId: String, type: ActivityType): Flow<List<WorkoutActivity>> =
        dao.getByType(userId, type).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): WorkoutActivity? = withContext(Dispatchers.IO) {
        dao.getById(id)?.toDomain()
    }

    /** Always saves locally first (instant, offline-safe), then tries to sync. */
    suspend fun logWorkout(workout: WorkoutActivity, authToken: String?) = withContext(Dispatchers.IO) {
        dao.insert(workout.toEntity(isSynced = false))
        if (authToken != null) trySyncOne(workout.id, authToken)
        onDataChanged(appContext)
    }

    suspend fun deleteWorkout(workout: WorkoutActivity) = withContext(Dispatchers.IO) {
        dao.delete(workout.toEntity())
        onDataChanged(appContext)
    }

    /** Called on app start / connectivity-restored to push anything logged offline. */
    suspend fun syncPendingWorkouts(authToken: String?) = withContext(Dispatchers.IO) {
        if (authToken == null || !NetworkUtil.isOnline(appContext)) return@withContext
        dao.getUnsyncedWorkouts().forEach { entity ->
            try {
                val response = api.addWorkout(entity.toDto(), authToken)
                if (response.isSuccessful) dao.markSynced(entity.id)
            } catch (_: Exception) {
                // Stay unsynced - will retry on next connectivity-restored event.
            }
        }
    }

    private suspend fun trySyncOne(workoutId: String, authToken: String) {
        if (!NetworkUtil.isOnline(appContext)) return
        try {
            val entity = dao.getById(workoutId) ?: return
            val response = api.addWorkout(entity.toDto(), authToken)
            if (response.isSuccessful) dao.markSynced(workoutId)
        } catch (_: Exception) {
            // Silently leave isSynced = false; syncPendingWorkouts() will retry later.
        }
    }
}
