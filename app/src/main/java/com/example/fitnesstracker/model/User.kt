package com.example.fitnesstracker.model

data class User(
    val id: String,
    val username: String,
    val email: String,
    val weightKg: Double,
    val heightCm: Double,
    val dateJoined: Long = System.currentTimeMillis()
)
