package com.example.falcontv.data.repository

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class AiSettingsRepository(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "ai_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveApiKey(apiKey: String): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) return false
        sharedPreferences.edit().putString(KEY_API_KEY, trimmed).apply()
        return true
    }

    fun getApiKey(): String? {
        return sharedPreferences.getString(KEY_API_KEY, null)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun hasSavedApiKey(): Boolean = !getApiKey().isNullOrBlank()

    companion object {
        private const val KEY_API_KEY = "gemini_api_key"

        fun maskApiKey(rawKey: String?): String {
            val trimmed = rawKey?.trim().orEmpty()
            if (trimmed.isBlank()) return ""
            return when {
                trimmed.length <= 6 -> "••••••"
                trimmed.length <= 10 -> "${trimmed.take(2)}••••${trimmed.takeLast(2)}"
                else -> "${trimmed.take(4)}••••••${trimmed.takeLast(4)}"
            }
        }
    }
}