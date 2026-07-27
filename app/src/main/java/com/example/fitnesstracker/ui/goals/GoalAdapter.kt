package com.example.fitnesstracker.ui.goals

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnesstracker.databinding.ItemGoalBinding
import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.model.GoalPeriod

class GoalAdapter : ListAdapter<Goal, GoalAdapter.ViewHolder>(DiffCallback()) {

    inner class ViewHolder(val binding: ItemGoalBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGoalBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val goal = getItem(position)
        val label = goal.activityType?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Overall"
        holder.binding.goalTitleText.text = "$label · ${goal.goalType.name.replace('_', ' ').lowercase()}"
        holder.binding.goalProgressBar.progress = goal.progressPercent()

        val periodSuffix = when (goal.period) {
            GoalPeriod.WEEKLY -> " (this week)"
            GoalPeriod.MONTHLY -> " (this month)"
            GoalPeriod.ONE_TIME -> ""
        }
        holder.binding.goalProgressText.text =
            "${goal.currentValue.toInt()} / ${goal.targetValue.toInt()} (${goal.progressPercent()}%)$periodSuffix"

        val showStreak = goal.period != GoalPeriod.ONE_TIME && goal.currentStreak > 0
        holder.binding.goalStreakText.visibility = if (showStreak) android.view.View.VISIBLE else android.view.View.GONE
        if (showStreak) {
            val unit = if (goal.period == GoalPeriod.WEEKLY) "week" else "month"
            val plural = if (goal.currentStreak == 1) "" else "s"
            holder.binding.goalStreakText.text = "🔥 ${goal.currentStreak} $unit$plural streak"
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Goal>() {
        override fun areItemsTheSame(oldItem: Goal, newItem: Goal) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Goal, newItem: Goal) = oldItem == newItem
    }
}
