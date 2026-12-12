package com.adjoetest.app.user

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

/**
 * Persists a generated UUID v4 in SharedPreferences to stand in for the
 * logged-in customer identifier.
 *
 * The generated ID is stable across app launches, persistent, non-PII,
 * URL-safe, and valid UTF-8. In production, replace this with the authenticated
 * customer ID that matches the `user_uuid` your backend receives in adjoe
 * server-to-server (S2S) payout callbacks.
 */
class UserIdStore(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    @Synchronized
    fun getOrCreateUserId(): String {
        val existing = prefs.getString(KEY_USER_ID, null)
        if (!existing.isNullOrBlank()) {
            return existing
        }
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_USER_ID, created).apply()
        return created
    }

    companion object {
        const val PREFS_NAME = "quickbite_prefs"
        const val KEY_USER_ID = "user_id"
    }
}
