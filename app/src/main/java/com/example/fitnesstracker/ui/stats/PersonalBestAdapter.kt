package com.example.fitnesstracker.ui.stats

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fitnesstracker.databinding.ItemPersonalBestBinding
import com.example.fitnesstracker.viewmodel.PersonalBest
import java.text.SimpleDateFormat
import java.util.Locale

class PersonalBestAdapter : ListAdapter<PersonalBest, PersonalBestAdapter.ViewHolder>(DiffCallback()) {

    private val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    inner class ViewHolder(val binding: ItemPersonalBestBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPersonalBestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val best = getItem(position)
        holder.binding.exerciseNameText.text = best.exerciseName
        holder.binding.bestWeightText.text =
            "${"%.0f".format(best.bestWeightKg)} kg × ${best.reps} · ${dateFormat.format(best.achievedDate)}"
    }

    class DiffCallback : DiffUtil.ItemCallback<PersonalBest>() {
        override fun areItemsTheSame(oldItem: PersonalBest, newItem: PersonalBest) =
            oldItem.exerciseName == newItem.exerciseName
        override fun areContentsTheSame(oldItem: PersonalBest, newItem: PersonalBest) = oldItem == newItem
    }
}
