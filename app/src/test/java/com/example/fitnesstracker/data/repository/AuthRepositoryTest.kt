package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.GoalDao
import com.example.fitnesstracker.data.local.UserDao
import com.example.fitnesstracker.data.local.UserEntity
import com.example.fitnesstracker.data.local.WeightEntryDao
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.remote.AuthResponse
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.SimpleResponse
import com.example.fitnesstracker.data.remote.UpdateProfileRequest
import com.example.fitnesstracker.util.NetworkUtil
import com.example.fitnesstracker.util.PasswordUtil
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class AuthRepositoryTest {

    private val dao = mockk<UserDao>(relaxed = true)
    private val workoutDao = mockk<WorkoutDao>(relaxed = true)
    private val goalDao = mockk<GoalDao>(relaxed = true)
    private val weightEntryDao = mockk<WeightEntryDao>(relaxed = true)
    private val api = mockk<FitnessApiService>()
    private val context: Context = mockk<Context>().also { every { it.applicationContext } returns it }
    private val repository = AuthRepository(
        context, dao = dao, workoutDao = workoutDao, goalDao = goalDao, weightEntryDao = weightEntryDao, api = api
    )

    @Before
    fun setUp() {
        mockkObject(NetworkUtil)
    }

    @After
    fun tearDown() {
        unmockkObject(NetworkUtil)
    }

    @Test
    fun `login on a new device uses the server's real weight and height, not a hardcoded default`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { dao.getByEmail("new@device.com") } returns null // nothing cached locally yet
        coEvery { api.login(any()) } returns Response.success(
            AuthResponse(success = true, message = "ok", userId = "u1", token = "tok", weightKg = 82.5, heightCm = 190.0)
        )

        val result = repository.login("new@device.com", "password") as AuthResult.Success

        assertEquals(82.5, result.user.weightKg, 0.001)
        assertEquals(190.0, result.user.heightCm, 0.001)
    }

    @Test
    fun `login falls back to a default weight only if the server response omits it`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { dao.getByEmail(any()) } returns null
        coEvery { api.login(any()) } returns Response.success(
            AuthResponse(success = true, message = "ok", userId = "u1", token = "tok", weightKg = null, heightCm = null)
        )

        val result = repository.login("legacy@server.com", "password") as AuthResult.Success

        assertEquals(70.0, result.user.weightKg, 0.001)
        assertEquals(170.0, result.user.heightCm, 0.001)
    }

    @Test
    fun `offline login accepts the correct password against the locally stored hash`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns false
        val storedHash = PasswordUtil.hash("correct-password")
        val localUser = sampleUser(passwordHash = storedHash)
        coEvery { dao.getByEmail("user@example.com") } returns localUser

        val result = repository.login("user@example.com", "correct-password")

        assertTrue(result is AuthResult.Success)
    }

    @Test
    fun `offline login rejects the wrong password`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns false
        val localUser = sampleUser(passwordHash = PasswordUtil.hash("correct-password"))
        coEvery { dao.getByEmail("user@example.com") } returns localUser

        val result = repository.login("user@example.com", "wrong-password")

        assertTrue(result is AuthResult.Failure)
    }

    @Test
    fun `registering an already-used email fails before any network call`() = runTest {
        coEvery { dao.getByEmail("taken@example.com") } returns sampleUser()

        val result = repository.register("name", "taken@example.com", "password", 70.0, 170.0)

        assertTrue(result is AuthResult.Failure)
        coVerify(exactly = 0) { api.register(any()) }
    }

    @Test
    fun `registering offline still creates a local account`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns false
        coEvery { dao.getByEmail(any()) } returns null

        val result = repository.register("name", "new@example.com", "password", 65.0, 175.0) as AuthResult.Success

        assertEquals(65.0, result.user.weightKg, 0.001)
        coVerify { dao.insert(any()) }
    }

    @Test
    fun `registering online uses the server's userId, not a locally-generated one`() = runTest {
        // Regression test: the local id must match what the server's auth_token resolves to,
        // or every subsequent sync call (workouts, profile, etc.) gets rejected as a mismatch.
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { dao.getByEmail(any()) } returns null
        coEvery { api.register(any()) } returns Response.success(
            AuthResponse(success = true, message = "ok", userId = "server-assigned-id", token = "tok")
        )

        val result = repository.register("name", "new@example.com", "password", 65.0, 175.0) as AuthResult.Success

        assertEquals("server-assigned-id", result.user.id)
        assertEquals("tok", result.user.authToken)
    }

    @Test
    fun `updateProfile succeeds locally even when the sync push throws`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        val localUser = sampleUser()
        coEvery { dao.getById("u1") } returns localUser
        coEvery { api.updateProfile(any(), any()) } throws java.io.IOException("no connection")

        val result = repository.updateProfile("u1", "newname", 80.0, 185.0, showOnLeaderboard = true, authToken = "token")

        assertTrue(result is ProfileUpdateResult.Success)
        val updated = (result as ProfileUpdateResult.Success).user
        assertEquals("newname", updated.username)
        assertEquals(80.0, updated.weightKg, 0.001)
        coVerify { dao.update(match { it.username == "newname" && it.weightKg == 80.0 }) }
    }

    @Test
    fun `updateProfile passes showOnLeaderboard through to the server and local storage`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { dao.getById("u1") } returns sampleUser()
        val requestSlot = slot<UpdateProfileRequest>()
        coEvery { api.updateProfile(capture(requestSlot), any()) } returns Response.success(SimpleResponse(true, "ok"))

        val result = repository.updateProfile("u1", "newname", 80.0, 185.0, showOnLeaderboard = false, authToken = "token")

        assertTrue(result is ProfileUpdateResult.Success)
        assertEquals(false, (result as ProfileUpdateResult.Success).user.showOnLeaderboard)
        assertEquals(false, requestSlot.captured.showOnLeaderboard)
        coVerify { dao.update(match { !it.showOnLeaderboard }) }
    }

    @Test
    fun `changePassword rejects an incorrect current password without touching Room`() = runTest {
        val localUser = sampleUser(passwordHash = PasswordUtil.hash("correct-password"))
        coEvery { dao.getById("u1") } returns localUser

        val result = repository.changePassword("u1", "wrong-password", "new-password", authToken = null)

        assertTrue(result is ProfileUpdateResult.Failure)
        coVerify(exactly = 0) { dao.update(any()) }
    }

    @Test
    fun `changePassword accepts the correct current password and the new hash verifies`() = runTest {
        val localUser = sampleUser(passwordHash = PasswordUtil.hash("correct-password"))
        coEvery { dao.getById("u1") } returns localUser
        val updatedSlot = slot<UserEntity>()
        coEvery { dao.update(capture(updatedSlot)) } returns Unit

        val result = repository.changePassword("u1", "correct-password", "new-password", authToken = null)

        assertTrue(result is ProfileUpdateResult.Success)
        assertTrue(PasswordUtil.verify("new-password", updatedSlot.captured.passwordHash))
    }

    private fun sampleUser(passwordHash: String = "irrelevant") = UserEntity(
        id = "u1", username = "user", email = "user@example.com", passwordHash = passwordHash,
        weightKg = 70.0, heightCm = 170.0, dateJoined = 0L
    )
}
