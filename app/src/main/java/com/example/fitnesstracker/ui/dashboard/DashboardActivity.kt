package com.example.fitnesstracker.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import android.Manifest
import android.content.pm.PackageManager
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.example.fitnesstracker.R
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.util.AlarmScheduler
import com.example.fitnesstracker.util.ImageUtil
import com.example.fitnesstracker.databinding.ActivityDashboardBinding
import com.example.fitnesstracker.ui.goals.GoalsActivity
import com.example.fitnesstracker.ui.leaderboard.LeaderboardActivity
import com.example.fitnesstracker.ui.logworkout.LogWorkoutActivity
import com.example.fitnesstracker.ui.profile.ProfileActivity
import com.example.fitnesstracker.ui.stats.StatsActivity
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.util.SettingsManager
import com.example.fitnesstracker.viewmodel.DashboardViewModel

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var adapter: WorkoutAdapter
    private var profileAvatarImageView: ImageView? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) applyReminderSetting() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        adapter = WorkoutAdapter(
            onClick = { workout ->
                startActivity(
                    Intent(this, LogWorkoutActivity::class.java)
                        .putExtra(LogWorkoutActivity.EXTRA_WORKOUT_ID, workout.id)
                )
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            },
            onLongClick = { workout -> confirmDeleteWorkout(workout) }
        )

        binding.workoutRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.workoutRecyclerView.adapter = adapter

        viewModel.userWeightKg.observe(this) { weight ->
            adapter.userWeightKg = weight
            adapter.notifyDataSetChanged()
        }

        viewModel.userPhotoPath.observe(this) { path ->
            profileAvatarImageView?.let { ImageUtil.loadCircularAvatar(it, path, R.drawable.ic_profile) }
        }

        viewModel.workouts?.observe(this) { list ->
            adapter.submitList(list)
            binding.emptyStateText.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }

        binding.fabAddWorkout.setOnClickListener {
            startActivity(Intent(this, LogWorkoutActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            applyReminderSetting()
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                com.example.fitnesstracker.R.id.nav_stats -> {
                    startActivity(Intent(this, StatsActivity::class.java))
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    true
                }
                com.example.fitnesstracker.R.id.nav_goals -> {
                    startActivity(Intent(this, GoalsActivity::class.java))
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    true
                }
                com.example.fitnesstracker.R.id.nav_leaderboard -> {
                    startActivity(Intent(this, LeaderboardActivity::class.java))
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    true
                }
                else -> true
            }
        }
    }

    private fun applyReminderSetting() {
        val settings = SettingsManager(this)
        if (settings.notificationsEnabled) {
            AlarmScheduler.scheduleDailyReminder(this, settings.reminderHour)
        } else {
            AlarmScheduler.cancel(this)
        }
    }

    private fun confirmDeleteWorkout(workout: WorkoutActivity) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_workout_confirm_title)
            .setMessage(R.string.delete_workout_confirm_message)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteWorkout(workout) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (!SessionManager(this).isLoggedIn) finish()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.dashboard_menu, menu)

        val avatarView = menu.findItem(R.id.action_profile).actionView
            ?.findViewById<ImageView>(R.id.profileAvatarImage)
        avatarView?.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
        avatarView?.let { ImageUtil.loadCircularAvatar(it, viewModel.userPhotoPath.value, R.drawable.ic_profile) }
        profileAvatarImageView = avatarView

        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        if (item.itemId == R.id.action_settings) {
            startActivity(Intent(this, com.example.fitnesstracker.ui.settings.SettingsActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
