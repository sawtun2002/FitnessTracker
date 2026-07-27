package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.LeaderboardEntryDto
import com.example.fitnesstracker.data.remote.RetrofitClient
import com.example.fitnesstracker.util.NetworkUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class LeaderboardResult {
    data class Success(val entries: List<LeaderboardEntryDto>, val you: LeaderboardEntryDto?) : LeaderboardResult()
    data class Failure(val message: String) : LeaderboardResult()
    object Offline : LeaderboardResult()
}

/** Network-only - a leaderboard is inherently a live cross-user comparison, not something to cache locally. */
class LeaderboardRepository(
    context: Context,
    private val api: FitnessApiService = RetrofitClient.api
) {
    private val appContext = context.applicationContext

    suspend fun fetchLeaderboard(days: Int, authToken: String?): LeaderboardResult = withContext(Dispatchers.IO) {
        if (authToken == null || !NetworkUtil.isOnline(appContext)) {
            return@withContext LeaderboardResult.Offline
        }
        try {
            val response = api.getLeaderboard(days, authToken)
            val body = response.body()
            if (response.isSuccessful && body != null && body.success) {
                LeaderboardResult.Success(body.entries, body.you)
            } else {
                LeaderboardResult.Failure("Couldn't load the leaderboard")
            }
        } catch (e: Exception) {
            LeaderboardResult.Failure("Couldn't reach the server")
        }
    }
}
