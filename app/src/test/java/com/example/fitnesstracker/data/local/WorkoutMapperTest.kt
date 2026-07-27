package com.example.fitnesstracker.data.local

import com.example.fitnesstracker.model.CyclingActivity
import com.example.fitnesstracker.model.LiftSet
import com.example.fitnesstracker.model.RunningActivity
import com.example.fitnesstracker.model.SwimmingActivity
import com.example.fitnesstracker.model.WalkingActivity
import com.example.fitnesstracker.model.WeightliftingActivity
import com.example.fitnesstracker.model.WorkoutActivity
import com.example.fitnesstracker.model.YogaActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class WorkoutMapperTest {

    private val userId = "user-1"
    private val date = Date(1_700_000_000_000L)

    @Test
    fun `running roundtrips through entity`() = assertRoundtrip(
        RunningActivity(
            userId = userId, date = date, durationMinutes = 30, notes = "morning run",
            distanceKm = 5.0, routeCoordinates = listOf(1.0 to 2.0), elevationGainMeters = 12.0
        )
    )

    @Test
    fun `cycling roundtrips through entity`() = assertRoundtrip(
        CyclingActivity(
            userId = userId, date = date, durationMinutes = 45, notes = "",
            distanceKm = 20.0, routeCoordinates = emptyList(), avgCadenceRpm = 90
        )
    )

    @Test
    fun `weightlifting roundtrips through entity`() = assertRoundtrip(
        WeightliftingActivity(
            userId = userId, date = date, durationMinutes = 40, notes = "leg day",
            sets = listOf(LiftSet("Squat", reps = 5, weightKg = 100.0, setsCompleted = 5))
        )
    )

    @Test
    fun `swimming roundtrips through entity`() = assertRoundtrip(
        SwimmingActivity(userId = userId, date = date, durationMinutes = 25, notes = "", distanceKm = 1.2)
    )

    @Test
    fun `walking roundtrips through entity`() = assertRoundtrip(
        WalkingActivity(userId = userId, date = date, durationMinutes = 60, notes = "", distanceKm = 4.5)
    )

    @Test
    fun `yoga roundtrips through entity`() = assertRoundtrip(
        YogaActivity(userId = userId, date = date, durationMinutes = 50, notes = "hatha class")
    )

    /** toEntity()/toDomain() must preserve every field that defines the workout's identity and summary. */
    private fun assertRoundtrip(original: WorkoutActivity) {
        val restored = original.toEntity().toDomain()

        assertEquals(original.id, restored.id)
        assertEquals(original.userId, restored.userId)
        assertEquals(original.date, restored.date)
        assertEquals(original.durationMinutes, restored.durationMinutes)
        assertEquals(original.notes, restored.notes)
        assertEquals(original.activityType, restored.activityType)
        assertEquals(original.getSummary(), restored.getSummary())
        assertEquals(original.calculateCalories(70.0), restored.calculateCalories(70.0), 0.001)
    }
}
