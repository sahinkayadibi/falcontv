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
    DOWNLOADS,
    HIDDEN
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

data class DismissedItem(
    val id: String,
    val title: String,
    val category: String,
    val detailUrl: String,
    val dismissedAt: Long = System.currentTimeMillis()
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

enum class VideoAspectRatio(val labelTr: String, val labelEn: String) {
    FIT("Sığdır", "Fit"),
    ZOOM("Doldur", "Zoom"),
    FILL("Geniş", "Fill"),
    AR_16_9("16:9", "16:9"),
    AR_4_3("4:3", "4:3"),
    AR_1_1("1:1", "1:1")
}

enum class SubtitlePosition(val labelTr: String, val paddingFraction: Float) {
    BOTTOM("Alt", 0.08f),
    MIDDLE_BOTTOM("Orta-Alt", 0.14f),
    HIGH("Yüksek", 0.22f),
    VERY_HIGH("Çok Yüksek", 0.30f)
}

enum class SubtitleLanguagePreference {
    TURKISH,
    ORIGINAL
}

enum class SubtitleFontFamily(val labelTr: String, val labelEn: String) {
    DEFAULT("Sistem", "System"),
    SANS_SERIF("Sans-Serif", "Sans-Serif"),
    SERIF("Serif", "Serif"),
    MONOSPACE("Monospace", "Monospace")
}

enum class SubtitleBackgroundStyle(
    val labelTr: String,
    val labelEn: String,
    val argbColor: Int
) {
    NONE("Yok", "None", 0x00000000),
    SEMI_TRANSPARENT("Yarı Saydam", "Semi-Transparent", 0x99000000.toInt()),
    SOLID_BLACK("Siyah Fon", "Solid Black", 0xE6000000.toInt()),
    DARK_NAVY("Koyu Lacivert", "Dark Navy", 0xCC0D1B2A.toInt())
}

enum class SubtitleEdgeStyle(val labelTr: String, val labelEn: String) {
    DROP_SHADOW("Gölge", "Drop Shadow"),
    OUTLINE("Dış Çizgi", "Outline"),
    RAISED("Kabartma", "Raised"),
    NONE("Yok", "None")
}

data class SubtitleColorPreset(
    val nameTr: String,
    val nameEn: String,
    val argbHex: Long
)

object SubtitleStyleDefaults {
    const val DEFAULT_TEXT_SIZE_SCALE = 1.15f
    const val MIN_TEXT_SIZE_SCALE = 0.70f
    const val MAX_TEXT_SIZE_SCALE = 2.00f
    const val DEFAULT_TEXT_COLOR_HEX = 0xFFFFFFFFL

    val COLOR_PRESETS: List<SubtitleColorPreset> = listOf(
        SubtitleColorPreset("Beyaz", "White", 0xFFFFFFFFL),
        SubtitleColorPreset("Sarı", "Yellow", 0xFFFFEB3BL),
        SubtitleColorPreset("Açık Mavi", "Cyan", 0xFF80D8FFL),
        SubtitleColorPreset("Yeşil", "Green", 0xFF69F0AEL),
        SubtitleColorPreset("Turuncu", "Orange", 0xFFFFB74DL),
        SubtitleColorPreset("Pembe", "Pink", 0xFFF48FB1L)
    )

    val SIZE_PRESETS: List<Pair<String, Float>> = listOf(
        "Küçük" to 0.85f,
        "Normal" to 1.15f,
        "Büyük" to 1.45f,
        "Çok Büyük" to 1.75f
    )

    fun colorNameTr(argbHex: Long): String {
        return COLOR_PRESETS.firstOrNull { it.argbHex == argbHex }?.nameTr ?: "Özel"
    }
}

data class PlaybackSettings(
    val sourceSelectionMode: SourceSelectionMode = SourceSelectionMode.AUTOMATIC,
    val lastUsedProviderName: String = "",
    val autoPlayNextEpisode: Boolean = true,
    val skipIntrosAndCredits: Boolean = false,
    val videoQuality: VideoQualityPreference = VideoQualityPreference.AUTO,
    val preferredAudioLanguage: AudioLanguagePreference = AudioLanguagePreference.TURKISH,
    val preferredSubtitleLanguage: SubtitleLanguagePreference = SubtitleLanguagePreference.TURKISH,
    val subtitleTextSizeScale: Float = SubtitleStyleDefaults.DEFAULT_TEXT_SIZE_SCALE,
    val subtitleFontFamily: SubtitleFontFamily = SubtitleFontFamily.SANS_SERIF,
    val subtitleBold: Boolean = false,
    val subtitleTextColorHex: Long = SubtitleStyleDefaults.DEFAULT_TEXT_COLOR_HEX,
    val subtitleBackgroundStyle: SubtitleBackgroundStyle = SubtitleBackgroundStyle.SEMI_TRANSPARENT,
    val subtitleEdgeStyle: SubtitleEdgeStyle = SubtitleEdgeStyle.DROP_SHADOW,
    val subtitlePosition: SubtitlePosition = SubtitlePosition.MIDDLE_BOTTOM,
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.FIT
) {
    fun normalized(): PlaybackSettings {
        val defaults = PlaybackSettings()
        val safeScale = if (subtitleTextSizeScale <= 0.05f || subtitleTextSizeScale.isNaN()) {
            defaults.subtitleTextSizeScale
        } else {
            subtitleTextSizeScale.coerceIn(
                SubtitleStyleDefaults.MIN_TEXT_SIZE_SCALE,
                SubtitleStyleDefaults.MAX_TEXT_SIZE_SCALE
            )
        }
        val safeColor = if (subtitleTextColorHex == 0L) {
            defaults.subtitleTextColorHex
        } else {
            subtitleTextColorHex
        }
        @Suppress("USELESS_ELVIS")
        return copy(
            sourceSelectionMode = sourceSelectionMode ?: defaults.sourceSelectionMode,
            lastUsedProviderName = lastUsedProviderName ?: defaults.lastUsedProviderName,
            videoQuality = videoQuality ?: defaults.videoQuality,
            preferredAudioLanguage = preferredAudioLanguage ?: defaults.preferredAudioLanguage,
            preferredSubtitleLanguage = preferredSubtitleLanguage ?: defaults.preferredSubtitleLanguage,
            subtitleTextSizeScale = safeScale,
            subtitleFontFamily = subtitleFontFamily ?: defaults.subtitleFontFamily,
            subtitleTextColorHex = safeColor,
            subtitleBackgroundStyle = subtitleBackgroundStyle ?: defaults.subtitleBackgroundStyle,
            subtitleEdgeStyle = subtitleEdgeStyle ?: defaults.subtitleEdgeStyle,
            aspectRatio = aspectRatio ?: defaults.aspectRatio
        )
    }

    fun resetSubtitleStyle(): PlaybackSettings {
        val defaults = PlaybackSettings()
        return copy(
            subtitleTextSizeScale = defaults.subtitleTextSizeScale,
            subtitleFontFamily = defaults.subtitleFontFamily,
            subtitleBold = defaults.subtitleBold,
            subtitleTextColorHex = defaults.subtitleTextColorHex,
            subtitleBackgroundStyle = defaults.subtitleBackgroundStyle,
            subtitleEdgeStyle = defaults.subtitleEdgeStyle,
            aspectRatio = defaults.aspectRatio
        )
    }

    fun hasCustomSubtitleSettings(): Boolean {
        val defaults = PlaybackSettings()
        val norm = normalized()
        return norm.preferredSubtitleLanguage != defaults.preferredSubtitleLanguage ||
            norm.subtitleTextSizeScale != defaults.subtitleTextSizeScale ||
            norm.subtitleFontFamily != defaults.subtitleFontFamily ||
            norm.subtitleBold != defaults.subtitleBold ||
            norm.subtitleTextColorHex != defaults.subtitleTextColorHex ||
            norm.subtitleBackgroundStyle != defaults.subtitleBackgroundStyle ||
            norm.subtitleEdgeStyle != defaults.subtitleEdgeStyle
    }

    fun isDifferentFromDefaults(): Boolean {
        val defaults = PlaybackSettings()
        val norm = normalized()
        return norm.copy(lastUsedProviderName = "") != defaults.copy(lastUsedProviderName = "")
    }

    companion object {
        /**
         * Alan alan (field-by-field) tolerant ayrıştırma.
         * Sürüm güncellemesinde eklenen / yeniden adlandırılan / bozuk tek bir alan yüzünden
         * tüm ayarların (özellikle harici altyazı stilinin) varsayılana dönmesini engeller.
         * Ayrıştırılamayan JSON için null döner.
         */
        fun fromJsonLenient(json: String?): PlaybackSettings? {
            if (json.isNullOrBlank()) return null
            val obj = try {
                com.google.gson.JsonParser.parseString(json).takeIf { it.isJsonObject }?.asJsonObject
            } catch (_: Exception) {
                null
            } ?: return null
            val d = PlaybackSettings()

            fun str(name: String): String? = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asString
            } catch (_: Exception) {
                null
            }
            fun bool(name: String, def: Boolean): Boolean = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asBoolean ?: def
            } catch (_: Exception) {
                def
            }
            fun float(name: String, def: Float): Float = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asFloat ?: def
            } catch (_: Exception) {
                def
            }
            fun long(name: String, def: Long): Long = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asLong ?: def
            } catch (_: Exception) {
                def
            }
            fun <E : Enum<E>> enumOf(name: String, values: Array<E>, def: E): E {
                val raw = str(name) ?: return def
                return values.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: def
            }

            return PlaybackSettings(
                sourceSelectionMode = enumOf("sourceSelectionMode", SourceSelectionMode.values(), d.sourceSelectionMode),
                lastUsedProviderName = str("lastUsedProviderName") ?: d.lastUsedProviderName,
                autoPlayNextEpisode = bool("autoPlayNextEpisode", d.autoPlayNextEpisode),
                skipIntrosAndCredits = bool("skipIntrosAndCredits", d.skipIntrosAndCredits),
                videoQuality = enumOf("videoQuality", VideoQualityPreference.values(), d.videoQuality),
                preferredAudioLanguage = enumOf("preferredAudioLanguage", AudioLanguagePreference.values(), d.preferredAudioLanguage),
                preferredSubtitleLanguage = enumOf("preferredSubtitleLanguage", SubtitleLanguagePreference.values(), d.preferredSubtitleLanguage),
                subtitleTextSizeScale = float("subtitleTextSizeScale", d.subtitleTextSizeScale),
                subtitleFontFamily = enumOf("subtitleFontFamily", SubtitleFontFamily.values(), d.subtitleFontFamily),
                subtitleBold = bool("subtitleBold", d.subtitleBold),
                subtitleTextColorHex = long("subtitleTextColorHex", d.subtitleTextColorHex),
                subtitleBackgroundStyle = enumOf("subtitleBackgroundStyle", SubtitleBackgroundStyle.values(), d.subtitleBackgroundStyle),
                subtitleEdgeStyle = enumOf("subtitleEdgeStyle", SubtitleEdgeStyle.values(), d.subtitleEdgeStyle),
                aspectRatio = enumOf("aspectRatio", VideoAspectRatio.values(), d.aspectRatio)
            ).normalized()
        }
    }
}

