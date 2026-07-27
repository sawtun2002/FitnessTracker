package com.example.fitnesstracker.model

import java.util.UUID

enum class GoalType { DISTANCE_KM, DURATION_MINUTES, CALORIES, WORKOUT_COUNT }

/** ONE_TIME = classic "reach X by this deadline" goal. WEEKLY/MONTHLY recur every period. */
enum class GoalPeriod { ONE_TIME, WEEKLY, MONTHLY }

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val activityType: ActivityType?, // null = applies across all activities
    val goalType: GoalType,
    val targetValue: Double,
    var currentValue: Double = 0.0,
    val deadline: Long,
    val period: GoalPeriod = GoalPeriod.ONE_TIME,
    val createdAt: Long = System.currentTimeMillis(),
    // Consecutive prior completed periods that met the target - derived, like currentValue.
    // Not meaningful for ONE_TIME goals.
    var currentStreak: Int = 0
) {
    fun progressPercent(): Int =
        if (targetValue == 0.0) 0 else ((currentValue / targetValue) * 100).toInt().coerceIn(0, 100)

    fun isAchieved(): Boolean = currentValue >= targetValue
}
