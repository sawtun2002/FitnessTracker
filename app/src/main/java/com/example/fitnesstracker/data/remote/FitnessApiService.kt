package com.example.fitnesstracker.data.remote

import retrofit2.Response
import retrofit2.http.*

/**
 * Maps 1:1 onto the PHP scripts in /backend/api. Every endpoint returns JSON;
 * auth endpoints return a token that's attached as a header on subsequent calls.
 */
interface FitnessApiService {

    @POST("register.php")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("login.php")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("update_profile.php")
    suspend fun updateProfile(@Body request: UpdateProfileRequest, @Header("Authorization") token: String): Response<SimpleResponse>

    @GET("get_workouts.php")
    suspend fun getWorkouts(@Query("userId") userId: String, @Header("Authorization") token: String): Response<WorkoutListResponse>

    @POST("add_workout.php")
    suspend fun addWorkout(@Body workout: WorkoutDto, @Header("Authorization") token: String): Response<SimpleResponse>

    @POST("delete_workout.php")
    suspend fun deleteWorkout(@Query("id") id: String, @Header("Authorization") token: String): Response<SimpleResponse>

    @POST("delete_account.php")
    suspend fun deleteAccount(@Header("Authorization") token: String): Response<SimpleResponse>

    @POST("forgot_password.php")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<SimpleResponse>

    @POST("reset_password.php")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<SimpleResponse>

    @GET("leaderboard.php")
    suspend fun getLeaderboard(@Query("days") days: Int, @Header("Authorization") token: String): Response<LeaderboardResponse>
}
