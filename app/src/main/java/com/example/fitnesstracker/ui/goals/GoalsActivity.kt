package com.example.fitnesstracker.ui.goals

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnesstracker.databinding.ActivityGoalsBinding
import com.example.fitnesstracker.databinding.DialogAddGoalBinding
import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType
import com.example.fitnesstracker.util.SessionManager
import com.example.fitnesstracker.viewmodel.GoalViewModel
import java.util.concurrent.TimeUnit

class GoalsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGoalsBinding
    private val viewModel: GoalViewModel by viewModels()
    private val adapter = GoalAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoalsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.goalsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.goalsRecyclerView.adapter = adapter

        viewModel.goals?.observe(this) { list ->
            adapter.submitList(list)
            binding.emptyStateText.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }
        binding.fabAddGoal.setOnClickListener { showAddGoalDialog() }
    }

    private fun showAddGoalDialog() {
        val dialogBinding = DialogAddGoalBinding.inflate(layoutInflater)
        val goalTypes = GoalType.values()
        dialogBinding.goalTypeSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            goalTypes.map { it.name.replace('_', ' ') }
        )

        val periods = GoalPeriod.values()
        dialogBinding.periodSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            periods.map { it.name.replace('_', ' ').lowercase().replaceFirstChar { c -> c.uppercase() } }
        )
        dialogBinding.periodSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                dialogBinding.deadlineDaysLayout.visibility =
                    if (periods[position] == GoalPeriod.ONE_TIME) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        AlertDialog.Builder(this)
            .setTitle("New Goal")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val userId = SessionManager(this).userId ?: return@setPositiveButton
                val target = dialogBinding.targetValueInput.text.toString().toDoubleOrNull() ?: return@setPositiveButton
                val days = dialogBinding.deadlineDaysInput.text.toString().toIntOrNull() ?: 30
                val type = goalTypes[dialogBinding.goalTypeSpinner.selectedItemPosition]
                val period = periods[dialogBinding.periodSpinner.selectedItemPosition]
                val deadline = if (period == GoalPeriod.ONE_TIME) {
                    System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days.toLong())
                } else {
                    Long.MAX_VALUE
                }

                viewModel.addGoal(
                    Goal(
                        userId = userId, activityType = null, goalType = type,
                        targetValue = target, currentValue = 0.0,
                        deadline = deadline, period = period, createdAt = System.currentTimeMillis()
                    )
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
