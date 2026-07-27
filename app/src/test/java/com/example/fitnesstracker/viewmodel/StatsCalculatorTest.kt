package com.example.fitnesstracker.viewmodel

import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.RunningActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun `total calories scale with the real per-user weight, not a fixed literal`() {
        val workouts = listOf(RunningActivity(userId = "u", durationMinutes = 60, distanceKm = 10.0))

        val lighterUser = StatsCalculator.buildState(workouts, userWeightKg = 50.0)
        val heavierUser = StatsCalculator.buildState(workouts, userWeightKg = 100.0)

        // This is the regression test for the original bug: identical workouts must
        // produce different calorie totals for different users' weights.
        assertTrue(heavierUser.totalCalories > lighterUser.totalCalories)
    }

    @Test
    fun `empty workout list produces a zeroed state and a start prompt`() {
        val state = StatsCalculator.buildState(emptyList(), userWeightKg = 70.0)
        assertEquals(0, state.totalWorkouts)
        assertEquals(0, state.totalCalories)
        assertEquals(0.0, state.totalDistanceKm, 0.001)
        assertEquals("Log your first workout to start seeing insights here.", state.insight)
    }

    @Test
    fun `count by type tallies each workout under its own activity type`() {
        val workouts = listOf(
            RunningActivity(userId = "u", durationMinutes = 30, distanceKm = 5.0),
            RunningActivity(userId = "u", durationMinutes = 30, distanceKm = 5.0)
        )
        val state = StatsCalculator.buildState(workouts, userWeightKg = 70.0)
        assertEquals(2, state.countByType[ActivityType.RUNNING])
        assertEquals(2, state.totalWorkouts)
    }
}
