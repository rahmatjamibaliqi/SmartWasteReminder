package com.example.smartwastereminder.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "WasteReminderSession"
        private const val KEY_IS_LOGGED_IN = "isLoggedIn"
        private const val KEY_IS_GUEST = "isGuest"
        private const val KEY_USER_ID = "userId"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_RT = "rt"
        private const val KEY_RW = "rw"
        private const val KEY_FIREBASE_UID = "firebaseUid"
    }

    /**
     * Create login session untuk user yang sudah register
     */
    fun createLoginSession(userId: Int, username: String, email: String) {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putBoolean(KEY_IS_GUEST, false)
            putInt(KEY_USER_ID, userId)
            putString(KEY_USERNAME, username)
            putString(KEY_EMAIL, email)
            apply()
        }
    }

    /**
     * Create guest session untuk user yang skip login
     */
    fun createGuestSession() {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putBoolean(KEY_IS_GUEST, true)
            putInt(KEY_USER_ID, -1)
            putString(KEY_USERNAME, "Guest")
            putString(KEY_EMAIL, "")
            apply()
        }
    }

    /**
     * Save RT/RW info
     */
    fun saveRtRw(rt: String, rw: String) {
        prefs.edit().apply {
            putString(KEY_RT, rt)
            putString(KEY_RW, rw)
            apply()
        }
    }

    /**
     * Save Firebase UID
     */
    fun saveFirebaseUid(uid: String) {
        prefs.edit().apply {
            putString(KEY_FIREBASE_UID, uid)
            apply()
        }
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    fun isGuest(): Boolean = prefs.getBoolean(KEY_IS_GUEST, false)

    fun getUserId(): Int = prefs.getInt(KEY_USER_ID, -1)

    fun getUsername(): String? = prefs.getString(KEY_USERNAME, null)

    fun getEmail(): String? = prefs.getString(KEY_EMAIL, null)

    fun getRt(): String = prefs.getString(KEY_RT, "01") ?: "01"

    fun getRw(): String = prefs.getString(KEY_RW, "01") ?: "01"

    fun getFirebaseUid(): String? = prefs.getString(KEY_FIREBASE_UID, null)

    /**
     * Logout dan clear semua session data
     */
    fun logout() {
        prefs.edit().clear().apply()
    }

    /**
     * Update username setelah edit profile
     */
    fun updateUsername(newUsername: String) {
        prefs.edit().putString(KEY_USERNAME, newUsername).apply()
    }
}