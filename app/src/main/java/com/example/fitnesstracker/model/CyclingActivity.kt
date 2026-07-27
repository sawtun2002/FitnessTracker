package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Sibling of RunningActivity - also extends CardioActivity, demonstrating that
 * multiple concrete classes can specialise the same parent differently while
 * still sharing its core logic (distance/pace/speed calculations).
 */
class CyclingActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    distanceKm: Double,
    routeCoordinates: List<Pair<Double, Double>> = emptyList(),
    val avgCadenceRpm: Int = 0
) : CardioActivity(id, userId, date, durationMinutes, notes, distanceKm, routeCoordinates) {

    override val activityType = ActivityType.CYCLING

    override fun calculateCalories(userWeightKg: Double): Double {
        val met = when {
            averageSpeedKmh() < 16.0 -> 6.0
            averageSpeedKmh() < 20.0 -> 8.0
            averageSpeedKmh() < 25.0 -> 10.0
            else -> 12.0
        }
        return met * userWeightKg * (durationMinutes / 60.0)
    }

    override fun getSummary(): String =
        "Cycled %.2f km in %d min (avg %.1f km/h)".format(distanceKm, durationMinutes, averageSpeedKmh())
}
