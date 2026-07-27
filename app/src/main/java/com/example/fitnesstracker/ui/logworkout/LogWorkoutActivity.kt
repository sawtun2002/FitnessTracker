package com.example.fitnesstracker.ui.logworkout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.fitnesstracker.R
import com.example.fitnesstracker.databinding.ActivityLogWorkoutBinding
import com.example.fitnesstracker.model.*
import com.example.fitnesstracker.util.LocationHelper
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.viewmodel.LogWorkoutViewModel
import java.util.Date
import java.util.UUID

class LogWorkoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLogWorkoutBinding
    private val viewModel: LogWorkoutViewModel by viewModels()
    private lateinit var locationHelper: LocationHelper
    private lateinit var session: SessionManager

    private var isTracking = false
    private var trackedDistanceKm = 0.0

    // Non-null only when editing an existing workout - preserved on save so the
    // upsert (Room REPLACE-on-conflict) overwrites the original row instead of
    // creating a duplicate.
    private var editingWorkoutId: String? = null
    private var editingDate: Date? = null
    private var editingRouteCoordinates: List<Pair<Double, Double>> = emptyList()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) beginGpsTracking() else Toast.makeText(this, "Location permission needed for GPS tracking", Toast.LENGTH_SHORT).show() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLogWorkoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        locationHelper = LocationHelper(this)

        binding.activityTypeChips.setOnCheckedStateChangeListener { _, _ -> updateVisibleFields() }
        updateVisibleFields()

        binding.gpsTrackButton.setOnClickListener { toggleGpsTracking() }
        binding.saveButton.setOnClickListener { saveWorkout() }

        intent.getStringExtra(EXTRA_WORKOUT_ID)?.let { id ->
            viewModel.loadWorkout(id) { workout -> workout?.let { populateFieldsForEdit(it) } }
        }
    }

    private fun populateFieldsForEdit(workout: WorkoutActivity) {
        editingWorkoutId = workout.id
        editingDate = workout.date
        binding.screenTitle.text = getString(com.example.fitnesstracker.R.string.edit_workout)

        when (workout.activityType) {
            ActivityType.RUNNING -> binding.chipRunning.isChecked = true
            ActivityType.CYCLING -> binding.chipCycling.isChecked = true
            ActivityType.WEIGHTLIFTING -> binding.chipWeightlifting.isChecked = true
            ActivityType.SWIMMING -> binding.chipSwimming.isChecked = true
            ActivityType.YOGA -> binding.chipYoga.isChecked = true
            ActivityType.WALKING -> binding.chipWalking.isChecked = true
        }
        updateVisibleFields()

        binding.durationInput.setText(workout.durationMinutes.toString())
        binding.notesInput.setText(workout.notes)

        if (workout is CardioActivity) {
            binding.distanceInput.setText("%.2f".format(workout.distanceKm))
            editingRouteCoordinates = workout.routeCoordinates
            if (editingRouteCoordinates.size >= 2) {
                binding.routePreviewView.visibility = android.view.View.VISIBLE
                binding.routePreviewView.setRoute(editingRouteCoordinates)
            }
        }
        if (workout is WeightliftingActivity) {
            val setEntry = workout.sets.firstOrNull()
            binding.exerciseNameInput.setText(setEntry?.exerciseName ?: "")
            binding.setsInput.setText(setEntry?.setsCompleted?.toString() ?: "")
            binding.repsInput.setText(setEntry?.reps?.toString() ?: "")
            binding.liftWeightInput.setText(setEntry?.weightKg?.toString() ?: "")
        }
    }

    private fun updateVisibleFields() {
        val isLifting = binding.chipWeightlifting.isChecked
        val isYoga = binding.chipYoga.isChecked
        val isDistanceBased = !isLifting && !isYoga
        binding.cardioFieldsGroup.visibility = if (isDistanceBased) android.view.View.VISIBLE else android.view.View.GONE
        binding.liftingFieldsGroup.visibility = if (isLifting) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun toggleGpsTracking() {
        if (isTracking) {
            stopGpsTracking()
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            beginGpsTracking()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun stopGpsTracking() {
        locationHelper.stopTracking()
        isTracking = false
        binding.gpsTrackButton.text = getString(com.example.fitnesstracker.R.string.start_gps_tracking)
    }

    override fun onStop() {
        super.onStop()
        // Otherwise leaving mid-recording (Back/Home) leaves FusedLocationProviderClient
        // polling at high accuracy indefinitely, draining battery in the background.
        if (isTracking) stopGpsTracking()
    }

    private fun beginGpsTracking() {
        isTracking = true
        binding.gpsTrackButton.text = getString(com.example.fitnesstracker.R.string.stop_gps_tracking)
        binding.gpsStatusText.visibility = android.view.View.VISIBLE

        locationHelper.startTracking { distanceKm, _ ->
            trackedDistanceKm = distanceKm
            binding.distanceInput.setText("%.2f".format(distanceKm))
            binding.gpsStatusText.text = "Tracking: %.2f km".format(distanceKm)
        }
    }

    private fun saveWorkout() {
        val userId = session.userId ?: return
        val duration = binding.durationInput.text.toString().toIntOrNull()
        if (duration == null || duration <= 0) {
            Toast.makeText(this, "Enter a valid duration", Toast.LENGTH_SHORT).show()
            return
        }
        val notes = binding.notesInput.text.toString()
        val id = editingWorkoutId ?: UUID.randomUUID().toString()
        val date = editingDate ?: Date()

        val workout: WorkoutActivity = when {
            binding.chipRunning.isChecked -> RunningActivity(
                id = id, date = date, userId = userId, durationMinutes = duration, notes = notes,
                distanceKm = binding.distanceInput.text.toString().toDoubleOrNull() ?: 0.0,
                routeCoordinates = locationHelper.route.toList().ifEmpty { editingRouteCoordinates }
            )
            binding.chipCycling.isChecked -> CyclingActivity(
                id = id, date = date, userId = userId, durationMinutes = duration, notes = notes,
                distanceKm = binding.distanceInput.text.toString().toDoubleOrNull() ?: 0.0,
                routeCoordinates = locationHelper.route.toList().ifEmpty { editingRouteCoordinates }
            )
            binding.chipSwimming.isChecked -> SwimmingActivity(
                id = id, date = date, userId = userId, durationMinutes = duration, notes = notes,
                distanceKm = binding.distanceInput.text.toString().toDoubleOrNull() ?: 0.0,
                routeCoordinates = locationHelper.route.toList().ifEmpty { editingRouteCoordinates }
            )
            binding.chipWalking.isChecked -> WalkingActivity(
                id = id, date = date, userId = userId, durationMinutes = duration, notes = notes,
                distanceKm = binding.distanceInput.text.toString().toDoubleOrNull() ?: 0.0,
                routeCoordinates = locationHelper.route.toList().ifEmpty { editingRouteCoordinates }
            )
            binding.chipYoga.isChecked -> YogaActivity(id = id, date = date, userId = userId, durationMinutes = duration, notes = notes)
            else -> {
                val setEntry = LiftSet(
                    exerciseName = binding.exerciseNameInput.text.toString().ifBlank { "Exercise" },
                    reps = binding.repsInput.text.toString().toIntOrNull() ?: 0,
                    weightKg = binding.liftWeightInput.text.toString().toDoubleOrNull() ?: 0.0,
                    setsCompleted = binding.setsInput.text.toString().toIntOrNull() ?: 0
                )
                WeightliftingActivity(id = id, date = date, userId = userId, durationMinutes = duration, notes = notes, sets = listOf(setEntry))
            }
        }

        if (isTracking) stopGpsTracking()

        viewModel.saveWorkout(workout) {
            val message = if (editingWorkoutId != null) "Workout updated" else "Workout saved"
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            finish()
        }
    }

    companion object {
        const val EXTRA_WORKOUT_ID = "workout_id"
    }
}
