package com.example.fitnesstracker.ui.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnesstracker.R
import com.example.fitnesstracker.databinding.ItemWorkoutBinding
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.WorkoutActivity
import java.text.SimpleDateFormat
import java.util.Locale

class WorkoutAdapter(
    private val onClick: (WorkoutActivity) -> Unit,
    private val onLongClick: (WorkoutActivity) -> Unit
) : ListAdapter<WorkoutActivity, WorkoutAdapter.ViewHolder>(DiffCallback()) {

    /** Updated by the observer once the logged-in user's real weight loads. */
    var userWeightKg: Double = 70.0

    private val dateFormat = SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault())

    inner class ViewHolder(val binding: ItemWorkoutBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemWorkoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val workout = getItem(position)
        // Polymorphism: getSummary() and calculateCalories() dispatch to whichever
        // concrete subclass this item actually is - the adapter never checks the type.
        holder.binding.summaryText.text = workout.getSummary()
        holder.binding.dateText.text = dateFormat.format(workout.date)
        holder.binding.caloriesText.text = "${workout.calculateCalories(userWeightKg).toInt()} kcal"

        val colorRes = when (workout.activityType) {
            ActivityType.RUNNING -> R.color.running_color
            ActivityType.CYCLING -> R.color.cycling_color
            ActivityType.WEIGHTLIFTING -> R.color.weightlifting_color
            ActivityType.SWIMMING -> R.color.swimming_color
            ActivityType.YOGA -> R.color.yoga_color
            ActivityType.WALKING -> R.color.walking_color
        }
        holder.binding.typeIndicator.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, colorRes))

        holder.itemView.setOnClickListener { onClick(workout) }
        holder.itemView.setOnLongClickListener { onLongClick(workout); true }
    }

    class DiffCallback : DiffUtil.ItemCallback<WorkoutActivity>() {
        override fun areItemsTheSame(oldItem: WorkoutActivity, newItem: WorkoutActivity) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: WorkoutActivity, newItem: WorkoutActivity) =
            oldItem.getSummary() == newItem.getSummary() && oldItem.notes == newItem.notes
    }
}
