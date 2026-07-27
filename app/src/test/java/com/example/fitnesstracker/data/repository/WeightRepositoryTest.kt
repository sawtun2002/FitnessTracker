package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.WeightEntryDao
import com.example.fitnesstracker.data.local.WeightEntryEntity
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightRepositoryTest {

    private val dao = mockk<WeightEntryDao>(relaxed = true)
    private val context: Context = mockk<Context>().also { every { it.applicationContext } returns it }
    private val repository = WeightRepository(context, dao)

    @Test
    fun `recordWeight inserts an entry for the given user and weight`() = runTest {
        repository.recordWeight("u1", 82.5)

        coVerify { dao.insert(match { it.userId == "u1" && it.weightKg == 82.5 }) }
    }

    @Test
    fun `getAllForUser maps entities to domain entries in the same order`() = runTest {
        every { dao.getAllForUser("u1") } returns flowOf(
            listOf(
                WeightEntryEntity(id = "1", userId = "u1", weightKg = 80.0, dateMillis = 1000L),
                WeightEntryEntity(id = "2", userId = "u1", weightKg = 79.5, dateMillis = 2000L)
            )
        )

        val entries = repository.getAllForUser("u1").first()

        assertEquals(2, entries.size)
        assertEquals(80.0, entries[0].weightKg, 0.001)
        assertEquals(79.5, entries[1].weightKg, 0.001)
        assertEquals(1000L, entries[0].date.time)
    }
}
