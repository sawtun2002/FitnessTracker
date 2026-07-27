package com.example.fitnesstracker.ui.leaderboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnesstracker.data.remote.LeaderboardEntryDto
import com.example.fitnesstracker.databinding.ItemLeaderboardEntryBinding

class LeaderboardAdapter : ListAdapter<LeaderboardEntryDto, LeaderboardAdapter.ViewHolder>(DiffCallback()) {

    inner class ViewHolder(val binding: ItemLeaderboardEntryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLeaderboardEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = getItem(position)
        holder.binding.rankText.text = "#${position + 1}"
        holder.binding.usernameText.text = entry.username
        holder.binding.workoutCountText.text = "${entry.workoutCount} workouts"
    }

    class DiffCallback : DiffUtil.ItemCallback<LeaderboardEntryDto>() {
        override fun areItemsTheSame(oldItem: LeaderboardEntryDto, newItem: LeaderboardEntryDto) =
            oldItem.username == newItem.username
        override fun areContentsTheSame(oldItem: LeaderboardEntryDto, newItem: LeaderboardEntryDto) = oldItem == newItem
    }
}
