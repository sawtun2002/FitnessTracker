package com.example.fitnesstracker.data.remote

data class RegisterRequest(val username: String, val email: String, val password: String, val weightKg: Double, val heightCm: Double)
data class LoginRequest(val email: String, val password: String)
data class ForgotPasswordRequest(val email: String)
data class ResetPasswordRequest(val email: String, val code: String, val newPassword: String)
data class UpdateProfileRequest(
    val username: String,
    val weightKg: Double,
    val heightCm: Double,
    val currentPassword: String? = null,
    val newPassword: String? = null,
    val showOnLeaderboard: Boolean = true
)
data class AuthResponse(
    val success: Boolean,
    val message: String,
    val userId: String? = null,
    val token: String? = null,
    val weightKg: Double? = null,
    val heightCm: Double? = null
)

data class WorkoutDto(
    val id: String,
    val userId: String,
    val type: String,
    val dateMillis: Long,
    val durationMinutes: Int,
    val notes: String,
    val distanceKm: Double?,
    val routeJson: String?,
    val elevationGainMeters: Double?,
    val avgCadenceRpm: Int?,
    val setsJson: String?
)

data class SimpleResponse(val success: Boolean, val message: String)
data class WorkoutListResponse(val success: Boolean, val workouts: List<WorkoutDto>)

data class LeaderboardEntryDto(val username: String, val workoutCount: Int, val rank: Int? = null)
data class LeaderboardResponse(val success: Boolean, val entries: List<LeaderboardEntryDto>, val you: LeaderboardEntryDto?)
