package com.example.fitnesstracker.ui.stats

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitnesstracker.R
import com.example.fitnesstracker.data.repository.WeightEntry
import com.example.fitnesstracker.databinding.ActivityStatsBinding
import com.example.fitnesstracker.viewmodel.PacePoint
import com.example.fitnesstracker.viewmodel.StatsUiState
import com.example.fitnesstracker.viewmodel.StatsViewModel
import com.example.fitnesstracker.viewmodel.WeeklyPoint
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private val viewModel: StatsViewModel by viewModels()
    private val personalBestAdapter = PersonalBestAdapter()
    private val weekLabelFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    // MPAndroidChart defaults axis/legend/value text to black, invisible on a dark chart
    // background - every chart explicitly uses this instead so it stays readable in both themes.
    private val labelColor: Int get() = ContextCompat.getColor(this, R.color.text_primary)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.personalBestsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.personalBestsRecyclerView.adapter = personalBestAdapter
        binding.personalBestsRecyclerView.isNestedScrollingEnabled = false

        val observed = viewModel.uiState
        if (observed == null) {
            Toast.makeText(this, "No user session found", Toast.LENGTH_SHORT).show()
            return
        }
        observed.observe(this) { state -> renderState(state) }
    }

    private fun renderState(state: StatsUiState) {
        binding.totalWorkoutsText.text = state.totalWorkouts.toString()
        binding.totalCaloriesText.text = state.totalCalories.toString()
        binding.totalDistanceText.text = "%.1f".format(state.totalDistanceKm)

        renderBarChart(state)
        renderPieChart(state)
        renderWeeklyTrendChart(state.weeklyTotals)
        renderPaceChart(state.weeklyPace)
        renderWeightChart(state.weightHistory)
        renderPersonalBests(state)
    }

    private fun renderBarChart(state: StatsUiState) {
        val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val entries = (1..7).map { day ->
            BarEntry((day - 1).toFloat(), (state.caloriesByDayOfWeek[day] ?: 0.0).toFloat())
        }
        val dataSet = BarDataSet(entries, "Calories burned").apply {
            color = ContextCompat.getColor(this@StatsActivity, R.color.primary)
            valueTextSize = 10f
            valueTextColor = labelColor
        }
        binding.weeklyBarChart.apply {
            data = BarData(dataSet)
            xAxis.valueFormatter = com.github.mikephil.charting.formatter.IndexAxisValueFormatter(dayLabels)
            xAxis.textColor = labelColor
            axisLeft.textColor = labelColor
            axisRight.textColor = labelColor
            description.isEnabled = false
            legend.isEnabled = false
            animateY(600)
            invalidate()
        }
    }

    private fun renderPieChart(state: StatsUiState) {
        val entries = state.countByType.map { (type, count) -> PieEntry(count.toFloat(), type.name) }
        val dataSet = PieDataSet(entries, "Activity breakdown").apply {
            colors = listOf(
                ContextCompat.getColor(this@StatsActivity, R.color.running_color),
                ContextCompat.getColor(this@StatsActivity, R.color.cycling_color),
                ContextCompat.getColor(this@StatsActivity, R.color.weightlifting_color),
                ContextCompat.getColor(this@StatsActivity, R.color.chart_yellow)
            )
            valueTextSize = 12f
            valueTextColor = labelColor
        }
        binding.typeBreakdownPieChart.apply {
            data = PieData(dataSet)
            description.isEnabled = false
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.textColor = labelColor
            setHoleColor(ContextCompat.getColor(this@StatsActivity, R.color.background))
            animateY(600)
            invalidate()
        }
    }

    private fun renderWeeklyTrendChart(weeklyTotals: List<WeeklyPoint>) {
        val entries = weeklyTotals.mapIndexed { index, point -> Entry(index.toFloat(), point.totalCalories.toFloat()) }
        val labels = weeklyTotals.map { weekLabelFormat.format(it.weekStart) }
        val dataSet = LineDataSet(entries, "Weekly calories").apply {
            color = ContextCompat.getColor(this@StatsActivity, R.color.primary)
            setCircleColor(ContextCompat.getColor(this@StatsActivity, R.color.primary))
            valueTextSize = 10f
            valueTextColor = labelColor
            lineWidth = 2f
        }
        binding.weeklyCaloriesTrendChart.apply {
            data = LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.granularity = 1f
            xAxis.textColor = labelColor
            axisLeft.textColor = labelColor
            axisRight.textColor = labelColor
            description.isEnabled = false
            legend.isEnabled = false
            animateX(600)
            invalidate()
        }
    }

    private fun renderPaceChart(weeklyPace: List<PacePoint>) {
        val hasPaceData = weeklyPace.isNotEmpty()
        binding.paceTrendChart.visibility = if (hasPaceData) android.view.View.VISIBLE else android.view.View.GONE
        binding.noPaceDataText.visibility = if (hasPaceData) android.view.View.GONE else android.view.View.VISIBLE
        if (!hasPaceData) return

        val entries = weeklyPace.mapIndexed { index, point -> Entry(index.toFloat(), point.avgPaceMinPerKm.toFloat()) }
        val labels = weeklyPace.map { weekLabelFormat.format(it.weekStart) }
        val dataSet = LineDataSet(entries, "Avg pace (min/km)").apply {
            color = ContextCompat.getColor(this@StatsActivity, R.color.running_color)
            setCircleColor(ContextCompat.getColor(this@StatsActivity, R.color.running_color))
            valueTextSize = 10f
            valueTextColor = labelColor
            lineWidth = 2f
        }
        binding.paceTrendChart.apply {
            data = LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.granularity = 1f
            xAxis.textColor = labelColor
            axisLeft.textColor = labelColor
            axisRight.textColor = labelColor
            description.isEnabled = false
            legend.isEnabled = false
            animateX(600)
            invalidate()
        }
    }

    private fun renderWeightChart(weightHistory: List<WeightEntry>) {
        val hasEnoughData = weightHistory.size >= 2
        binding.weightTrendChart.visibility = if (hasEnoughData) android.view.View.VISIBLE else android.view.View.GONE
        binding.noWeightDataText.visibility = if (hasEnoughData) android.view.View.GONE else android.view.View.VISIBLE
        if (!hasEnoughData) return

        val entries = weightHistory.mapIndexed { index, entry -> Entry(index.toFloat(), entry.weightKg.toFloat()) }
        val labels = weightHistory.map { weekLabelFormat.format(it.date) }
        val dataSet = LineDataSet(entries, "Weight (kg)").apply {
            color = ContextCompat.getColor(this@StatsActivity, R.color.cycling_color)
            setCircleColor(ContextCompat.getColor(this@StatsActivity, R.color.cycling_color))
            valueTextSize = 10f
            valueTextColor = labelColor
            lineWidth = 2f
        }
        binding.weightTrendChart.apply {
            data = LineData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            xAxis.granularity = 1f
            xAxis.textColor = labelColor
            axisLeft.textColor = labelColor
            axisRight.textColor = labelColor
            description.isEnabled = false
            legend.isEnabled = false
            animateX(600)
            invalidate()
        }
    }

    private fun renderPersonalBests(state: StatsUiState) {
        personalBestAdapter.submitList(state.personalBests)
        val hasBests = state.personalBests.isNotEmpty()
        binding.personalBestsRecyclerView.visibility = if (hasBests) android.view.View.VISIBLE else android.view.View.GONE
        binding.noPersonalBestsText.visibility = if (hasBests) android.view.View.GONE else android.view.View.VISIBLE
    }
}
