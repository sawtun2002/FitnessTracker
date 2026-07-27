package com.example.fitnesstracker.ui.auth

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.AuthResult
import com.example.fitnesstracker.databinding.ActivityRegisterBinding
import com.example.fitnesstracker.ui.dashboard.DashboardActivity
import com.example.fitnesstracker.viewmodel.AuthViewModel
import android.content.Intent

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.registerButton.setOnClickListener { attemptRegister() }
        binding.goToLogin.setOnClickListener {
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
            finish()
        }

        viewModel.authState.observe(this) { result ->
            binding.registerProgress.visibility = android.view.View.GONE
            when (result) {
                is AuthResult.Success -> {
                    startActivity(Intent(this, DashboardActivity::class.java))
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
                    finish()
                }
                is AuthResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }
    }

    private fun attemptRegister() {
        val username = binding.usernameInput.text.toString().trim()
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()
        val weight = binding.weightInput.text.toString().toDoubleOrNull()
        val height = binding.heightInput.text.toString().toDoubleOrNull()

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || weight == null || height == null) {
            Toast.makeText(this, "Please fill in all fields correctly", Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        binding.registerProgress.visibility = android.view.View.VISIBLE
        viewModel.register(username, email, password, weight, height)
    }
}
