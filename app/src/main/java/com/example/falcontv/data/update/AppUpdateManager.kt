package com.example.falcontv.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val versionCode: Int? = null,
    val apkUrl: String,
    val releaseNotes: String = "",
    val releaseTitle: String = "",
    val apkSizeBytes: Long = 0L,
    val publishedAt: String = "",
    val mandatory: Boolean = false
)

sealed class AppUpdateState {
    data object Idle : AppUpdateState()
    data object Checking : AppUpdateState()
    data class UpToDate(val currentVersionName: String, val checkedAtMs: Long = System.currentTimeMillis()) : AppUpdateState()
    data class Available(val info: AppUpdateInfo) : AppUpdateState()
    data class Downloading(
        val info: AppUpdateInfo,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val progressPercent: Int
    ) : AppUpdateState()
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFilePath: String,
        val needsInstallPermission: Boolean = false
    ) : AppUpdateState()
    data class Error(val message: String, val isSilent: Boolean = false) : AppUpdateState()
}

/**
 * Pure helper for parsing GitHub Releases or custom `update.json` manifests
 * and comparing semantic version strings / versionCodes.
 */
object AppUpdateHelper {

    const val DEFAULT_UPDATE_FEED_URL =
        "https://api.github.com/repos/sahinkayadibi/falcontv/releases/latest"

