package com.example.fitnesstracker.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * PBKDF2-HMAC-SHA256 with a per-password salt and a stored iteration count
 * (OWASP-recommended 210k as of 2023), so the work factor can be raised later
 * without breaking verification of hashes stored under the old count.
 *
 * Uses kotlin-stdlib's Base64 (not android.util.Base64) so this is plain-JVM
 * testable and doesn't depend on API level (java.util.Base64 needs API 26+).
 */
@OptIn(ExperimentalEncodingApi::class)
object PasswordUtil {

    private const val ITERATIONS = 210_000
    private const val KEY_LENGTH_BITS = 256

    fun hash(password: String, salt: ByteArray = generateSalt(), iterations: Int = ITERATIONS): String {
        val derived = pbkdf2(password, salt, iterations)
        return "$iterations:${Base64.encode(salt)}:${Base64.encode(derived)}"
    }

    fun verify(password: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 3) return false
        val iterations = parts[0].toIntOrNull() ?: return false
        return try {
            val salt = Base64.decode(parts[1])
            val expected = Base64.decode(parts[2])
            val actual = pbkdf2(password, salt, iterations)
            MessageDigest.isEqual(actual, expected)
        } catch (e: IllegalArgumentException) {
            false // malformed base64 in a corrupt/foreign stored hash
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun generateSalt(): ByteArray {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes
    }
}
