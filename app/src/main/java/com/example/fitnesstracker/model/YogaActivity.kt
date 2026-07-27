package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Duration-only, like WeightliftingActivity - no GPS distance, no sets/reps.
 * Extends WorkoutActivity directly rather than CardioActivity.
 */
class YogaActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = ""
) : WorkoutActivity(id, userId, date, durationMinutes, notes) {

    override val activityType = ActivityType.YOGA

    // Hatha/vinyasa-style average MET.
    override fun calculateCalories(userWeightKg: Double): Double =
        3.0 * userWeightKg * (durationMinutes / 60.0)

    override fun getSummary(): String = "Did $durationMinutes min of yoga"
}
