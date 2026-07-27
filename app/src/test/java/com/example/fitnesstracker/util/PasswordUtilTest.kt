package com.example.fitnesstracker.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordUtilTest {

    @Test
    fun `verify accepts the correct password`() {
        val hash = PasswordUtil.hash("correct-horse-battery-staple")
        assertTrue(PasswordUtil.verify("correct-horse-battery-staple", hash))
    }

    @Test
    fun `verify rejects the wrong password`() {
        val hash = PasswordUtil.hash("correct-horse-battery-staple")
        assertFalse(PasswordUtil.verify("wrong-password", hash))
    }

    @Test
    fun `two hashes of the same password use different salts`() {
        val first = PasswordUtil.hash("same-password")
        val second = PasswordUtil.hash("same-password")
        assertFalse(first == second)
        // ...but both still verify correctly against the same plaintext.
        assertTrue(PasswordUtil.verify("same-password", first))
        assertTrue(PasswordUtil.verify("same-password", second))
    }

    @Test
    fun `stored hash format preserves iteration count for algorithm agility`() {
        val hash = PasswordUtil.hash("some-password", iterations = 50_000)
        val iterations = hash.substringBefore(":").toInt()
        assertEquals(50_000, iterations)
        // A hash stored under a different iteration count still verifies correctly.
        assertTrue(PasswordUtil.verify("some-password", hash))
    }

    @Test
    fun `verify rejects a malformed stored hash instead of throwing`() {
        assertFalse(PasswordUtil.verify("password", "not-a-real-hash"))
    }
}
