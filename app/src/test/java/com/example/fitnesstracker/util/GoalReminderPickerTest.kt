package com.example.fitnesstracker.util

import com.example.fitnesstracker.model.Goal
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class GoalReminderPickerTest {

    // A Sunday (last day of a Monday-start week) so daysRemaining(WEEKLY) == 0.
    private fun lastDayOfWeek(): Date {
        val cal = Calendar.getInstance()
        cal.time = PeriodUtils.startOfWeek(Date())
        cal.add(Calendar.DAY_OF_MONTH, 6)
        return cal.time
    }

    private fun goal(period: GoalPeriod, currentValue: Double, targetValue: Double, streak: Int) = Goal(
        userId = "u", activityType = null, goalType = GoalType.WORKOUT_COUNT,
        targetValue = targetValue, currentValue = currentValue, deadline = Long.MAX_VALUE,
        period = period, currentStreak = streak
    )

    @Test
    fun `a weekly goal unmet on the last day of the week produces a message`() {
        val today = lastDayOfWeek()
        val goals = listOf(goal(GoalPeriod.WEEKLY, currentValue = 0.0, targetValue = 1.0, streak = 3))

        val message = GoalReminderPicker.pickMessage(goals, today)

        assertTrue(message != null && message.contains("3-week"))
    }

    @Test
    fun `an already-achieved goal produces no message even on the last day`() {
        val today = lastDayOfWeek()
        val goals = listOf(goal(GoalPeriod.WEEKLY, currentValue = 1.0, targetValue = 1.0, streak = 3))

        assertNull(GoalReminderPicker.pickMessage(goals, today))
    }

    @Test
    fun `a goal with days left in its period produces no message`() {
        val midWeek = PeriodUtils.startOfWeek(Date()) // Monday - plenty of days left
        val goals = listOf(goal(GoalPeriod.WEEKLY, currentValue = 0.0, targetValue = 1.0, streak = 5))

        assertNull(GoalReminderPicker.pickMessage(goals, midWeek))
    }

    @Test
    fun `one-time goals never trigger a reminder regardless of urgency`() {
        val today = lastDayOfWeek()
        val goals = listOf(goal(GoalPeriod.ONE_TIME, currentValue = 0.0, targetValue = 1.0, streak = 0))

        assertNull(GoalReminderPicker.pickMessage(goals, today))
    }

    @Test
    fun `when multiple goals are at risk the highest streak wins`() {
        val today = lastDayOfWeek()
        val goals = listOf(
            goal(GoalPeriod.WEEKLY, currentValue = 0.0, targetValue = 1.0, streak = 1),
            goal(GoalPeriod.WEEKLY, currentValue = 0.0, targetValue = 1.0, streak = 9)
        )

        val message = GoalReminderPicker.pickMessage(goals, today)

        assertTrue(message != null && message.contains("9-week"))
    }
}