object HiddenContentHelper {
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}]+""")
    private val YEAR_REGEX = Regex("""\b(19\d{2}|20\d{2})\b""")

    fun canonicalKey(detailUrl: String): String {
        val trimmed = detailUrl.trim()
        if (trimmed.isBlank()) return ""
        return WatchProgressHelper.extractContentKey(trimmed)
            .ifBlank { trimmed.lowercase(Locale.ROOT) }
    }

    fun normalizeTitle(title: String): String {
        if (title.isBlank()) return ""
        return title
            .replace('İ', 'i')
            .replace('I', 'i')
            .replace('ı', 'i')
            .replace('Ğ', 'g')
            .replace('ğ', 'g')
            .replace('Ü', 'u')
            .replace('ü', 'u')
            .replace('Ş', 's')
            .replace('ş', 's')
            .replace('Ö', 'o')
            .replace('ö', 'o')
            .replace('Ç', 'c')
            .replace('ç', 'c')
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_REGEX, " ")
            .trim()
    }

    fun extractYear(rawYear: String): String {
        return YEAR_REGEX.find(rawYear)?.value.orEmpty()
    }

    fun matches(
        detailUrl: String,
        title: String,
        year: String,
        hiddenItem: ContentItem
    ): Boolean {
        val targetUrl = detailUrl.trim()
        val hiddenUrl = hiddenItem.detailUrl.trim()
        if (targetUrl.isNotBlank() && hiddenUrl.isNotBlank()) {
            if (targetUrl.equals(hiddenUrl, ignoreCase = true)) return true
            val targetKey = canonicalKey(targetUrl)
            val hiddenKey = canonicalKey(hiddenUrl)
            if (targetKey.isNotBlank() && targetKey == hiddenKey) return true
        }

        val targetTitle = normalizeTitle(title)
        val hiddenTitle = normalizeTitle(hiddenItem.title)
        if (targetTitle.length >= 3 && targetTitle == hiddenTitle) {
            val targetYear = extractYear(year)
            val hiddenYear = extractYear(hiddenItem.year)
            if (targetYear.isBlank() || hiddenYear.isBlank() || targetYear == hiddenYear) {
                return true
            }
        }
        return false
    }

    fun isHidden(
        detailUrl: String,
        title: String = "",
        year: String = "",
        hiddenItems: List<ContentItem>
    ): Boolean {
        if (hiddenItems.isEmpty()) return false
        return hiddenItems.any { matches(detailUrl, title, year, it) }
    }

    fun isHidden(item: ContentItem, hiddenItems: List<ContentItem>): Boolean {
        return isHidden(item.detailUrl, item.title, item.year, hiddenItems)
    }

    fun isHiddenHero(hero: HeroBannerItem, hiddenItems: List<ContentItem>): Boolean {
        if (hiddenItems.isEmpty()) return false
        return isHidden(hero.detailUrl, hero.title, hero.year, hiddenItems) ||
            (hero.originalTitle.isNotBlank() && isHidden(hero.detailUrl, hero.originalTitle, hero.year, hiddenItems))
    }

    fun isHiddenProgress(progress: WatchProgress, hiddenItems: List<ContentItem>): Boolean {
        if (hiddenItems.isEmpty()) return false
        return isHidden(progress.contentDetailUrl, progress.title, progress.year, hiddenItems) ||
            (progress.contentKey.isNotBlank() && hiddenItems.any { canonicalKey(it.detailUrl) == progress.contentKey })
    }

    fun filterVisibleItems(
        items: List<ContentItem>,
        hiddenItems: List<ContentItem>
    ): List<ContentItem> {
        if (hiddenItems.isEmpty() || items.isEmpty()) return items
        return items.filterNot { isHidden(it, hiddenItems) }
    }

    fun filterVisibleHeroes(
        heroes: List<HeroBannerItem>,
        hiddenItems: List<ContentItem>
    ): List<HeroBannerItem> {
        if (hiddenItems.isEmpty() || heroes.isEmpty()) return heroes
        return heroes.filterNot { isHiddenHero(it, hiddenItems) }
    }

    fun filterVisibleContinueWatching(
        items: List<WatchProgress>,
        hiddenItems: List<ContentItem>
    ): List<WatchProgress> {
        if (hiddenItems.isEmpty() || items.isEmpty()) return items
        return items.filterNot { isHiddenProgress(it, hiddenItems) }
    }
}

data class M3uPlaylistExclusions(
    val excludedCategories: Set<String> = emptySet(),
    val excludedChannelIds: Set<String> = emptySet()
) {
    val totalExcludedCount: Int
        get() = excludedCategories.size + excludedChannelIds.size
}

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
