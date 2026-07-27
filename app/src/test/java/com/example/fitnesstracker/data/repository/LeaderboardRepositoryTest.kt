package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.LeaderboardEntryDto
import com.example.fitnesstracker.data.remote.LeaderboardResponse
import com.example.fitnesstracker.util.NetworkUtil
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class LeaderboardRepositoryTest {

    private val api = mockk<FitnessApiService>()
    private val context: Context = mockk<Context>().also { every { it.applicationContext } returns it }
    private val repository = LeaderboardRepository(context, api)

    @Before
    fun setUp() {
        mockkObject(NetworkUtil)
    }

    @After
    fun tearDown() {
        unmockkObject(NetworkUtil)
    }

    @Test
    fun `returns Offline without calling the API when there is no auth token`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true

        val result = repository.fetchLeaderboard(7, authToken = null)

        assertTrue(result is LeaderboardResult.Offline)
    }

    @Test
    fun `returns Offline without calling the API when there is no connectivity`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns false

        val result = repository.fetchLeaderboard(7, authToken = "token")

        assertTrue(result is LeaderboardResult.Offline)
    }

    @Test
    fun `returns Success with entries and your rank on a successful response`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        val you = LeaderboardEntryDto(username = "me", workoutCount = 2, rank = 5)
        val entries = listOf(LeaderboardEntryDto(username = "champ", workoutCount = 10))
        coEvery { api.getLeaderboard(7, "token") } returns Response.success(LeaderboardResponse(true, entries, you))

        val result = repository.fetchLeaderboard(7, authToken = "token")

        require(result is LeaderboardResult.Success)
        assertTrue(result.entries == entries)
        assertTrue(result.you == you)
    }

    @Test
    fun `returns Failure on an HTTP error response`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { api.getLeaderboard(7, "token") } returns Response.error(500, "server error".toResponseBody(null))

        val result = repository.fetchLeaderboard(7, authToken = "token")

        assertTrue(result is LeaderboardResult.Failure)
    }

    @Test
    fun `returns Failure when the call throws`() = runTest {
        every { NetworkUtil.isOnline(any()) } returns true
        coEvery { api.getLeaderboard(7, "token") } throws java.io.IOException("no connection")

        val result = repository.fetchLeaderboard(7, authToken = "token")

        assertTrue(result is LeaderboardResult.Failure)
    }
}
