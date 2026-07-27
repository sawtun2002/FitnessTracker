package com.example.fitnesstracker.ui.profile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.AccountDeletionResult
import com.example.fitnesstracker.data.repository.ProfileUpdateResult
import com.example.fitnesstracker.databinding.ActivityProfileBinding
import com.example.fitnesstracker.databinding.DialogConfirmPasswordBinding
import com.example.fitnesstracker.ui.auth.LoginActivity
import com.example.fitnesstracker.util.ImageUtil
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.viewmodel.ProfileViewModel

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val viewModel: ProfileViewModel by viewModels()
    private var fieldsPopulated = false

    private val pickPhotoLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@registerForActivityResult
        val userId = SessionManager(this).userId ?: return@registerForActivityResult
        val path = ImageUtil.savePickedImage(this, userId, uri)
        if (path != null) {
            viewModel.updateProfilePhoto(path)
        } else {
            Toast.makeText(this, "Couldn't load that photo", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        viewModel.user.observe(this) { user ->
            if (user == null) return@observe
            ImageUtil.loadCircularAvatar(binding.avatarImage, user.photoPath, R.drawable.ic_profile)
            if (!fieldsPopulated) {
                binding.usernameInput.setText(user.username)
                binding.weightInput.setText(user.weightKg.toString())
                binding.heightInput.setText(user.heightCm.toString())
                fieldsPopulated = true
            }
        }

        viewModel.updateResult.observe(this) { result ->
            when (result) {
                is ProfileUpdateResult.Success -> Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show()
                is ProfileUpdateResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        viewModel.passwordResult.observe(this) { result ->
            when (result) {
                is ProfileUpdateResult.Success -> {
                    Toast.makeText(this, "Password changed", Toast.LENGTH_SHORT).show()
                    binding.currentPasswordInput.text?.clear()
                    binding.newPasswordInput.text?.clear()
                    binding.confirmNewPasswordInput.text?.clear()
                }
                is ProfileUpdateResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        viewModel.deletionResult.observe(this) { result ->
            when (result) {
                is AccountDeletionResult.Success -> {
                    Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show()
                    startActivity(
                        Intent(this, LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                }
                is AccountDeletionResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        viewModel.exportUri.observe(this) { uri ->
            if (uri == null) return@observe
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.export_my_data)))
        }

        binding.saveProfileButton.setOnClickListener { attemptSaveProfile() }
        binding.changePasswordButton.setOnClickListener { attemptChangePassword() }
        binding.logOutButton.setOnClickListener { confirmLogOut() }
        binding.exportDataButton.setOnClickListener { viewModel.exportData() }
        binding.deleteAccountButton.setOnClickListener { confirmDeleteAccount() }

        val launchPicker = {
            pickPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.avatarImage.setOnClickListener { launchPicker() }
        binding.changePhotoButton.setOnClickListener { launchPicker() }
    }

    private fun attemptSaveProfile() {
        val username = binding.usernameInput.text.toString().trim()
        val weight = binding.weightInput.text.toString().toDoubleOrNull()
        val height = binding.heightInput.text.toString().toDoubleOrNull()

        if (username.isEmpty() || weight == null || height == null) {
            Toast.makeText(this, "Please fill in all fields correctly", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.updateProfile(username, weight, height)
    }

    private fun attemptChangePassword() {
        val current = binding.currentPasswordInput.text.toString()
        val new = binding.newPasswordInput.text.toString()
        val confirm = binding.confirmNewPasswordInput.text.toString()

        if (current.isEmpty() || new.isEmpty()) {
            Toast.makeText(this, "Please fill in all password fields", Toast.LENGTH_SHORT).show()
            return
        }
        if (new.length < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        if (new != confirm) {
            Toast.makeText(this, "New passwords don't match", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.changePassword(current, new)
    }

    private fun confirmLogOut() {
        AlertDialog.Builder(this)
            .setTitle(com.example.fitnesstracker.R.string.log_out_confirm_title)
            .setMessage(com.example.fitnesstracker.R.string.log_out_confirm_message)
            .setPositiveButton(com.example.fitnesstracker.R.string.log_out) { _, _ ->
                viewModel.logOut()
                startActivity(
                    Intent(this, LoginActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteAccount() {
        val dialogBinding = DialogConfirmPasswordBinding.inflate(layoutInflater)
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_account_confirm_title)
            .setMessage(R.string.delete_account_confirm_message)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.delete) { _, _ ->
                val password = dialogBinding.confirmPasswordInput.text.toString()
                if (password.isEmpty()) {
                    Toast.makeText(this, "Enter your password to confirm", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.deleteAccount(password)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
