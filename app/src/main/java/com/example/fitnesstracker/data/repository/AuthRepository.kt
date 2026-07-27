package com.example.fitnesstracker.data.repository

import android.content.Context
import com.example.fitnesstracker.data.local.AppDatabase
import com.example.fitnesstracker.data.local.GoalDao
import com.example.fitnesstracker.data.local.UserDao
import com.example.fitnesstracker.data.local.UserEntity
import com.example.fitnesstracker.data.local.WeightEntryDao
import com.example.fitnesstracker.data.local.WorkoutDao
import com.example.fitnesstracker.data.remote.FitnessApiService
import com.example.fitnesstracker.data.remote.ForgotPasswordRequest
import com.example.fitnesstracker.data.remote.LoginRequest
import com.example.fitnesstracker.data.remote.RegisterRequest
import com.example.fitnesstracker.data.remote.ResetPasswordRequest
import com.example.fitnesstracker.data.remote.RetrofitClient
import com.example.fitnesstracker.data.remote.UpdateProfileRequest
import com.example.fitnesstracker.util.NetworkUtil
import com.example.fitnesstracker.util.PasswordUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Failure(val message: String) : AuthResult()
}

sealed class ProfileUpdateResult {
    data class Success(val user: UserEntity) : ProfileUpdateResult()
    data class Failure(val message: String) : ProfileUpdateResult()
}

sealed class AccountDeletionResult {
    object Success : AccountDeletionResult()
    data class Failure(val message: String) : AccountDeletionResult()
}

sealed class PasswordResetResult {
    object Success : PasswordResetResult()
    data class Failure(val message: String) : PasswordResetResult()
}

