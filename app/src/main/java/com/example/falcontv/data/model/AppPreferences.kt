package com.example.falcontv.data.model

import java.security.SecureRandom
import java.util.Locale

enum class AccountAuthMethod {
    NONE,
    EMAIL,
    PAIRING_CODE
}

enum class AccountSheetTab {
    EMAIL,
    PAIRING_CODE,
    PAIRED_DEVICES
}

data class PairedDevice(
    val id: String,
    val name: String,
    val deviceType: String = "Android",
    val pairingCode: String = "",
    val pairedAt: Long = System.currentTimeMillis(),
    val isCurrentDevice: Boolean = false,
    val lastHost: String = "",
    val lastPort: Int = 0,
    val lastSyncedAt: Long = 0L
)

data class UserAccount(
    val isSignedIn: Boolean = false,
    val authMethod: AccountAuthMethod = AccountAuthMethod.NONE,
    val email: String = "",
    val displayName: String = "",
    val pairingCode: String = "",
    val signedInAt: Long = 0L,
    val syncChannelId: String = "",
    val syncSecretKeyBase64: String = "",
    val cloudSyncUrl: String = "",
    val lastSyncedAt: Long = 0L,
    val lastSyncSummary: String = ""
)

enum class MyListSection {
    SAVED,
    FAVORITES,
    DOWNLOADS
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADED
}

data class DownloadedItem(
    val id: String,
    val title: String,
    val episodeTitle: String = "",
    val episodeCode: String = "",
    val posterUrl: String = "",
    val detailUrl: String,
    val episodeUrl: String = "",
    val category: String = "",
    val providerName: String = "",
    val year: String = "",
    val qualityLabel: String = "1080p",
    val status: DownloadStatus = DownloadStatus.DOWNLOADED,
    val downloadedAt: Long = System.currentTimeMillis()
)

enum class SourceSelectionMode {
    AUTOMATIC,
    LAST_CONNECTION
}

enum class VideoQualityPreference {
    AUTO,
    HIGHEST,
    LOW
}

enum class AudioLanguagePreference {
    TURKISH,
    ORIGINAL
}

enum class SubtitleLanguagePreference {
    TURKISH,
    ORIGINAL
}

data class PlaybackSettings(
    val sourceSelectionMode: SourceSelectionMode = SourceSelectionMode.AUTOMATIC,
    val lastUsedProviderName: String = "",
    val autoPlayNextEpisode: Boolean = true,
    val skipIntrosAndCredits: Boolean = false,
    val videoQuality: VideoQualityPreference = VideoQualityPreference.AUTO,
    val preferredAudioLanguage: AudioLanguagePreference = AudioLanguagePreference.TURKISH,
    val preferredSubtitleLanguage: SubtitleLanguagePreference = SubtitleLanguagePreference.TURKISH
)

enum class AppThemeMode {
    DARK,
    AMOLED,
    LIGHT,
    SYSTEM
}

enum class AppLanguage {
    TURKISH,
    ENGLISH,
    SYSTEM
}

enum class AppOrientationMode {
    PORTRAIT,
    LANDSCAPE,
    AUTO
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.TURKISH,
    val showSplashAnimation: Boolean = true,
    val orientationMode: AppOrientationMode = AppOrientationMode.AUTO,
    val autoCheckUpdates: Boolean = true,
    val updateFeedUrl: String = com.example.falcontv.data.update.AppUpdateHelper.DEFAULT_UPDATE_FEED_URL,
    val dismissedUpdateVersion: String = "",
    val lastNotifiedUpdateVersion: String = ""
)

object AccountHelper {
    private val EMAIL_REGEX = Regex("""^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun normalizePairingCode(raw: String): String {
        val asciiNormalized = raw
            .replace('İ', 'I')
            .replace('ı', 'I')
            .uppercase(Locale.ROOT)
        val cleaned = asciiNormalized.filter { it in 'A'..'Z' || it in '0'..'9' }
        return if (cleaned.length > 6) cleaned.take(6) else cleaned
    }

    fun isValidPairingCode(raw: String): Boolean {
        val norm = normalizePairingCode(raw)
        return norm.length == 6
    }

    fun formatPairingCode(raw: String): String {
        val norm = normalizePairingCode(raw)
        return if (norm.length == 6) "${norm.substring(0, 3)}-${norm.substring(3)}" else norm
    }

    fun generatePairingCode(): String {
        val raw = buildString(6) {
            repeat(6) {
                append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
            }
        }
        return formatPairingCode(raw)
    }

    fun deriveDisplayNameFromEmail(email: String): String {
        val local = email.trim().substringBefore('@')
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
        if (local.isBlank()) return "Falcon Kullanıcısı"
        return local.split(Regex("""\s+"""))
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.titlecase(Locale.getDefault()) }
            }
    }
}
