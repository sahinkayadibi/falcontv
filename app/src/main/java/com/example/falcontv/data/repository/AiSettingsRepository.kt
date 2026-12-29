package com.example.falcontv.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore

class AiSettingsRepository(private val context: Context) {

    private val sharedPreferences: SharedPreferences = createSafeSharedPreferences()

    private fun createSafeSharedPreferences(): SharedPreferences {
        val prefsName = PREFS_NAME
        return try {
            createEncryptedSharedPreferences(prefsName)
        } catch (e: Exception) {
            if ((e is GeneralSecurityException) || (e is IOException)) {
                Log.e("AiSettingsRepo", "Error creating EncryptedSharedPreferences, resetting.", e)
                recoverAndCreateEncaredPreferences(prefsName)
            } else {
                throw e
            }
        }
    }

    private fun createEncryptedSharedPreferences(prefsName: String): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            prefsName,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private fun recoverAndCreateEncaredPreferences(prefsName: String): SharedPreferences {
        try {
            if (!context.deleteSharedPreferences(prefsName)) {
                val dir = File(context.applicationInfo.dataDir, "shared_prefs")
                val prefsFile = File(dir, "$prefsName.xml")
                if (prefsFile.exists()) prefsFile.delete()
            }

            return createEncryptedSharedPreferences(prefsName).also {
                Log.w("AiSettingsRepo", "Bozuk şifreli ayar dosyası sıfırlandı")
            }
        } catch (e: Exception) {
            Log.e("AiSettingsRepo", "Failed to recover after deleting prefs file, trying to delete master key.", e)
            return try {
                val keyStore = KeyStore.getInstance("AndroidKeyStore")
                keyStore.load(null)
                keyStore.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)

                createEncryptedSharedPreferences(prefsName).also {
                    Log.w("AiSettingsRepo", "Bozuk şifreli ayar dosyası (Keystore dahil) sıfırlandı")
                }
            } catch (e2: Exception) {
                Log.e("AiSettingsRepo", "Failed to create EncryptedSharedPreferences completely, falling back to dummy", e2)
                context.getSharedPreferences("${prefsName}_fallback", Context.MODE_PRIVATE)
            }
        }
    }

    fun saveApiKey(apiKey: String): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) return false
        sharedPreferences.edit { putString(KEY_API_KEY, trimmed) }
        return true
    }

    fun getApiKey(): String? {
        return sharedPreferences.getString(KEY_API_KEY, null)?.trim()?.takeIf { it.isNotBlank() }
    }

    fun hasSavedApiKey(): Boolean = !getApiKey().isNullOrBlank()

    companion object {
        private const val PREFS_NAME = "ai_secure_prefs"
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