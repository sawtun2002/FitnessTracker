package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Inheritance example #2: RunningActivity extends CardioActivity (which itself
 * extends WorkoutActivity) - a two-level hierarchy.
 *
 * Reuses distanceKm, averageSpeedKmh(), averagePaceMinPerKm() from CardioActivity
 * for free, and only adds what's unique to running: elevation gain.
 * Polymorphism: overrides calculateCalories(), getSummary() and activityType with
 * running-specific behaviour, but a List<WorkoutActivity> can hold this alongside
 * CyclingActivity/WeightliftingActivity and the caller doesn't need to care which.
 */
class RunningActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    distanceKm: Double,
    routeCoordinates: List<Pair<Double, Double>> = emptyList(),
    val elevationGainMeters: Double = 0.0
) : CardioActivity(id, userId, date, durationMinutes, notes, distanceKm, routeCoordinates) {

    override val activityType = ActivityType.RUNNING

    // MET-based estimate for running, adjusted slightly for elevation gain.
    override fun calculateCalories(userWeightKg: Double): Double {
        val met = when {
            averageSpeedKmh() < 8.0 -> 8.3
            averageSpeedKmh() < 11.0 -> 9.8
            averageSpeedKmh() < 13.0 -> 11.0
            else -> 12.8
        }
        val elevationBonus = elevationGainMeters * 0.02
        return (met * userWeightKg * (durationMinutes / 60.0)) + elevationBonus
    }

    override fun getSummary(): String =
        "Ran %.2f km in %d min (avg pace %.1f min/km)".format(distanceKm, durationMinutes, averagePaceMinPerKm())
}
