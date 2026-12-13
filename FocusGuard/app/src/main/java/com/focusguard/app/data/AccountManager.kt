package com.focusguard.app.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Handles signup/login against the per-account .db files.
 * Password is never stored in plain text — only a salted SHA-256 hash,
 * saved inside that account's own database file.
 */
object AccountManager {

    private const val PREFS = "focus_guard_session"
    private const val KEY_CURRENT_USER = "current_username"

    fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray())
        val bytes = digest.digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun signUp(context: Context, username: String, password: String): Result<Unit> {
        if (username.isBlank() || password.length < 4) {
            return Result.failure(IllegalArgumentException("Username required, password at least 4 characters"))
        }
        val dbFile = AppDatabase.dbFile(context, username)
        if (dbFile.exists()) {
            return Result.failure(IllegalStateException("An account with this username already exists on this device"))
        }
        val db = AppDatabase.open(context, username)
        val salt = newSalt()
        db.accountDao().insert(
            AccountSettings(
                username = username,
                passwordHash = hash(password, salt),
                salt = salt
            )
        )
        db.close()
        return Result.success(Unit)
    }

    suspend fun login(context: Context, username: String, password: String): Result<Unit> {
        val dbFile = AppDatabase.dbFile(context, username)
        if (!dbFile.exists()) {
            return Result.failure(IllegalStateException("No account found with that username on this device"))
        }
        val db = AppDatabase.open(context, username)
        val settings = db.accountDao().get()
        db.close()
        if (settings == null || settings.passwordHash != hash(password, settings.salt)) {
            return Result.failure(IllegalStateException("Incorrect password"))
        }
        setCurrentUser(context, username)
        return Result.success(Unit)
    }

    fun setCurrentUser(context: Context, username: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CURRENT_USER, username).apply()
    }

    fun currentUser(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CURRENT_USER, null)

    fun logout(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_CURRENT_USER).apply()
    }

    fun currentDatabase(context: Context): AppDatabase? {
        val user = currentUser(context) ?: return null
        return AppDatabase.open(context, user)
    }
}
