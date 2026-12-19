package com.example.util

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/**
 * Stores a salted SHA-256 hash of the 4-digit Admin Panel PIN in SharedPreferences.
 * Default PIN is "1234" until changed by the store owner inside the Admin Panel.
 */
class AdminPinManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isUsingDefaultPin(): Boolean = !prefs.contains(KEY_PIN_HASH)

    fun verifyPin(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_PIN_HASH, null) ?: hashPin(DEFAULT_PIN)
        return hashPin(pin) == storedHash
    }

    fun updatePin(newPin: String) {
        prefs.edit().putString(KEY_PIN_HASH, hashPin(newPin)).apply()
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$SALT:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val PREFS_NAME = "murshidabad_admin_pin"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val SALT = "murshidabad_bazar_local_pin_v1"
        const val DEFAULT_PIN = "1234"
    }
}
