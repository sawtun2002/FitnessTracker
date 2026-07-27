package com.example.fitnesstracker.model

import java.util.Date
import java.util.UUID

/**
 * Root of the workout inheritance hierarchy.
 *
 * Encapsulation: fields are private/protected with controlled access via constructor
 * params and computed properties - subclasses cannot corrupt shared state directly.
 *
 * Abstraction: calculateCalories() and getSummary() are abstract - every concrete
 * activity type MUST define its own calorie model and summary, but callers
 * (e.g. the RecyclerView adapter, the stats screen) only ever need to know about
 * WorkoutActivity, not the concrete subtype. This is polymorphism in action.
 */
abstract class WorkoutActivity(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val date: Date = Date(),
    val durationMinutes: Int,
    var notes: String = ""
) {
    /** Every subtype must define how calories are estimated for its activity type. */
    abstract fun calculateCalories(userWeightKg: Double): Double

    /** Human readable one-line summary, overridden per subtype for the dashboard list. */
    abstract fun getSummary(): String

    /** Shared by every activity type - the label shown as a RecyclerView row icon/tag. */
    abstract val activityType: ActivityType

    open fun isEligibleForSync(): Boolean = true
}

/**
 * Every value has a matching *Activity class (see WalkingActivity, SwimmingActivity,
 * YogaActivity alongside Running/Cycling/Weightlifting), a case in
 * WorkoutMapper.kt's toEntity()/toDomain(), and a chip in activity_log_workout.xml.
 */
enum class ActivityType {
    RUNNING, CYCLING, WEIGHTLIFTING, SWIMMING, YOGA, WALKING
}
