package com.example.fitnesstracker.model

import java.util.Date

/**
 * Inheritance example #1: CardioActivity extends WorkoutActivity.
 *
 * Running and Cycling share GPS-derived data (distance, route, average pace) that
 * weightlifting has no use for. Rather than duplicating that logic in both classes,
 * it lives once here and both subclasses inherit it - classic "extract common
 * behaviour up the hierarchy" reuse.
 */
abstract class CardioActivity(
    id: String = java.util.UUID.randomUUID().toString(),
    userId: String,
    date: Date = Date(),
    durationMinutes: Int,
    notes: String = "",
    val distanceKm: Double,
    val routeCoordinates: List<Pair<Double, Double>> = emptyList() // lat/lng breadcrumb trail
) : WorkoutActivity(id, userId, date, durationMinutes, notes) {

    /** km per hour, derived from inherited + own state - shared by Running & Cycling. */
    fun averageSpeedKmh(): Double =
        if (durationMinutes == 0) 0.0 else distanceKm / (durationMinutes / 60.0)

    /** minutes per km - common "pace" metric used by both cardio subtypes. */
    fun averagePaceMinPerKm(): Double =
        if (distanceKm == 0.0) 0.0 else durationMinutes / distanceKm
}
