package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.GoalDao
import com.example.fitnesstracker.data.local.GoalEntity
import com.example.fitnesstracker.data.local.UserDao
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.local.toDomain
import com.example.fitnesstracker.model.CardioActivity
import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.PeriodUtils
import com.example.fitnesstracker.widget.StreakWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.Date

// dao is a constructor param (defaulted to the real singleton) rather than looked
// up internally, so tests can substitute a fake without a DI framework. Same reasoning
// for onDataChanged - it touches AppWidgetManager, a real Android service plain JVM
// unit tests can't call, so it's swappable for a no-op in tests.
class GoalRepository(
    context: Context,
    private val dao: GoalDao = AppDatabase.getInstance(context).goalDao(),
    private val workoutDao: WorkoutDao = AppDatabase.getInstance(context).workoutDao(),
    private val userDao: UserDao = AppDatabase.getInstance(context).userDao(),
    private val onDataChanged: (Context) -> Unit = { ctx -> StreakWidgetProvider.requestUpdate(ctx) }
) {
    private val appContext = context.applicationContext

    /**
     * currentValue is derived here, not stored - it's recomputed from the user's
     * actual logged workouts every time either changes, so progress always
     * reflects reality instead of needing every workout mutation site to
     * remember to separately update each affected goal.
     */
    fun getAllForUser(userId: String): Flow<List<Goal>> =
        combine(
            dao.getAllForUser(userId),
            workoutDao.getAllForUser(userId),
            userDao.getByIdFlow(userId)
        ) { goalEntities, workoutEntities, user ->
            val workouts = workoutEntities.map { it.toDomain() }
            val weightKg = user?.weightKg ?: DEFAULT_WEIGHT_KG
            goalEntities.map { entity ->
                val (currentValue, streak) = computeProgress(entity, workouts, weightKg)
                Goal(
                    id = entity.id, userId = entity.userId, activityType = entity.activityType,
                    goalType = entity.goalType, targetValue = entity.targetValue,
                    currentValue = currentValue,
                    deadline = entity.deadline, period = entity.period, createdAt = entity.createdAt,
                    currentStreak = streak
                )
            }
        }

    suspend fun saveGoal(goal: Goal) = withContext(Dispatchers.IO) {
        dao.insert(
            GoalEntity(
                goal.id, goal.userId, goal.activityType, goal.goalType, goal.targetValue,
                goal.currentValue, goal.deadline, goal.period, goal.createdAt
            )
        )
        onDataChanged(appContext)
    }

    /**
     * currentValue: for ONE_TIME goals, summed across the goal's whole lifetime (unchanged
     * behavior). For WEEKLY/MONTHLY, summed within the current in-progress period only, so
     * progress resets each period instead of accumulating forever.
     *
     * currentStreak: only meaningful for WEEKLY/MONTHLY - the number of consecutive prior
     * *completed* periods (not counting the current one, which isn't over yet) whose total
     * met targetValue. Walking stops at the first miss or once it reaches the period the
     * goal was created in.
     */
    private fun computeProgress(
        entity: GoalEntity,
        workouts: List<WorkoutActivity>,
        userWeightKg: Double
    ): Pair<Double, Int> {
        val relevant = workouts.filter { entity.activityType == null || it.activityType == entity.activityType }
        return when (entity.period) {
            GoalPeriod.ONE_TIME -> sumFor(relevant, entity.goalType, userWeightKg) to 0
            GoalPeriod.WEEKLY -> periodProgress(relevant, entity, userWeightKg, PeriodUtils::startOfWeek)
            GoalPeriod.MONTHLY -> periodProgress(relevant, entity, userWeightKg, PeriodUtils::startOfMonth)
        }
    }

    private fun periodProgress(
        relevant: List<WorkoutActivity>,
        entity: GoalEntity,
        userWeightKg: Double,
        periodStart: (Date) -> Date
    ): Pair<Double, Int> {
        val buckets = relevant.groupBy { periodStart(it.date).time }
        val currentPeriodStart = periodStart(Date())
        val currentValue = sumFor(buckets[currentPeriodStart.time].orEmpty(), entity.goalType, userWeightKg)

        val createdAtPeriodStart = periodStart(Date(entity.createdAt))
        var streak = 0
        var cursor = PeriodUtils.previousPeriod(currentPeriodStart, entity.period)
        while (cursor.time >= createdAtPeriodStart.time) {
            val bucketValue = sumFor(buckets[cursor.time].orEmpty(), entity.goalType, userWeightKg)
            if (bucketValue < entity.targetValue) break
            streak++
            cursor = PeriodUtils.previousPeriod(cursor, entity.period)
        }
        return currentValue to streak
    }

    private fun sumFor(workouts: List<WorkoutActivity>, goalType: GoalType, userWeightKg: Double): Double =
        when (goalType) {
            GoalType.DISTANCE_KM -> workouts.filterIsInstance<CardioActivity>().sumOf { it.distanceKm }
            GoalType.DURATION_MINUTES -> workouts.sumOf { it.durationMinutes.toDouble() }
            GoalType.CALORIES -> workouts.sumOf { it.calculateCalories(userWeightKg) }
            GoalType.WORKOUT_COUNT -> workouts.size.toDouble()
        }

    companion object {
        // Last-resort fallback only: used if the user row is somehow missing.
        private const val DEFAULT_WEIGHT_KG = 70.0
    }
}
