package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.GoalDao
import com.example.fitnesstracker.data.local.GoalEntity
import com.example.fitnesstracker.data.local.UserDao
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.local.WorkoutEntity
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.GoalPeriod
import com.example.fitnesstracker.model.GoalType
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.UUID

class GoalRepositoryTest {

    private val goalDao = mockk<GoalDao>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val userDao = mockk<UserDao>(relaxed = true)
    private val context: Context = mockk<Context>().also { every { it.applicationContext } returns it }
    private val repository = GoalRepository(context, goalDao, workoutDao, userDao, onDataChanged = {})

    private fun weeksAgo(weeks: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -7 * weeks)
        return cal.timeInMillis
    }

    private fun workoutEntity(userId: String, weeksAgo: Int): WorkoutEntity = WorkoutEntity(
        id = UUID.randomUUID().toString(),
        userId = userId, type = ActivityType.RUNNING, dateMillis = weeksAgo(weeksAgo),
        durationMinutes = 30, notes = "", distanceKm = 5.0
    )

    private fun weeklyGoal(target: Double, createdWeeksAgo: Int): GoalEntity = GoalEntity(
        id = "g1", userId = "u1", activityType = null, goalType = GoalType.WORKOUT_COUNT,
        targetValue = target, currentValue = 0.0, deadline = Long.MAX_VALUE,
        period = GoalPeriod.WEEKLY, createdAt = weeksAgo(createdWeeksAgo)
    )

    private fun stub(goal: GoalEntity, workouts: List<WorkoutEntity>) {
        every { goalDao.getAllForUser("u1") } returns flowOf(listOf(goal))
        every { workoutDao.getAllForUser("u1") } returns flowOf(workouts)
        every { userDao.getByIdFlow("u1") } returns flowOf(null)
    }

    @Test
    fun `weekly goal currentValue counts only the current week's workouts`() = runTest {
        val goal = weeklyGoal(target = 1.0, createdWeeksAgo = 10)
        val workouts = listOf(
            workoutEntity("u1", weeksAgo = 0), // this week
            workoutEntity("u1", weeksAgo = 1), // last week - shouldn't count toward "current"
            workoutEntity("u1", weeksAgo = 1)
        )
        stub(goal, workouts)

        val goals = repository.getAllForUser("u1").first()

        assertEquals(1.0, goals.single().currentValue, 0.001)
    }

    @Test
    fun `three consecutive completed weeks produce a streak of three`() = runTest {
        val goal = weeklyGoal(target = 1.0, createdWeeksAgo = 10)
        // Weeks 1, 2, 3 ago each have a qualifying workout; week 0 (current, in progress) doesn't count.
        val workouts = listOf(
            workoutEntity("u1", weeksAgo = 1),
            workoutEntity("u1", weeksAgo = 2),
            workoutEntity("u1", weeksAgo = 3)
        )
        stub(goal, workouts)

        val goals = repository.getAllForUser("u1").first()

        assertEquals(3, goals.single().currentStreak)
    }

    @Test
    fun `a missed week stops the streak count from reaching further back`() = runTest {
        val goal = weeklyGoal(target = 1.0, createdWeeksAgo = 10)
        // Week 1 ago succeeds, week 2 ago is missed entirely, week 3 ago would succeed but
        // shouldn't be reached because the streak walk stops at the first miss.
        val workouts = listOf(
            workoutEntity("u1", weeksAgo = 1),
            workoutEntity("u1", weeksAgo = 3)
        )
        stub(goal, workouts)

        val goals = repository.getAllForUser("u1").first()

        assertEquals(1, goals.single().currentStreak)
    }

    @Test
    fun `one-time goals keep summing across their whole lifetime and never report a streak`() = runTest {
        val goal = GoalEntity(
            id = "g1", userId = "u1", activityType = null, goalType = GoalType.WORKOUT_COUNT,
            targetValue = 5.0, currentValue = 0.0, deadline = Long.MAX_VALUE,
            period = GoalPeriod.ONE_TIME, createdAt = weeksAgo(10)
        )
        val workouts = listOf(
            workoutEntity("u1", weeksAgo = 0),
            workoutEntity("u1", weeksAgo = 3),
            workoutEntity("u1", weeksAgo = 8)
        )
        stub(goal, workouts)

        val goals = repository.getAllForUser("u1").first()

        assertEquals(3.0, goals.single().currentValue, 0.001)
        assertEquals(0, goals.single().currentStreak)
    }
}
