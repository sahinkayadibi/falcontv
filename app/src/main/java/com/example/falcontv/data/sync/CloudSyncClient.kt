package com.example.falcontv.data.sync

import com.example.falcontv.data.scraper.ResilientDns
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Pure HTTPS REST client for Cloud Sync (Firebase Realtime Database REST API).
 * Zero Google Play Services dependency — works identically on Phones, Android TV, and Amazon Firestick.
 */
class CloudSyncClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(ResilientDns)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build(),
    private val gson: Gson = Gson()
) {

    fun normalizeCloudBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return withScheme
    }

    fun resolveEffectiveCloudBaseUrl(customUrl: String): String {
        val normalized = normalizeCloudBaseUrl(customUrl)
        return normalized.ifBlank { DEFAULT_CLOUD_SYNC_URL }
    }

    fun buildChannelEndpointUrl(rawBaseUrl: String, channelId: String): String? {
        val normalized = normalizeCloudBaseUrl(rawBaseUrl)
        if (normalized.isBlank() || channelId.isBlank()) return null

        val queryIdx = normalized.indexOf('?')
        val basePart = (if (queryIdx >= 0) normalized.substring(0, queryIdx) else normalized)
            .trimEnd('/')
            .removeSuffix(".json")
            .trimEnd('/')
        val queryPart = if (queryIdx >= 0) normalized.substring(queryIdx) else ""
        val safeChannel = channelId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        if (basePart.isBlank() || safeChannel.isBlank()) return null

        return "$basePart/falcontv_sync_v1/$safeChannel.json$queryPart"
    }

    suspend fun pull(
        rawBaseUrl: String,
        channelId: String
    ): Result<SyncEncryptedEnvelope?> = withContext(Dispatchers.IO) {
        val endpoint = buildChannelEndpointUrl(rawBaseUrl, channelId)
            ?: return@withContext Result.failure(IllegalArgumentException("Geçersiz bulut eşitleme adresi."))

        val req = Request.Builder()
            .url(endpoint)
            .get()
            .header("Accept", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty().trim()
                if (resp.code == 404) {
                    return@use null
                }
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Bulut sunucu hatası (HTTP ${resp.code}).")
                }
                if (body.isBlank() || body == "null" || body == "{}") {
                    return@use null
                }
                val parsed = gson.fromJson(body, SyncEncryptedEnvelope::class.java)
                if (parsed == null || parsed.cipherTextBase64.isBlank() || parsed.ivBase64.isBlank()) {
                    null
                } else {
                    parsed
                }
            }
        }
    }

    suspend fun push(
        rawBaseUrl: String,
        channelId: String,
        envelope: SyncEncryptedEnvelope
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val endpoint = buildChannelEndpointUrl(rawBaseUrl, channelId)
            ?: return@withContext Result.failure(IllegalArgumentException("Geçersiz bulut eşitleme adresi."))

        val body = gson.toJson(envelope).toRequestBody(JSON_MEDIA_TYPE)
        val req = Request.Builder()
            .url(endpoint)
            .put(body)
            .header("Accept", "application/json")
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Bulut kaydı başarısız (HTTP ${resp.code}).")
                }
            }
        }
    }

    suspend fun delete(
        rawBaseUrl: String,
        channelId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val endpoint = buildChannelEndpointUrl(rawBaseUrl, channelId)
            ?: return@withContext Result.failure(IllegalArgumentException("Geçersiz bulut eşitleme adresi."))

        val req = Request.Builder()
            .url(endpoint)
            .delete()
            .build()

        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    throw IllegalStateException("Bulut temizleme başarısız (HTTP ${resp.code}).")
                }
            }
        }
    }

    companion object {
        const val DEFAULT_CLOUD_SYNC_URL =
            "https://falcontv-e53b1-default-rtdb.europe-west1.firebasedatabase.app"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
