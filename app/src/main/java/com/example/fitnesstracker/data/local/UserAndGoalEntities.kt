package com.example.fitnesstracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val email: String,
    val passwordHash: String, // never store plaintext - see PasswordUtil
    val weightKg: Double,
    val heightCm: Double,
    val dateJoined: Long,
    val authToken: String? = null, // set after successful login against the PHP backend
    val photoPath: String? = null, // absolute path to a JPEG in app-private storage; local-only, not synced to the backend
    val showOnLeaderboard: Boolean = true
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val activityType: ActivityType?,
    val goalType: GoalType,
    val targetValue: Double,
    val currentValue: Double,
    val deadline: Long,
    val period: GoalPeriod = GoalPeriod.ONE_TIME,
    val createdAt: Long = 0L
)
