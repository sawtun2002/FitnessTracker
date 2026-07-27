package com.example.fitnesstracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteProjectionTest {

    @Test
    fun `empty route projects to no points`() {
        assertTrue(RouteProjection.project(emptyList(), 300f, 200f, 20f).isEmpty())
    }

    @Test
    fun `single point projects to the view center without crashing`() {
        val projected = RouteProjection.project(listOf(1.0 to 1.0), 300f, 200f, 20f)
        assertEquals(1, projected.size)
        assertEquals(150f, projected.first().x, 0.01f)
        assertEquals(100f, projected.first().y, 0.01f)
    }

    @Test
    fun `every projected point lands within the view bounds`() {
        val route = listOf(1.0 to 1.0, 1.001 to 1.002, 1.002 to 1.0015, 0.999 to 1.003)
        val projected = RouteProjection.project(route, width = 400f, height = 250f, padding = 16f)

        assertEquals(route.size, projected.size)
        projected.forEach { point ->
            assertTrue("x=${point.x} out of bounds", point.x in 0f..400f)
            assertTrue("y=${point.y} out of bounds", point.y in 0f..250f)
        }
    }

    @Test
    fun `north is up - the point with the highest latitude has the smallest y`() {
        val route = listOf(1.0 to 1.0, 2.0 to 1.0)
        val projected = RouteProjection.project(route, width = 300f, height = 300f, padding = 20f)
        assertTrue(projected[1].y < projected[0].y)
    }
}
