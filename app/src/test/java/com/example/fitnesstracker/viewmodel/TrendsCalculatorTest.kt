package com.example.fitnesstracker.viewmodel

import com.example.fitnesstracker.model.LiftSet
import com.example.fitnesstracker.model.RunningActivity
import com.example.fitnesstracker.model.WeightliftingActivity
import com.example.fitnesstracker.util.PeriodUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class TrendsCalculatorTest {

    private fun daysAgo(days: Int): Date {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -days)
        return cal.time
    }

    /** Same current week as `daysAgo(0)`, but not tied to "today" - safe near week boundaries. */
    private fun dayOfCurrentWeek(dayOffset: Int): Date {
        val cal = Calendar.getInstance()
        cal.time = PeriodUtils.startOfWeek(Date())
        cal.add(Calendar.DAY_OF_MONTH, dayOffset)
        return cal.time
    }

    @Test
    fun `weeklyTotals buckets a workout into its own week and zero-fills the rest`() {
        val workouts = listOf(RunningActivity(userId = "u", date = daysAgo(0), durationMinutes = 60, distanceKm = 10.0))

        val totals = TrendsCalculator.weeklyTotals(workouts, userWeightKg = 70.0, weeks = 8)

        assertEquals(8, totals.size)
        // This week (the last bucket, since buckets are oldest -> newest) has the workout.
        assertEquals(10.0, totals.last().totalDistanceKm, 0.001)
        assertEquals(1, totals.last().workoutCount)
        // Every other week is zero-filled, not omitted.
        assertTrue(totals.dropLast(1).all { it.workoutCount == 0 && it.totalDistanceKm == 0.0 })
    }

    @Test
    fun `weeklyPace aggregates duration over distance per week, not a per-workout average`() {
        val workouts = listOf(
            RunningActivity(userId = "u", date = dayOfCurrentWeek(0), durationMinutes = 20, distanceKm = 2.0),
            RunningActivity(userId = "u", date = dayOfCurrentWeek(1), durationMinutes = 40, distanceKm = 8.0)
        )

        val pace = TrendsCalculator.weeklyPace(workouts, weeks = 8)

        // sum(duration)=60, sum(distance)=10 -> 6.0 min/km, not avg(10.0, 5.0)=7.5
        assertEquals(1, pace.size)
        assertEquals(6.0, pace.last().avgPaceMinPerKm, 0.001)
    }

    @Test
    fun `weeklyPace omits weeks with no cardio distance instead of showing a zero pace`() {
        val pace = TrendsCalculator.weeklyPace(emptyList(), weeks = 8)
        assertTrue(pace.isEmpty())
    }

    @Test
    fun `personalBests picks the max-weight set per exercise across multiple sessions`() {
        val workouts = listOf(
            WeightliftingActivity(
                userId = "u", date = daysAgo(10), durationMinutes = 45,
                sets = listOf(LiftSet("Bench Press", reps = 8, weightKg = 60.0, setsCompleted = 3))
            ),
            WeightliftingActivity(
                userId = "u", date = daysAgo(1), durationMinutes = 45,
                sets = listOf(LiftSet("Bench Press", reps = 5, weightKg = 80.0, setsCompleted = 3))
            ),
            WeightliftingActivity(
                userId = "u", date = daysAgo(2), durationMinutes = 45,
                sets = listOf(LiftSet("Bench Press", reps = 10, weightKg = 50.0, setsCompleted = 3))
            )
        )

        val bests = TrendsCalculator.personalBests(workouts)

        assertEquals(1, bests.size)
        assertEquals(80.0, bests.first().bestWeightKg, 0.001)
        assertEquals(5, bests.first().reps)
    }
}