    /**
     * Normalizes user-provided feed URLs:
     * - `https://github.com/owner/repo` or `https://github.com/owner/repo/releases` -> GitHub Releases API URL
     * - Direct JSON URL (`.../update.json` or `api.github.com/...`) -> kept as-is
     */
    fun normalizeFeedUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return DEFAULT_UPDATE_FEED_URL
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val ghRepoMatch = Regex(
            """^https?://(?:www\.)?github\.com/([^/\s]+)/([^/\s#?]+)(?:/releases(?:/latest)?)?/?$""",
            RegexOption.IGNORE_CASE
        ).find(withScheme)
        if (ghRepoMatch != null) {
            val owner = ghRepoMatch.groupValues[1]
            val repo = ghRepoMatch.groupValues[2].removeSuffix(".git")
            return "https://api.github.com/repos/$owner/$repo/releases/latest"
        }
        return withScheme
    }

    /**
     * Parses either a GitHub Releases API response OR a custom `update.json` manifest.
     * Custom JSON schema supported:
     * ```json
     * {
     *   "versionCode": 2,
     *   "versionName": "1.1.0",
     *   "apkUrl": "https://.../falcontv-v1.1.0.apk",
     *   "releaseNotes": "Yeni özellikler...",
     *   "apkSizeBytes": 24500000,
     *   "mandatory": false
     * }
     * ```
     */
    fun parseUpdateManifest(jsonBody: String): AppUpdateInfo? {
        val root = runCatching { JsonParser.parseString(jsonBody) }.getOrNull() ?: return null
        if (!root.isJsonObject) return null
        val obj = root.asJsonObject

        // 1) Custom JSON manifest format
        val customApkUrl = obj.stringOrBlank("apkUrl")
            .ifBlank { obj.stringOrBlank("downloadUrl") }
            .ifBlank { obj.stringOrBlank("url") }
        val customVersionName = obj.stringOrBlank("versionName")
            .ifBlank { obj.stringOrBlank("version") }
        val customVersionCode = obj.intOrNull("versionCode")

        if (customApkUrl.startsWith("http", ignoreCase = true) &&
            (customVersionName.isNotBlank() || customVersionCode != null)
        ) {
            return AppUpdateInfo(
                versionName = normalizeVersionLabel(customVersionName.ifBlank { customVersionCode.toString() }),
                versionCode = customVersionCode,
                apkUrl = customApkUrl,
                releaseNotes = cleanReleaseNotes(
                    obj.stringOrBlank("releaseNotes")
                        .ifBlank { obj.stringOrBlank("changelog") }
                        .ifBlank { obj.stringOrBlank("notes") }
                ),
                releaseTitle = obj.stringOrBlank("title")
                    .ifBlank { "Falcon TV ${normalizeVersionLabel(customVersionName.ifBlank { customVersionCode.toString() })}" },
                apkSizeBytes = obj.longOrZero("apkSizeBytes").takeIf { it > 0L } ?: obj.longOrZero("size"),
                publishedAt = obj.stringOrBlank("publishedAt"),
                mandatory = obj.boolOrFalse("mandatory") || obj.boolOrFalse("forceUpdate")
            )
        }

        // 2) GitHub Releases API format (`tag_name`, `name`, `body`, `assets[]`)
        val tagName = obj.stringOrBlank("tag_name")
        if (tagName.isBlank()) return null

        val assets = obj.get("assets")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        var bestApkUrl = ""
        var bestApkSize = 0L

        for (elem in assets) {
            if (!elem.isJsonObject) continue
            val asset = elem.asJsonObject
            val assetName = asset.stringOrBlank("name").lowercase(Locale.ROOT)
            val downloadUrl = asset.stringOrBlank("browser_download_url")
            if (assetName.endsWith(".apk") && downloadUrl.startsWith("http", ignoreCase = true)) {
                val isRelease = assetName.contains("release") || !assetName.contains("debug")
                if (bestApkUrl.isBlank() || isRelease) {
                    bestApkUrl = downloadUrl
                    bestApkSize = asset.longOrZero("size")
                    if (isRelease) break
                }
            }
        }
        if (bestApkUrl.isBlank()) return null

        val body = obj.stringOrBlank("body")
        val parsedCodeFromBody = Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val cleanVersion = normalizeVersionLabel(tagName)

        return AppUpdateInfo(
            versionName = cleanVersion,
            versionCode = parsedCodeFromBody,
            apkUrl = bestApkUrl,
            releaseNotes = cleanReleaseNotes(body),
            releaseTitle = obj.stringOrBlank("name").ifBlank { "Falcon TV v$cleanVersion" },
            apkSizeBytes = bestApkSize,
            publishedAt = obj.stringOrBlank("published_at"),
            mandatory = body.contains("[ZORUNLU]", ignoreCase = true) ||
                body.contains("[MANDATORY]", ignoreCase = true)
        )
    }

    /**
     * Cleans raw Markdown formatting (such as `**`, `__`, `` ` ``) and strips out `Full Changelog`
     * links or metadata lines (e.g. `versionCode:` or `[ZORUNLU]`).
     */
    fun cleanReleaseNotes(rawNotes: String): String {
        if (rawNotes.isBlank()) return ""
        return rawNotes.lines()
            .filterNot { line ->
                val trimmed = line.trim()
                trimmed.contains("Full Changelog", ignoreCase = true) ||
                trimmed.contains("versionCode:", ignoreCase = true) ||
                trimmed.equals("[ZORUNLU]", ignoreCase = true) ||
                trimmed.equals("[MANDATORY]", ignoreCase = true)
            }
            .joinToString("\n") { line ->
                line.replace("**", "")
                    .replace("__", "")
                    .replace("`", "")
            }
            .trim()
    }

    fun normalizeVersionLabel(raw: String): String {
        return raw.trim().removePrefix("v").removePrefix("V").trim()
    }

    /**
     * Compares candidate release against currently installed `(currentVersionCode, currentVersionName)`.
     */
    fun isNewerVersion(
        currentVersionCode: Int,
        currentVersionName: String,
        candidate: AppUpdateInfo
    ): Boolean {
        val candidateCode = candidate.versionCode
        if (candidateCode != null && candidateCode > 0 && currentVersionCode > 0) {
            if (candidateCode > currentVersionCode) return true
            if (candidateCode < currentVersionCode) return false
        }
        return compareSemanticVersions(candidate.versionName, currentVersionName) > 0
    }

    fun compareSemanticVersions(a: String, b: String): Int {
        val partsA = extractNumericVersionParts(a)
        val partsB = extractNumericVersionParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    private fun extractNumericVersionParts(version: String): List<Int> {
        val normalized = normalizeVersionLabel(version)
            .substringBefore('-')
            .substringBefore('+')
        return normalized.split('.')
            .mapNotNull { seg -> Regex("""\d+""").find(seg)?.value?.toIntOrNull() }
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    private fun JsonObject.stringOrBlank(key: String): String {
        val el = get(key) ?: return ""
        return if (el.isJsonPrimitive) el.asString.trim() else ""
    }

    private fun JsonObject.intOrNull(key: String): Int? {
        val el = get(key) ?: return null
        return if (el.isJsonPrimitive) runCatching { el.asInt }.getOrNull() else null
    }

    private fun JsonObject.longOrZero(key: String): Long {
        val el = get(key) ?: return 0L
        return if (el.isJsonPrimitive) runCatching { el.asLong }.getOrDefault(0L) else 0L
    }

    private fun JsonObject.boolOrFalse(key: String): Boolean {
        val el = get(key) ?: return false
        return if (el.isJsonPrimitive) runCatching { el.asBoolean }.getOrDefault(false) else false
    }
}

class AppUpdateManager(private val context: Context) {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(com.example.falcontv.data.scraper.ResilientDns)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Checks the configured feed URL (GitHub Releases API or custom JSON manifest) for a newer APK.
     */
    suspend fun checkForUpdate(
        feedUrl: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = AppUpdateHelper.normalizeFeedUrl(feedUrl)
            val req = Request.Builder()
                .url(normalizedUrl)
                .header("Accept", "application/vnd.github+json, application/json")
                .header("User-Agent", "FalconTV-Android/$currentVersionName")
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    // Repository has no published release yet -> treat as up-to-date rather than hard crash
                    return@withContext Result.success(null)
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("Güncelleme sunucusu yanıt vermedi (HTTP ${resp.code})"))
                }
                val body = resp.body?.string().orEmpty()
                val info = AppUpdateHelper.parseUpdateManifest(body)
                    ?: return@withContext Result.success(null)

                if (AppUpdateHelper.isNewerVersion(currentVersionCode, currentVersionName, info)) {
                    Result.success(info)
                } else {
                    Result.success(null)
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Güncelleme kontrol edilemedi: ${e.localizedMessage ?: "Bağlantı hatası"}"))
        }
    }

    /**
     * Downloads the APK cleanly into `cacheDir/updates/`, reporting real-time byte progress
     * and verifying the APK ZIP magic header before returning the ready File.
     */
    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean up any older cached update APKs to keep storage lean
        updatesDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }
        val safeVersion = info.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val partFile = File(updatesDir, "falcontv-$safeVersion.apk.part")
        val targetFile = File(updatesDir, "falcontv-$safeVersion.apk")

        try {
            val req = Request.Builder()
                .url(info.apkUrl)
                .header("User-Agent", "FalconTV-Android-Updater")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception("APK indirilemedi (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return@withContext Result.failure(Exception("APK içeriği boş döndü"))
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes

                var downloaded = 0L
                var lastReportTime = 0L
                val buffer = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastReportTime >= 150L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastReportTime = now
                                val pct = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                onProgress(downloaded, totalBytes, pct)
                            }
                        }
                        output.flush()
                    }
                }

                // Basic APK sanity check: must start with ZIP signature 'PK\x03\x04' and be > 512 KB
                val header = ByteArray(4)
                val headerRead = partFile.inputStream().use { it.read(header) }
                val isValidZip = headerRead == 4 &&
                    header[0] == 0x50.toByte() &&
                    header[1] == 0x4B.toByte() &&
                    header[2] == 0x03.toByte() &&
                    header[3] == 0x04.toByte()
                if (!isValidZip || partFile.length() < 512 * 1024L) {
                    partFile.delete()
                    return@withContext Result.failure(Exception("İndirilen dosya geçerli bir Android APK paketi değil."))
                }

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                onProgress(targetFile.length(), targetFile.length(), 100)
                Result.success(targetFile)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            runCatching { partFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            Result.failure(Exception("İndirme başarısız: ${e.localizedMessage ?: "Bilinmeyen hata"}"))
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildInstallApkIntent(apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
