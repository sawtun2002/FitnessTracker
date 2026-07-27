package com.example.fitnesstracker.ui.leaderboard

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnesstracker.data.repository.LeaderboardResult
import com.example.fitnesstracker.databinding.ActivityLeaderboardBinding
import com.example.fitnesstracker.viewmodel.LeaderboardViewModel

class LeaderboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLeaderboardBinding
    private val viewModel: LeaderboardViewModel by viewModels()
    private val adapter = LeaderboardAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLeaderboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.leaderboardRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.leaderboardRecyclerView.adapter = adapter

        viewModel.result.observe(this) { result -> renderResult(result) }
        viewModel.load()
    }

    private fun renderResult(result: LeaderboardResult) {
        binding.leaderboardRecyclerView.visibility = android.view.View.GONE
        binding.yourRankCard.visibility = android.view.View.GONE
        binding.statusContainer.visibility = android.view.View.GONE

        when (result) {
            is LeaderboardResult.Success -> {
                adapter.submitList(result.entries)
                if (result.entries.isEmpty()) {
                    binding.statusText.text = "No workouts logged by anyone in the last 7 days yet"
                    binding.statusContainer.visibility = android.view.View.VISIBLE
                } else {
                    binding.leaderboardRecyclerView.visibility = android.view.View.VISIBLE
                }
                result.you?.let { you ->
                    binding.yourRankText.text = "#${you.rank} - ${you.workoutCount} workouts"
                    binding.yourRankCard.visibility = android.view.View.VISIBLE
                }
            }
            is LeaderboardResult.Offline -> {
                binding.statusText.text = "The leaderboard requires an internet connection"
                binding.statusContainer.visibility = android.view.View.VISIBLE
            }
            is LeaderboardResult.Failure -> {
                binding.statusText.text = result.message
                binding.statusContainer.visibility = android.view.View.VISIBLE
            }
        }
    }
}
