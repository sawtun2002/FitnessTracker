package com.example.fitnesstracker.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalorieCalculationTest {

    private val weightKg = 70.0

    @Test
    fun `running burns more calories per minute at a faster pace`() {
        val slow = RunningActivity(userId = "u", durationMinutes = 60, distanceKm = 6.0) // 6 km/h
        val fast = RunningActivity(userId = "u", durationMinutes = 60, distanceKm = 14.0) // 14 km/h
        assertTrue(fast.calculateCalories(weightKg) > slow.calculateCalories(weightKg))
    }

    @Test
    fun `cycling burns more calories per minute at a faster pace`() {
        val slow = CyclingActivity(userId = "u", durationMinutes = 60, distanceKm = 10.0) // 10 km/h
        val fast = CyclingActivity(userId = "u", durationMinutes = 60, distanceKm = 28.0) // 28 km/h
        assertTrue(fast.calculateCalories(weightKg) > slow.calculateCalories(weightKg))
    }

    @Test
    fun `weightlifting burns more with higher total volume`() {
        val light = WeightliftingActivity(
            userId = "u", durationMinutes = 45,
            sets = listOf(LiftSet("Curl", reps = 10, weightKg = 10.0, setsCompleted = 3))
        )
        val heavy = WeightliftingActivity(
            userId = "u", durationMinutes = 45,
            sets = listOf(LiftSet("Deadlift", reps = 5, weightKg = 150.0, setsCompleted = 10))
        )
        assertTrue(heavy.calculateCalories(weightKg) > light.calculateCalories(weightKg))
    }

    @Test
    fun `swimming burns more calories per minute at a faster pace`() {
        val slow = SwimmingActivity(userId = "u", durationMinutes = 30, distanceKm = 0.5) // 1 km/h
        val fast = SwimmingActivity(userId = "u", durationMinutes = 30, distanceKm = 2.0) // 4 km/h
        assertTrue(fast.calculateCalories(weightKg) > slow.calculateCalories(weightKg))
    }

    @Test
    fun `walking burns more calories per minute at a faster pace`() {
        val slow = WalkingActivity(userId = "u", durationMinutes = 60, distanceKm = 3.0) // 3 km/h
        val fast = WalkingActivity(userId = "u", durationMinutes = 60, distanceKm = 6.0) // 6 km/h
        assertTrue(fast.calculateCalories(weightKg) > slow.calculateCalories(weightKg))
    }

    @Test
    fun `yoga calorie burn scales with duration and weight`() {
        val short = YogaActivity(userId = "u", durationMinutes = 30)
        val long = YogaActivity(userId = "u", durationMinutes = 60)
        assertEquals(short.calculateCalories(weightKg) * 2, long.calculateCalories(weightKg), 0.001)

        val lighter = YogaActivity(userId = "u", durationMinutes = 60)
        assertTrue(lighter.calculateCalories(50.0) < lighter.calculateCalories(100.0))
    }

    @Test
    fun `zero duration never produces negative or NaN calories`() {
        val workouts = listOf(
            RunningActivity(userId = "u", durationMinutes = 0, distanceKm = 0.0),
            CyclingActivity(userId = "u", durationMinutes = 0, distanceKm = 0.0),
            SwimmingActivity(userId = "u", durationMinutes = 0, distanceKm = 0.0),
            WalkingActivity(userId = "u", durationMinutes = 0, distanceKm = 0.0),
            YogaActivity(userId = "u", durationMinutes = 0),
            WeightliftingActivity(userId = "u", durationMinutes = 0, sets = emptyList())
        )
        workouts.forEach {
            val calories = it.calculateCalories(weightKg)
            assertTrue("${it::class.simpleName} produced $calories", calories >= 0.0 && !calories.isNaN())
        }
    }
}