// dao/api are constructor params (defaulted to the real singletons) rather than
// looked up internally, so tests can substitute fakes without a DI framework.
class AuthRepository(
    context: Context,
    private val dao: UserDao = AppDatabase.getInstance(context).userDao(),
    private val workoutDao: WorkoutDao = AppDatabase.getInstance(context).workoutDao(),
    private val goalDao: GoalDao = AppDatabase.getInstance(context).goalDao(),
    private val weightEntryDao: WeightEntryDao = AppDatabase.getInstance(context).weightEntryDao(),
    private val api: FitnessApiService = RetrofitClient.api
) {

    private val appContext = context.applicationContext

    suspend fun register(username: String, email: String, password: String, weightKg: Double, heightCm: Double): AuthResult =
        withContext(Dispatchers.IO) {
            if (dao.getByEmail(email) != null) return@withContext AuthResult.Failure("Email already registered")

            val hashed = PasswordUtil.hash(password)
            var token: String? = null
            var serverUserId: String? = null

            // Register against the MySQL backend when online; still allow local-only
            // account creation offline so the app remains usable without a connection.
            if (NetworkUtil.isOnline(appContext)) {
                try {
                    val response = api.register(RegisterRequest(username, email, password, weightKg, heightCm))
                    if (response.isSuccessful && response.body()?.success == true) {
                        token = response.body()?.token
                        serverUserId = response.body()?.userId
                    } else {
                        return@withContext AuthResult.Failure(response.body()?.message ?: "Registration failed")
                    }
                } catch (_: Exception) {
                    // Fall through to local-only account; will need to sync later.
                }
            }

            // Must match the server's id (like login() already does below) - otherwise every
            // future sync call sends a userId that doesn't match what the token authenticates
            // to, and the server rejects it.
            val user = UserEntity(
                id = serverUserId ?: UUID.randomUUID().toString(), username = username, email = email,
                passwordHash = hashed, weightKg = weightKg, heightCm = heightCm,
                dateJoined = System.currentTimeMillis(), authToken = token
            )
            dao.insert(user)
            AuthResult.Success(user)
        }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        // Try the server first so we get a fresh token and catch password changes made elsewhere.
        if (NetworkUtil.isOnline(appContext)) {
            try {
                val response = api.login(LoginRequest(email, password))
                if (response.isSuccessful && response.body()?.success == true) {
                    val body = response.body()!!
                    val existing = dao.getByEmail(email)
                    val updated = (existing ?: UserEntity(
                        id = body.userId ?: UUID.randomUUID().toString(),
                        username = email.substringBefore("@"), email = email,
                        passwordHash = PasswordUtil.hash(password),
                        weightKg = body.weightKg ?: DEFAULT_WEIGHT_KG,
                        heightCm = body.heightCm ?: DEFAULT_HEIGHT_CM,
                        dateJoined = System.currentTimeMillis()
                    )).copy(authToken = body.token)
                    dao.insert(updated)
                    return@withContext AuthResult.Success(updated)
                }
            } catch (_: Exception) {
                // Fall through to offline login below.
            }
        }

        // Offline fallback: verify against the locally-stored hash.
        val local = dao.getByEmail(email) ?: return@withContext AuthResult.Failure("No account found offline")
        return@withContext if (PasswordUtil.verify(password, local.passwordHash)) {
            AuthResult.Success(local)
        } else {
            AuthResult.Failure("Incorrect password")
        }
    }

    /**
     * Offline-first, same shape as WorkoutRepository.logWorkout: Room is updated
     * immediately (always succeeds), the server push is best-effort and NOT
     * retried later if it fails - profile edits are infrequent enough that a
     * dirty-flag/retry-queue (like workouts have) isn't worth the complexity.
     */
    suspend fun updateProfile(
        userId: String, username: String, weightKg: Double, heightCm: Double,
        showOnLeaderboard: Boolean, authToken: String?
    ): ProfileUpdateResult = withContext(Dispatchers.IO) {
        val current = dao.getById(userId) ?: return@withContext ProfileUpdateResult.Failure("User not found")
        val updated = current.copy(
            username = username, weightKg = weightKg, heightCm = heightCm, showOnLeaderboard = showOnLeaderboard
        )
        dao.update(updated)

        if (authToken != null && NetworkUtil.isOnline(appContext)) {
            try {
                api.updateProfile(UpdateProfileRequest(username, weightKg, heightCm, showOnLeaderboard = showOnLeaderboard), authToken)
            } catch (_: Exception) {
                // Local edit still wins; see class-level note on why this isn't retried.
            }
        }
        ProfileUpdateResult.Success(updated)
    }

    /** Local-only: there's no photo column/endpoint on the backend, so this never pushes to the server. */
    suspend fun updateProfilePhoto(userId: String, photoPath: String): ProfileUpdateResult = withContext(Dispatchers.IO) {
        val current = dao.getById(userId) ?: return@withContext ProfileUpdateResult.Failure("User not found")
        val updated = current.copy(photoPath = photoPath)
        dao.update(updated)
        ProfileUpdateResult.Success(updated)
    }

    suspend fun changePassword(
        userId: String, currentPassword: String, newPassword: String, authToken: String?
    ): ProfileUpdateResult = withContext(Dispatchers.IO) {
        val current = dao.getById(userId) ?: return@withContext ProfileUpdateResult.Failure("User not found")
        if (!PasswordUtil.verify(currentPassword, current.passwordHash)) {
            return@withContext ProfileUpdateResult.Failure("Current password is incorrect")
        }

        val updated = current.copy(passwordHash = PasswordUtil.hash(newPassword))
        dao.update(updated)

        if (authToken != null && NetworkUtil.isOnline(appContext)) {
            try {
                api.updateProfile(
                    UpdateProfileRequest(
                        current.username, current.weightKg, current.heightCm,
                        currentPassword = currentPassword, newPassword = newPassword
                    ),
                    authToken
                )
            } catch (_: Exception) {
                // Local edit still wins; see class-level note on why this isn't retried.
            }
        }
        ProfileUpdateResult.Success(updated)
    }

    /**
     * GDPR Art. 17 (right to erasure). Deletes the server row first when possible -
     * workouts/goals cascade automatically (see backend/sql/schema.sql's foreign
     * keys) - then always deletes local data regardless, so a user isn't stuck
     * unable to erase their own device data just because they're offline.
     */
    suspend fun deleteAccount(userId: String, password: String, authToken: String?): AccountDeletionResult =
        withContext(Dispatchers.IO) {
            val current = dao.getById(userId) ?: return@withContext AccountDeletionResult.Failure("User not found")
            if (!PasswordUtil.verify(password, current.passwordHash)) {
                return@withContext AccountDeletionResult.Failure("Incorrect password")
            }

            if (authToken != null && NetworkUtil.isOnline(appContext)) {
                try {
                    api.deleteAccount(authToken)
                } catch (_: Exception) {
                    // Local deletion still proceeds below - see class-level note.
                }
            }

            workoutDao.deleteAllForUser(userId)
            goalDao.deleteAllForUser(userId)
            weightEntryDao.deleteAllForUser(userId)
            dao.deleteById(userId)
            current.photoPath?.let { File(it).delete() }

            AccountDeletionResult.Success
        }

    /**
     * Both password-reset steps need connectivity - there's no meaningful offline
     * fallback for "I forgot my password" (the whole point is proving identity
     * through a channel other than the password itself).
     */
    suspend fun requestPasswordReset(email: String): PasswordResetResult = withContext(Dispatchers.IO) {
        if (!NetworkUtil.isOnline(appContext)) {
            return@withContext PasswordResetResult.Failure("This requires an internet connection")
        }
        try {
            val response = api.forgotPassword(ForgotPasswordRequest(email))
            if (response.isSuccessful && response.body()?.success == true) {
                PasswordResetResult.Success
            } else {
                PasswordResetResult.Failure(response.body()?.message ?: "Something went wrong")
            }
        } catch (_: Exception) {
            PasswordResetResult.Failure("Couldn't reach the server")
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): PasswordResetResult = withContext(Dispatchers.IO) {
        if (!NetworkUtil.isOnline(appContext)) {
            return@withContext PasswordResetResult.Failure("This requires an internet connection")
        }
        try {
            val response = api.resetPassword(ResetPasswordRequest(email, code, newPassword))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                // Keep any locally-cached copy of this account in sync so offline
                // login still works afterward, on this same device.
                dao.getByEmail(email)?.let { dao.update(it.copy(passwordHash = PasswordUtil.hash(newPassword))) }
                PasswordResetResult.Success
            } else {
                PasswordResetResult.Failure(body?.message ?: "Invalid or expired code")
            }
        } catch (_: Exception) {
            PasswordResetResult.Failure("Couldn't reach the server")
        }
    }

    companion object {
        // Last-resort fallback only: used if the server response is somehow missing
        // weight/height (e.g. an older backend build) so login doesn't crash.
        private const val DEFAULT_WEIGHT_KG = 70.0
        private const val DEFAULT_HEIGHT_CM = 170.0
    }
}
