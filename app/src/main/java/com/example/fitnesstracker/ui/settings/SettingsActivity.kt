package com.example.fitnesstracker.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.ProfileUpdateResult
import com.example.fitnesstracker.databinding.ActivitySettingsBinding
import com.example.fitnesstracker.util.SettingsManager
import com.example.fitnesstracker.viewmodel.SettingsViewModel
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()
    private var fieldsPopulated = false

    private val themeModes = listOf(SettingsManager.THEME_SYSTEM, SettingsManager.THEME_LIGHT, SettingsManager.THEME_DARK)
    private val themeLabels = listOf("System Default", "Light", "Dark")

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (!granted) binding.reminderEnabledSwitch.isChecked = false }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.reminderHourSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, (0..23).map(::formatHour)
        )
        binding.themeSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeLabels)

        binding.reminderEnabledSwitch.setOnCheckedChangeListener { _, isChecked ->
            binding.reminderHourSpinner.isEnabled = isChecked
            if (isChecked && Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        viewModel.user.observe(this) { user ->
            if (user == null || fieldsPopulated) return@observe
            binding.reminderEnabledSwitch.isChecked = viewModel.notificationsEnabled
            binding.reminderHourSpinner.setSelection(viewModel.reminderHour)
            binding.reminderHourSpinner.isEnabled = viewModel.notificationsEnabled
            binding.showOnLeaderboardSwitch.isChecked = user.showOnLeaderboard
            binding.themeSpinner.setSelection(themeModes.indexOf(viewModel.themeMode).coerceAtLeast(0))
            fieldsPopulated = true
        }

        viewModel.saveResult.observe(this) { result ->
            when (result) {
                is ProfileUpdateResult.Success -> {
                    Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    finish()
                }
                is ProfileUpdateResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        binding.saveSettingsButton.setOnClickListener {
            viewModel.saveSettings(
                notificationsEnabled = binding.reminderEnabledSwitch.isChecked,
                reminderHour = binding.reminderHourSpinner.selectedItemPosition,
                showOnLeaderboard = binding.showOnLeaderboardSwitch.isChecked,
                themeMode = themeModes[binding.themeSpinner.selectedItemPosition]
            )
        }
    }

    private fun formatHour(hour: Int): String {
        val period = if (hour < 12) "AM" else "PM"
        val displayHour = if (hour % 12 == 0) 12 else hour % 12
        return String.format(Locale.getDefault(), "%d:00 %s", displayHour, period)
    }
}
