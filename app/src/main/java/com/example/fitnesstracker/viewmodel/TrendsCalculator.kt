package com.example.fitnesstracker.viewmodel

import com.example.fitnesstracker.model.CardioActivity
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.WeightliftingActivity
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.PeriodUtils
import java.util.Date

data class WeeklyPoint(
    val weekStart: Date,
    val totalDistanceKm: Double,
    val totalCalories: Double,
    val totalDurationMinutes: Int,
    val workoutCount: Int
)

data class PacePoint(val weekStart: Date, val avgPaceMinPerKm: Double)

data class PersonalBest(val exerciseName: String, val bestWeightKg: Double, val reps: Int, val achievedDate: Date)

/**
 * Pure trend/history calculations, same testable-without-Android style as StatsCalculator -
 * StatsCalculator answers "how am I doing overall", this answers "how am I doing over time".
 */
object TrendsCalculator {

    /** Last [weeks] weeks (oldest -> newest, including the current in-progress week), zero-filled. */
    fun weeklyTotals(workouts: List<WorkoutActivity>, userWeightKg: Double, weeks: Int = 8): List<WeeklyPoint> {
        val buckets = workouts.groupBy { PeriodUtils.startOfWeek(it.date) }
        return weekStarts(weeks).map { weekStart ->
            val bucket = buckets[weekStart].orEmpty()
            WeeklyPoint(
                weekStart = weekStart,
                totalDistanceKm = bucket.filterIsInstance<CardioActivity>().sumOf { it.distanceKm },
                totalCalories = bucket.sumOf { it.calculateCalories(userWeightKg) },
                totalDurationMinutes = bucket.sumOf { it.durationMinutes },
                workoutCount = bucket.size
            )
        }
    }

    /**
     * Weekly pace = sum(duration)/sum(distance) across that week's cardio workouts, not an
     * average of each workout's individual pace, so a handful of very short runs can't skew
     * the week's number. Weeks with no cardio distance are omitted entirely - a "0 pace" point
     * would misleadingly look like an instant run.
     */
    fun weeklyPace(workouts: List<WorkoutActivity>, weeks: Int = 8): List<PacePoint> {
        val cardio = workouts.filterIsInstance<CardioActivity>()
        val buckets = cardio.groupBy { PeriodUtils.startOfWeek(it.date) }
        return weekStarts(weeks).mapNotNull { weekStart ->
            val bucket = buckets[weekStart].orEmpty()
            val totalDistance = bucket.sumOf { it.distanceKm }
            if (totalDistance <= 0.0) return@mapNotNull null
            val totalDuration = bucket.sumOf { it.durationMinutes }
            PacePoint(weekStart, totalDuration / totalDistance)
        }
    }

    /** Best (max-weight) set logged per exercise name, across all weightlifting sessions. */
    fun personalBests(workouts: List<WorkoutActivity>): List<PersonalBest> =
        workouts.filterIsInstance<WeightliftingActivity>()
            .flatMap { workout -> workout.sets.map { it to workout.date } }
            .groupBy { (set, _) -> set.exerciseName }
            .map { (exerciseName, entries) ->
                val (bestSet, achievedDate) = entries.maxBy { (set, _) -> set.weightKg }
                PersonalBest(exerciseName, bestSet.weightKg, bestSet.reps, achievedDate)
            }
            .sortedByDescending { it.bestWeightKg }

    private fun weekStarts(weeks: Int): List<Date> {
        val currentWeekStart = PeriodUtils.startOfWeek(Date())
        val starts = generateSequence(currentWeekStart) { PeriodUtils.previousPeriod(it, GoalPeriod.WEEKLY) }
            .take(weeks)
            .toList()
        return starts.reversed()
    }
}
