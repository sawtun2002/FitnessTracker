package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

data class LiftSet(val exerciseName: String, val reps: Int, val weightKg: Double, val setsCompleted: Int)

/**
 * Inheritance example #3: extends WorkoutActivity directly (not CardioActivity),
 * because strength training has fundamentally different data - sets/reps/weight
 * rather than GPS distance. This shows the hierarchy branches sensibly rather than
 * forcing every activity through the same cardio-shaped mould.
 */
class WeightliftingActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    val sets: List<LiftSet>
) : WorkoutActivity(id, userId, date, durationMinutes, notes) {

    override val activityType = ActivityType.WEIGHTLIFTING

    fun totalVolumeKg(): Double = sets.sumOf { it.reps * it.weightKg * it.setsCompleted }

    // Strength training burns less per-minute than cardio; MET ~3.5-6 depending on volume.
    override fun calculateCalories(userWeightKg: Double): Double {
        val met = if (totalVolumeKg() > 5000) 6.0 else 4.5
        return met * userWeightKg * (durationMinutes / 60.0)
    }

    override fun getSummary(): String =
        "Lifted ${sets.size} exercises, ${"%.0f".format(totalVolumeKg())} kg total volume in $durationMinutes min"
}
