package com.example.fitnesstracker.data.remote

import com.example.fitnesstracker.data.local.WorkoutEntity
import com.example.fitnesstracker.model.ActivityType

fun WorkoutEntity.toDto(): WorkoutDto = WorkoutDto(
    id = id, userId = userId, type = type.name, dateMillis = dateMillis,
    durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
    routeJson = routeJson, elevationGainMeters = elevationGainMeters,
    avgCadenceRpm = avgCadenceRpm, setsJson = setsJson
)

fun WorkoutDto.toEntity(isSynced: Boolean = true): WorkoutEntity = WorkoutEntity(
    id = id, userId = userId, type = ActivityType.valueOf(type), dateMillis = dateMillis,
    durationMinutes = durationMinutes, notes = notes, distanceKm = distanceKm,
    routeJson = routeJson, elevationGainMeters = elevationGainMeters,
    avgCadenceRpm = avgCadenceRpm, setsJson = setsJson, isSynced = isSynced
)
