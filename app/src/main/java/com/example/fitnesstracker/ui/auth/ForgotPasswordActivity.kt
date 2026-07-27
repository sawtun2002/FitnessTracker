package com.example.fitnesstracker.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.PasswordResetResult
import com.example.fitnesstracker.databinding.ActivityForgotPasswordBinding
import com.example.fitnesstracker.viewmodel.ForgotPasswordViewModel

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: ForgotPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.requestCodeResult.observe(this) { result ->
            binding.progressBar.visibility = View.GONE
            when (result) {
                is PasswordResetResult.Success -> binding.resetFieldsGroup.visibility = View.VISIBLE
                is PasswordResetResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        viewModel.resetResult.observe(this) { result ->
            binding.progressBar.visibility = View.GONE
            when (result) {
                is PasswordResetResult.Success -> {
                    Toast.makeText(this, "Password reset - log in with your new password", Toast.LENGTH_LONG).show()
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    finish()
                }
                is PasswordResetResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }

        binding.sendCodeButton.setOnClickListener { attemptSendCode() }
        binding.resetPasswordButton.setOnClickListener { attemptResetPassword() }
    }

    private fun attemptSendCode() {
        val email = binding.emailInput.text.toString().trim()
        if (email.isEmpty()) {
            Toast.makeText(this, "Enter your email", Toast.LENGTH_SHORT).show()
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        viewModel.requestCode(email)
    }

    private fun attemptResetPassword() {
        val email = binding.emailInput.text.toString().trim()
        val code = binding.codeInput.text.toString().trim()
        val newPassword = binding.newPasswordInput.text.toString()
        val confirm = binding.confirmNewPasswordInput.text.toString()

        if (code.isEmpty() || newPassword.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        if (newPassword.length < 6) {
            Toast.makeText(this, "New password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        if (newPassword != confirm) {
            Toast.makeText(this, "New passwords don't match", Toast.LENGTH_SHORT).show()
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        viewModel.resetPassword(email, code, newPassword)
    }
}
