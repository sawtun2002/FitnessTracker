package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Distance-based like Running/Cycling/Walking, so it extends CardioActivity too -
 * though routeCoordinates will typically stay empty (no GPS fix indoors/underwater).
 */
class SwimmingActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    distanceKm: Double,
    routeCoordinates: List<Pair<Double, Double>> = emptyList()
) : CardioActivity(id, userId, date, durationMinutes, notes, distanceKm, routeCoordinates) {

    override val activityType = ActivityType.SWIMMING

    override fun calculateCalories(userWeightKg: Double): Double {
        val met = when {
            averageSpeedKmh() < 2.0 -> 6.0
            averageSpeedKmh() < 3.0 -> 8.3
            else -> 10.0
        }
        return met * userWeightKg * (durationMinutes / 60.0)
    }

    override fun getSummary(): String =
        "Swam %.2f km in %d min (avg %.1f km/h)".format(distanceKm, durationMinutes, averageSpeedKmh())
}
