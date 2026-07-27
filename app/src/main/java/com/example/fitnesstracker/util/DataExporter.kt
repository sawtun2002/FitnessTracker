package com.example.fitnesstracker.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.repository.GoalRepository
import com.example.fitnesstracker.data.repository.WorkoutRepository
import com.example.fitnesstracker.model.CardioActivity
import com.example.fitnesstracker.model.WeightliftingActivity
import com.example.fitnesstracker.model.WorkoutActivity
import com.google.gson.GsonBuilder
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * GDPR Art. 20 (right to portability): bundles a user's own data as human-readable
 * JSON. Deliberately excludes passwordHash/authToken - this is the user's data
 * to take with them, not their credentials.
 */
object DataExporter {

    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    suspend fun exportUserData(context: Context, userId: String): Uri {
        val user = AppDatabase.getInstance(context).userDao().getById(userId)
        val workouts = WorkoutRepository(context).getAllForUser(userId).first()
        val goals = GoalRepository(context).getAllForUser(userId).first()

        val export = mapOf(
            "profile" to mapOf(
                "username" to user?.username,
                "email" to user?.email,
                "weightKg" to user?.weightKg,
                "heightCm" to user?.heightCm,
                "dateJoined" to user?.dateJoined?.let { isoFormat.format(Date(it)) }
            ),
            "workouts" to workouts.map { it.toExportMap() },
            "goals" to goals.map { goal ->
                mapOf(
                    "activityType" to goal.activityType?.name,
                    "goalType" to goal.goalType.name,
                    "targetValue" to goal.targetValue,
                    "currentValue" to goal.currentValue,
                    "deadline" to isoFormat.format(Date(goal.deadline))
                )
            }
        )

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "fitness_tracker_export.json")
        file.writeText(gson.toJson(export))

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun WorkoutActivity.toExportMap(): Map<String, Any?> {
        val base = mutableMapOf<String, Any?>(
            "type" to activityType.name,
            "date" to isoFormat.format(date),
            "durationMinutes" to durationMinutes,
            "notes" to notes
        )
        when (this) {
            is CardioActivity -> {
                base["distanceKm"] = distanceKm
                base["routeCoordinates"] = routeCoordinates
            }
            is WeightliftingActivity -> base["sets"] = sets
        }
        return base
    }
}
