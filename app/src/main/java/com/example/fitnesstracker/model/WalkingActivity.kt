package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Sibling of RunningActivity/CyclingActivity - distance-based, so it extends
 * CardioActivity to reuse averageSpeedKmh()/averagePaceMinPerKm().
 */
class WalkingActivity(
    id: String = UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    distanceKm: Double,
    routeCoordinates: List<Pair<Double, Double>> = emptyList()
) : CardioActivity(id, userId, date, durationMinutes, notes, distanceKm, routeCoordinates) {

    override val activityType = ActivityType.WALKING

    override fun calculateCalories(userWeightKg: Double): Double {
        val met = when {
            averageSpeedKmh() < 4.0 -> 2.8
            averageSpeedKmh() < 5.5 -> 3.5
            else -> 4.3
        }
        return met * userWeightKg * (durationMinutes / 60.0)
    }

    override fun getSummary(): String =
        "Walked %.2f km in %d min (avg %.1f km/h)".format(distanceKm, durationMinutes, averageSpeedKmh())
}
