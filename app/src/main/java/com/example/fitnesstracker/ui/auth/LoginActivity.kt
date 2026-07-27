package com.example.fitnesstracker.ui.auth

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.AuthResult
import com.example.fitnesstracker.databinding.ActivityLoginBinding
import com.example.fitnesstracker.ui.dashboard.DashboardActivity
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.viewmodel.AuthViewModel

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // The system splash (icon on a flat brand background) hands off to this listener
        // once the first frame is ready - zoom+fade the splash icon out while the real
        // screen fades/slides in underneath it, so the two feel like one continuous motion
        // instead of a hard cut. Runs identically on every supported API level (24+),
        // unlike the platform's own icon-animation which is API 31+ only.
        splashScreen.setOnExitAnimationListener { provider ->
            val exit = AnimatorSet().apply {
                playTogether(
                    ObjectAnimator.ofFloat(provider.iconView, View.SCALE_X, 1f, 1.15f, 0f),
                    ObjectAnimator.ofFloat(provider.iconView, View.SCALE_Y, 1f, 1.15f, 0f),
                    ObjectAnimator.ofFloat(provider.view, View.ALPHA, 1f, 1f, 0f)
                )
                duration = 420
                interpolator = AccelerateInterpolator()
            }
            exit.addListener(object : Animator.AnimatorListener {
                override fun onAnimationStart(animation: Animator) {}
                override fun onAnimationEnd(animation: Animator) = provider.remove()
                override fun onAnimationCancel(animation: Animator) = provider.remove()
                override fun onAnimationRepeat(animation: Animator) {}
            })
            exit.start()
            animateEntrance()
        }

        // Skip straight to the dashboard if a session already exists.
        if (SessionManager(this).isLoggedIn) {
            goToDashboard()
            return
        }

        binding.loginButton.setOnClickListener { attemptLogin() }
        binding.goToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }
        binding.goToForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }

        viewModel.authState.observe(this) { result ->
            binding.loginProgress.visibility = android.view.View.GONE
            when (result) {
                is AuthResult.Success -> goToDashboard()
                is AuthResult.Failure -> Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                null -> {}
            }
        }
    }

    private fun attemptLogin() {
        val email = binding.emailInput.text.toString().trim()
        val password = binding.passwordInput.text.toString()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in both fields", Toast.LENGTH_SHORT).show()
            return
        }

        binding.loginProgress.visibility = android.view.View.VISIBLE
        viewModel.login(email, password)
    }

    private fun animateEntrance() {
        val formGroup = listOf(
            binding.formCard, binding.emailLayout, binding.passwordLayout,
            binding.goToForgotPassword, binding.loginButton, binding.goToRegister
        )
        binding.logoBadge.alpha = 0f
        binding.logoBadge.scaleX = 0.6f
        binding.logoBadge.scaleY = 0.6f
        binding.appTitle.alpha = 0f
        binding.appTagline.alpha = 0f
        formGroup.forEach {
            it.alpha = 0f
            it.translationY = 60f
        }

        binding.logoBadge.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(80).setDuration(420)
            .setInterpolator(OvershootInterpolator(1.4f))
            .start()
        binding.appTitle.animate().alpha(1f).setStartDelay(220).setDuration(280).start()
        binding.appTagline.animate().alpha(1f).setStartDelay(280).setDuration(280).start()
        formGroup.forEachIndexed { index, view ->
            view.animate()
                .alpha(1f).translationY(0f)
                .setStartDelay(240L + index * 30L).setDuration(360)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
    }

    private fun goToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        finish()
    }
}
