package com.example.fitnesstracker.data.local

import com.example.fitnesstracker.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

private val gson = Gson()

/** Domain object -> flat Room row. */
fun WorkoutActivity.toEntity(isSynced: Boolean = false): WorkoutEntity = when (this) {
    is RunningActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.RUNNING, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
        routeJson = gson.toJson(routeCoordinates), elevationGainMeters = elevationGainMeters,
        isSynced = isSynced
    )
    is CyclingActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.CYCLING, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
        routeJson = gson.toJson(routeCoordinates), avgCadenceRpm = avgCadenceRpm,
        isSynced = isSynced
    )
    is WeightliftingActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.WEIGHTLIFTING, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, setsJson = gson.toJson(sets),
        isSynced = isSynced
    )
    is WalkingActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.WALKING, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
        routeJson = gson.toJson(routeCoordinates), isSynced = isSynced
    )
    is SwimmingActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.SWIMMING, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
        routeJson = gson.toJson(routeCoordinates), isSynced = isSynced
    )
    is YogaActivity -> WorkoutEntity(
        id = id, userId = userId, type = ActivityType.YOGA, dateMillis = date.time,
        durationMinutes = durationMinutes, notes = notes, isSynced = isSynced
    )
    else -> throw IllegalArgumentException("Unknown WorkoutActivity subtype: ${this::class.simpleName}")
}

/** Flat Room row -> the correct domain subclass, restoring polymorphic behaviour. */
fun WorkoutEntity.toDomain(): WorkoutActivity {
    val routeType = object : TypeToken<List<Pair<Double, Double>>>() {}.type
    val setsType = object : TypeToken<List<LiftSet>>() {}.type

    return when (type) {
        ActivityType.RUNNING -> RunningActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes, distanceKm = distanceKm ?: 0.0,
            routeCoordinates = routeJson?.let { gson.fromJson(it, routeType) } ?: emptyList(),
            elevationGainMeters = elevationGainMeters ?: 0.0
        )
        ActivityType.CYCLING -> CyclingActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes, distanceKm = distanceKm ?: 0.0,
            routeCoordinates = routeJson?.let { gson.fromJson(it, routeType) } ?: emptyList(),
            avgCadenceRpm = avgCadenceRpm ?: 0
        )
        ActivityType.WEIGHTLIFTING -> WeightliftingActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes, sets = setsJson?.let { gson.fromJson(it, setsType) } ?: emptyList()
        )
        ActivityType.WALKING -> WalkingActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes, distanceKm = distanceKm ?: 0.0,
            routeCoordinates = routeJson?.let { gson.fromJson(it, routeType) } ?: emptyList()
        )
        ActivityType.SWIMMING -> SwimmingActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes, distanceKm = distanceKm ?: 0.0,
            routeCoordinates = routeJson?.let { gson.fromJson(it, routeType) } ?: emptyList()
        )
        ActivityType.YOGA -> YogaActivity(
            id = id, userId = userId, date = Date(dateMillis), durationMinutes = durationMinutes,
            notes = notes
        )
    }
}
