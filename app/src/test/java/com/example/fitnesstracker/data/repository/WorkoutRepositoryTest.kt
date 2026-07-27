package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.local.WorkoutEntity
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.SimpleResponse
import com.example.fitnesstracker.model.ActivityType
import com.example.fitnesstracker.model.RunningActivity
import com.example.fitnesstracker.util.NetworkUtil
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class WorkoutRepositoryTest {

    private val dao = mockk<WorkoutDao>(relaxed = true)
    private val api = mockk<FitnessApiService>()
    private val context: Context = mockk<Context>().also { every { it.applicationContext } returns it }
    private val repository = WorkoutRepository(context, dao, api, onDataChanged = {})

    @Before
    fun setUp() {
        mockkObject(NetworkUtil)
    }

    @After
    fun tearDown() {
        unmockkObject(NetworkUtil)
    }

    @Test
    fun `logging a workout always saves locally even if the sync call throws`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        val workout = RunningActivity(userId = "u1", durationMinutes = 30, distanceKm = 5.0)
        coEvery { dao.getById(workout.id) } returns entityFor(workout)
        coEvery { api.addWorkout(any(), any()) } throws java.io.IOException("no connection")

        repository.logWorkout(workout, authToken = "token")

        coVerify { dao.insert(match { it.id == workout.id && !it.isSynced }) }
        coVerify(exactly = 0) { dao.markSynced(any()) }
    }

    @Test
    fun `logging a workout while offline never attempts a sync call`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns false
        val workout = RunningActivity(userId = "u1", durationMinutes = 30, distanceKm = 5.0)

        repository.logWorkout(workout, authToken = "token")

        coVerify { dao.insert(match { it.id == workout.id }) }
        coVerify(exactly = 0) { api.addWorkout(any(), any()) }
    }

    @Test
    fun `syncPendingWorkouts marks synced only for calls the server accepted`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        val accepted = entityFor(RunningActivity(userId = "u1", durationMinutes = 20, distanceKm = 3.0))
        val rejected = entityFor(RunningActivity(userId = "u1", durationMinutes = 40, distanceKm = 6.0))
        coEvery { dao.getUnsyncedWorkouts() } returns listOf(accepted, rejected)
        coEvery { api.addWorkout(match { it.id == accepted.id }, any()) } returns
            Response.success(SimpleResponse(true, "ok"))
        coEvery { api.addWorkout(match { it.id == rejected.id }, any()) } returns
            Response.error(500, "server error".toResponseBody(null))

        repository.syncPendingWorkouts(authToken = "token")

        coVerify(exactly = 1) { dao.markSynced(accepted.id) }
        coVerify(exactly = 0) { dao.markSynced(rejected.id) }
    }

    @Test
    fun `syncPendingWorkouts does nothing when there is no auth token`() = runTest {
        repository.syncPendingWorkouts(authToken = null)

        coVerify(exactly = 0) { dao.getUnsyncedWorkouts() }
        coVerify(exactly = 0) { api.addWorkout(any(), any()) }
    }

    private fun entityFor(workout: RunningActivity): WorkoutEntity = WorkoutEntity(
        id = workout.id, userId = workout.userId, type = ActivityType.RUNNING,
        dateMillis = workout.date.time, durationMinutes = workout.durationMinutes,
        notes = workout.notes, distanceKm = workout.distanceKm, isSynced = false
    )
}
