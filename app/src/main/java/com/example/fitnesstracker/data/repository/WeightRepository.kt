package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.WeightEntryDao
import com.example.fitnesstracker.data.local.WeightEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

data class WeightEntry(val date: Date, val weightKg: Double)

/** Local-only, like GoalRepository - there's no backend weight-history table/endpoint. */
class WeightRepository(
    context: Context,
    private val dao: WeightEntryDao = AppDatabase.getInstance(context).weightEntryDao()
) {
    fun getAllForUser(userId: String): Flow<List<WeightEntry>> =
        dao.getAllForUser(userId).map { entities -> entities.map { WeightEntry(Date(it.dateMillis), it.weightKg) } }

    suspend fun recordWeight(userId: String, weightKg: Double) = withContext(Dispatchers.IO) {
        dao.insert(WeightEntryEntity(id = UUID.randomUUID().toString(), userId = userId, weightKg = weightKg, dateMillis = System.currentTimeMillis()))
    }
}
