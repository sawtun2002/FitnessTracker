package com.example.fitnesstracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fitnesstracker.model.ActivityType

/**
 * Room needs a flat, simple table shape. Our domain model (WorkoutActivity and its
 * subclasses) is a rich OOP hierarchy for the app logic/report - so this entity is a
 * DB-shaped projection of that hierarchy, with `type` as discriminator and
 * type-specific fields left nullable. WorkoutMapper.kt converts between the two,
 * keeping the OOP design intact everywhere except this persistence boundary.
 */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: ActivityType,
    val dateMillis: Long,
    val durationMinutes: Int,
    val notes: String,

    // Cardio-specific (Running / Cycling)
    val distanceKm: Double? = null,
    val routeJson: String? = null,        // JSON-encoded List<Pair<Double,Double>>
    val elevationGainMeters: Double? = null, // Running only
    val avgCadenceRpm: Int? = null,          // Cycling only

    // Weightlifting-specific
    val setsJson: String? = null,          // JSON-encoded List<LiftSet>

    // Sync bookkeeping - offline-first: rows are written locally immediately,
    // then pushed to the PHP/MySQL backend when connectivity allows.
    val isSynced: Boolean = false
)
