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
    DOWNLOADING,
    DOWNLOADED,
    FAILED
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
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progressPercent: Int = 0,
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
    val aspectRatio: VideoAspectRatio = VideoAspectRatio.FIT,
    val dialogueBoostEnabled: Boolean = false,
    val subtitlesAlwaysOn: Boolean = false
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
            subtitlePosition = subtitlePosition ?: defaults.subtitlePosition,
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
                subtitlePosition = enumOf("subtitlePosition", SubtitlePosition.values(), d.subtitlePosition),
                aspectRatio = enumOf("aspectRatio", VideoAspectRatio.values(), d.aspectRatio),
                dialogueBoostEnabled = bool("dialogueBoostEnabled", d.dialogueBoostEnabled),
                subtitlesAlwaysOn = bool("subtitlesAlwaysOn", bool("subtitles_always_on", d.subtitlesAlwaysOn))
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
    SYSTEM,
    OCEAN,
    CINEMA,
    AURORA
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

enum class LiveTvViewMode {
    GUIDE_3COL,
    SHOWCASE_GRID
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val language: AppLanguage = AppLanguage.TURKISH,
    val showSplashAnimation: Boolean = true,
    val playIntroSound: Boolean? = null,
    val orientationMode: AppOrientationMode = AppOrientationMode.AUTO,
    val autoCheckUpdates: Boolean = true,
    val updateFeedUrl: String = com.example.falcontv.data.update.AppUpdateHelper.DEFAULT_UPDATE_FEED_URL,
    val dismissedUpdateVersion: String = "",
    val lastNotifiedUpdateVersion: String = "",
    val hiddenHomeCategoryIds: Set<String> = emptySet(),
    val liveTvViewMode: LiveTvViewMode = LiveTvViewMode.GUIDE_3COL
) {
    val safeHiddenHomeCategoryIds: Set<String>
        get() = sanitizeStringSet(hiddenHomeCategoryIds)

    fun normalized(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            themeMode = safeValueOrDefault(themeMode, defaults.themeMode),
            language = safeValueOrDefault(language, defaults.language),
            showSplashAnimation = showSplashAnimation,
            playIntroSound = playIntroSound,
            orientationMode = safeValueOrDefault(orientationMode, defaults.orientationMode),
            autoCheckUpdates = autoCheckUpdates,
            updateFeedUrl = safeValueOrDefault(updateFeedUrl, defaults.updateFeedUrl),
            dismissedUpdateVersion = safeValueOrDefault(dismissedUpdateVersion, defaults.dismissedUpdateVersion),
            lastNotifiedUpdateVersion = safeValueOrDefault(lastNotifiedUpdateVersion, defaults.lastNotifiedUpdateVersion),
            hiddenHomeCategoryIds = safeHiddenHomeCategoryIds,
            liveTvViewMode = safeValueOrDefault(liveTvViewMode, defaults.liveTvViewMode)
        )
    }

    fun isDifferentFromDefaults(): Boolean {
        val defaults = AppSettings()
        val norm = normalized()
        return norm.copy(dismissedUpdateVersion = "", lastNotifiedUpdateVersion = "") !=
            defaults.copy(dismissedUpdateVersion = "", lastNotifiedUpdateVersion = "")
    }

    companion object {
        /**
         * Alan alan (field-by-field) tolerant JSON ayrıştırma.
         * Yeni eklenen tema/ayar alanları veya kısmi/eski JSON kayıtları nedeniyle
         * kullanıcı temasının (ör. CINEMA, OCEAN, AURORA) DARK varsayılanına düşmesini engeller.
         */
        fun fromJsonLenient(json: String?): AppSettings? {
            if (json.isNullOrBlank()) return null
            val obj = try {
                com.google.gson.JsonParser.parseString(json).takeIf { it.isJsonObject }?.asJsonObject
            } catch (_: Exception) {
                null
            } ?: return null
            val d = AppSettings()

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

            fun nullableBool(name: String, def: Boolean?): Boolean? = try {
                val el = obj.get(name)
                if (el == null || el.isJsonNull) def else el.takeIf { it.isJsonPrimitive }?.asBoolean ?: def
            } catch (_: Exception) {
                def
            }

            fun <E : Enum<E>> enumOf(name: String, values: Array<E>, def: E): E {
                val raw = str(name)?.trim() ?: return def
                return values.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: def
            }

            fun stringSet(name: String): Set<String> = try {
                val arr = obj.get(name)?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptySet()
                buildSet {
                    for (el in arr) {
                        if (el != null && el.isJsonPrimitive) {
                            val s = el.asString.trim()
                            if (s.isNotBlank()) add(s)
                        }
                    }
                }
            } catch (_: Exception) {
                emptySet()
            }

            return AppSettings(
                themeMode = enumOf("themeMode", AppThemeMode.values(), d.themeMode),
                language = enumOf("language", AppLanguage.values(), d.language),
                showSplashAnimation = bool("showSplashAnimation", d.showSplashAnimation),
                playIntroSound = nullableBool("playIntroSound", d.playIntroSound),
                orientationMode = enumOf("orientationMode", AppOrientationMode.values(), d.orientationMode),
                autoCheckUpdates = bool("autoCheckUpdates", d.autoCheckUpdates),
                updateFeedUrl = str("updateFeedUrl") ?: d.updateFeedUrl,
                dismissedUpdateVersion = str("dismissedUpdateVersion") ?: d.dismissedUpdateVersion,
                lastNotifiedUpdateVersion = str("lastNotifiedUpdateVersion") ?: d.lastNotifiedUpdateVersion,
                hiddenHomeCategoryIds = stringSet("hiddenHomeCategoryIds"),
                liveTvViewMode = enumOf("liveTvViewMode", LiveTvViewMode.values(), d.liveTvViewMode)
            ).normalized()
        }

        private fun <T> safeValueOrDefault(value: T?, default: T): T = value ?: default

        private fun sanitizeStringSet(raw: Set<String?>?): Set<String> =
            raw?.filterNotNull()?.filter { it.isNotBlank() }?.toSet().orEmpty()
    }
}

/**
 * Cihaz bazlı yerel Sesli Asistan tercihleri.
 * SyncSnapshot / SyncMerger içine DAHİL EDİLMEZ (Telefon ve TV tercihleri bağımsızdır).
 */
data class VoiceAssistantSettings(
    val voiceAssistantEnabled: Boolean = true,
    val voiceGeminiFallbackEnabled: Boolean = false,
    val voiceLanBridgeEnabled: Boolean = false,
    val voiceDefaultTarget: com.example.falcontv.data.voice.VoiceTarget = com.example.falcontv.data.voice.VoiceTarget.LOCAL
) {
    fun normalized(): VoiceAssistantSettings {
        val defaults = VoiceAssistantSettings()
        @Suppress("USELESS_ELVIS")
        return copy(
            voiceDefaultTarget = voiceDefaultTarget ?: defaults.voiceDefaultTarget
        )
    }

    companion object {
        fun fromJsonLenient(json: String?): VoiceAssistantSettings? {
            if (json.isNullOrBlank()) return null
            val obj = try {
                com.google.gson.JsonParser.parseString(json).takeIf { it.isJsonObject }?.asJsonObject
            } catch (_: Exception) {
                null
            } ?: return null
            val d = VoiceAssistantSettings()

            fun bool(name: String, def: Boolean): Boolean = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asBoolean ?: def
            } catch (_: Exception) {
                def
            }

            fun str(name: String): String? = try {
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asString
            } catch (_: Exception) {
                null
            }

            val targetRaw = str("voiceDefaultTarget")?.trim()
            val resolvedTarget = com.example.falcontv.data.voice.VoiceTarget.values()
                .firstOrNull { it.name.equals(targetRaw, ignoreCase = true) }
                ?: d.voiceDefaultTarget

            return VoiceAssistantSettings(
                voiceAssistantEnabled = bool("voiceAssistantEnabled", d.voiceAssistantEnabled),
                voiceGeminiFallbackEnabled = bool("voiceGeminiFallbackEnabled", d.voiceGeminiFallbackEnabled),
                voiceLanBridgeEnabled = bool("voiceLanBridgeEnabled", d.voiceLanBridgeEnabled),
                voiceDefaultTarget = resolvedTarget
            ).normalized()
        }
    }
}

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

/**
 * Lightweight descriptor of a TV series tracked for new episode notifications
 * (derived from the user's Favorites and Continue Watching lists).
 */
data class TrackedSeriesRef(
    val seriesId: String,
    val title: String,
    val detailUrl: String,
    val posterUrl: String = "",
    val category: String = "Dizi",
    val providerName: String = "",
    val year: String = ""
)

/**
 * Comparable season/episode tuple used to detect strictly newer episodes without
 * string-sorting pitfalls (e.g. S2 B10 > S2 B9).
 */
data class EpisodeNumberKey(
    val season: Int,
    val episode: Int
) : Comparable<EpisodeNumberKey> {
    val storageKey: String
        get() = "S${season}E${episode}"

    val displayLabel: String
        get() = "S${season} B${episode}"

    override fun compareTo(other: EpisodeNumberKey): Int {
        val seasonCmp = season.compareTo(other.season)
        return if (seasonCmp != 0) seasonCmp else episode.compareTo(other.episode)
    }
}

/**
 * Represents a newly aired/added episode that has not yet been acknowledged by the user
 * in the in-app top notification strip.
 */
data class UnseenNewEpisode(
    val seriesId: String,
    val seriesTitle: String,
    val detailUrl: String,
    val posterUrl: String = "",
    val category: String = "Dizi",
    val providerName: String = "",
    val year: String = "",
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeKey: String,
    val episodeLabel: String,
    val episodeTitle: String = "",
    val detectedAt: Long = System.currentTimeMillis()
) {
    fun toContentItem(): ContentItem = ContentItem(
        id = seriesId,
        title = seriesTitle,
        posterUrl = posterUrl,
        detailUrl = detailUrl,
        category = category.ifBlank { "Dizi" },
        providerName = providerName,
        year = year
    )
}

data class SeriesEpisodeEvaluation(
    val seriesId: String,
    val updatedLastKnownKey: String,
    val isInitialBaseline: Boolean,
    val unseenNewEpisode: UnseenNewEpisode?
)

object EpisodeTrackingHelper {
    private val SEASON_EPISODE_PATTERNS = listOf(
        Regex("""(?i)\bS(?:eason|ezon)?\s*(\d{1,3})\s*[.\-_:/ ]*\s*(?:E|B|Ep|Episode|B[öo]l[üu]m)\s*(\d{1,4})\b"""),
        Regex("""(?i)\b(\d{1,3})\s*x\s*(\d{1,4})\b"""),
        Regex("""(?i)(\d{1,3})\s*\.?\s*sezon\D{0,12}(\d{1,4})\s*\.?\s*b[öo]l[üu]m"""),
        Regex("""(?i)season=(\d{1,3})[^0-9]*episode=(\d{1,4})"""),
        Regex("""(?i)sezon[-_/ ]*(\d{1,3})[-_/ ]*bolum[-_/ ]*(\d{1,4})""")
    )

    private val EPISODE_ONLY_PATTERNS = listOf(
        Regex("""(?i)(\d{1,4})\s*\.?\s*b[öo]l[üu]m"""),
        Regex("""(?i)\bb[öo]l[üu]m\s*(\d{1,4})\b"""),
        Regex("""(?i)\b(?:ep|episode)\.?\s*(\d{1,4})\b""")
    )

    private val ISO_DATE_REGEX = Regex("""^(\d{4}-\d{2}-\d{2})""")

    fun canonicalSeriesId(detailUrl: String): String {
        val trimmed = detailUrl.trim()
        if (trimmed.isBlank()) return ""
        return WatchProgressHelper.extractContentKey(trimmed)
            .ifBlank { trimmed.lowercase(Locale.ROOT) }
    }

    fun isSeriesCandidate(item: ContentItem): Boolean {
        val url = item.detailUrl.trim()
        if (url.isBlank()) return false
        val lowerUrl = url.lowercase(Locale.ROOT)
        if (lowerUrl.startsWith("tmdb://tv/")) return true
        if (lowerUrl.startsWith("tmdb://movie/")) return false
        if (DiscoveryCatalogs.isDirectLiveOrStreamContentItem(item)) return false
        if (lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".mp4") || lowerUrl.contains(".m3u8?")) {
            return false
        }

        val lowerCat = item.category.lowercase(Locale.ROOT)
        if (lowerCat.contains("canlı") || lowerCat.contains("canli") ||
            lowerCat.contains("live tv") || lowerCat.contains("iptv") || lowerCat.contains("m3u")
        ) {
            return false
        }

        val explicitSeriesSignal =
            lowerCat.contains("dizi") ||
                lowerCat.contains("series") ||
                lowerCat.contains("anime") ||
                lowerCat.contains("sezon") ||
                lowerCat.contains("tv show") ||
                lowerUrl.contains("/dizi") ||
                lowerUrl.contains("/series") ||
                lowerUrl.contains("/anime") ||
                lowerUrl.contains("/season") ||
                lowerUrl.contains("/bolum") ||
                lowerUrl.startsWith("inatbox://series") ||
                lowerUrl.startsWith("inatbox://tv")
        if (explicitSeriesSignal) return true

        val explicitMovieSignal =
            lowerCat.contains("film") ||
                lowerCat.contains("movie") ||
                lowerCat.contains("sinema") ||
                lowerUrl.contains("/film") ||
                lowerUrl.contains("/movie") ||
                lowerUrl.startsWith("inatbox://movie")
        return !explicitMovieSignal
    }

    fun isSeriesProgress(progress: WatchProgress): Boolean {
        val detailUrl = progress.contentDetailUrl.trim().ifBlank { progress.episodeUrl.trim() }
        if (detailUrl.isBlank()) return false
        val lowerUrl = detailUrl.lowercase(Locale.ROOT)
        if (lowerUrl.startsWith("tmdb://movie/")) return false
        if (lowerUrl.endsWith(".m3u8") || lowerUrl.endsWith(".mp4") || lowerUrl.contains(".m3u8?")) {
            return false
        }
        return progress.isSeries ||
            lowerUrl.startsWith("tmdb://tv/") ||
            parseEpisodeKey(progress.episodeCode) != null ||
            parseEpisodeKey(progress.episodeUrl) != null
    }

    fun buildTrackedSeriesList(
        favorites: List<ContentItem>,
        continueWatching: List<WatchProgress>,
        hiddenItems: List<ContentItem> = emptyList()
    ): List<TrackedSeriesRef> {
        val byId = LinkedHashMap<String, TrackedSeriesRef>()

        favorites.forEach { item ->
            if (!isSeriesCandidate(item)) return@forEach
            if (HiddenContentHelper.isHidden(item, hiddenItems)) return@forEach
            val id = canonicalSeriesId(item.detailUrl)
            if (id.isBlank()) return@forEach
            if (!byId.containsKey(id)) {
                byId[id] = TrackedSeriesRef(
                    seriesId = id,
                    title = item.title.trim().ifBlank { "Dizi" },
                    detailUrl = item.detailUrl.trim(),
                    posterUrl = item.posterUrl,
                    category = item.category.ifBlank { "Dizi" },
                    providerName = item.providerName,
                    year = item.year
                )
            }
        }

        continueWatching.forEach { progress ->
            if (!isSeriesProgress(progress)) return@forEach
            if (HiddenContentHelper.isHiddenProgress(progress, hiddenItems)) return@forEach
            val detailUrl = progress.contentDetailUrl.trim().ifBlank { progress.episodeUrl.trim() }
            val id = canonicalSeriesId(detailUrl)
            if (id.isBlank()) return@forEach
            val existing = byId[id]
            if (existing == null) {
                byId[id] = TrackedSeriesRef(
                    seriesId = id,
                    title = progress.title.trim().ifBlank { "Dizi" },
                    detailUrl = detailUrl,
                    posterUrl = progress.posterUrl.ifBlank { progress.backdropUrl },
                    category = progress.category.ifBlank { "Dizi" },
                    providerName = if (detailUrl.startsWith("tmdb://", ignoreCase = true)) "TMDb" else "",
                    year = progress.year
                )
            } else if (existing.posterUrl.isBlank() && progress.posterUrl.isNotBlank()) {
                byId[id] = existing.copy(posterUrl = progress.posterUrl)
            }
        }

        return byId.values.toList()
    }

    fun parseEpisodeKey(raw: String?): EpisodeNumberKey? {
        if (raw.isNullOrBlank()) return null
        val text = raw.trim()
        for (pattern in SEASON_EPISODE_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val season = match.groupValues.getOrNull(1)?.toIntOrNull() ?: continue
            val episode = match.groupValues.getOrNull(2)?.toIntOrNull() ?: continue
            if (season > 0 && episode > 0) {
                return EpisodeNumberKey(season = season, episode = episode)
            }
        }
        for (pattern in EPISODE_ONLY_PATTERNS) {
            val match = pattern.find(text) ?: continue
            val episode = match.groupValues.getOrNull(1)?.toIntOrNull() ?: continue
            if (episode > 0) {
                return EpisodeNumberKey(season = 1, episode = episode)
            }
        }
        return null
    }

    fun extractLatestEpisode(episodes: List<Episode>): Pair<EpisodeNumberKey, Episode>? {
        if (episodes.isEmpty()) return null
        var bestKey: EpisodeNumberKey? = null
        var bestEpisode: Episode? = null
        episodes.forEach { ep ->
            val key = parseEpisodeKey(ep.episodeCode)
                ?: parseEpisodeKey(ep.url)
                ?: parseEpisodeKey(ep.title)
                ?: return@forEach
            if (bestKey == null || key > bestKey!!) {
                bestKey = key
                bestEpisode = ep
            }
        }
        val finalKey = bestKey ?: return null
        val finalEpisode = bestEpisode ?: return null
        return finalKey to finalEpisode
    }

    fun isAiredOnOrBefore(airDate: String?, todayIsoDate: String): Boolean {
        val raw = airDate?.trim().orEmpty()
        val match = ISO_DATE_REGEX.find(raw)?.groupValues?.getOrNull(1) ?: return false
        if (todayIsoDate.length < 10) return true
        return match <= todayIsoDate.take(10)
    }

    fun isNewerEpisode(candidateKey: String, lastKnownKey: String?): Boolean {
        if (candidateKey.isBlank() || lastKnownKey.isNullOrBlank()) return false
        val candidate = parseEpisodeKey(candidateKey)
        val previous = parseEpisodeKey(lastKnownKey)
        if (candidate != null && previous != null) {
            return candidate > previous
        }
        return !candidateKey.equals(lastKnownKey, ignoreCase = true)
    }

    /**
     * Evaluates a tracked series against its latest fetched episode:
     * - If the series has no saved baseline yet, records [latestKey] as the initial baseline
     *   WITHOUT producing an unseen notification (prevents false alerts for older episodes).
     * - If [latestKey] is strictly newer than the saved baseline, advances the baseline and
     *   produces an [UnseenNewEpisode].
     */
    fun evaluateSeriesEpisodeUpdate(
        tracked: TrackedSeriesRef,
        latestKey: EpisodeNumberKey,
        latestEpisodeTitle: String = "",
        lastKnownMap: Map<String, String>,
        nowMillis: Long = System.currentTimeMillis()
    ): SeriesEpisodeEvaluation {
        val previousKey = lastKnownMap[tracked.seriesId]
        if (previousKey.isNullOrBlank()) {
            return SeriesEpisodeEvaluation(
                seriesId = tracked.seriesId,
                updatedLastKnownKey = latestKey.storageKey,
                isInitialBaseline = true,
                unseenNewEpisode = null
            )
        }

        if (!isNewerEpisode(latestKey.storageKey, previousKey)) {
            return SeriesEpisodeEvaluation(
                seriesId = tracked.seriesId,
                updatedLastKnownKey = previousKey,
                isInitialBaseline = false,
                unseenNewEpisode = null
            )
        }

        val unseen = UnseenNewEpisode(
            seriesId = tracked.seriesId,
            seriesTitle = tracked.title,
            detailUrl = tracked.detailUrl,
            posterUrl = tracked.posterUrl,
            category = tracked.category.ifBlank { "Dizi" },
            providerName = tracked.providerName,
            year = tracked.year,
            seasonNumber = latestKey.season,
            episodeNumber = latestKey.episode,
            episodeKey = latestKey.storageKey,
            episodeLabel = latestKey.displayLabel,
            episodeTitle = latestEpisodeTitle.trim(),
            detectedAt = nowMillis
        )
        return SeriesEpisodeEvaluation(
            seriesId = tracked.seriesId,
            updatedLastKnownKey = latestKey.storageKey,
            isInitialBaseline = false,
            unseenNewEpisode = unseen
        )
    }

    fun mergeUnseenEpisodes(
        existing: List<UnseenNewEpisode>,
        newlyDetected: List<UnseenNewEpisode>,
        maxItems: Int = 20
    ): List<UnseenNewEpisode> {
        if (existing.isEmpty() && newlyDetected.isEmpty()) return emptyList()
        val bySeries = LinkedHashMap<String, UnseenNewEpisode>()
        (existing + newlyDetected).forEach { entry ->
            val current = bySeries[entry.seriesId]
            if (current == null) {
                bySeries[entry.seriesId] = entry
            } else {
                val currentKey = parseEpisodeKey(current.episodeKey)
                val incomingKey = parseEpisodeKey(entry.episodeKey)
                val incomingWins = when {
                    incomingKey != null && currentKey != null ->
                        incomingKey > currentKey ||
                            (incomingKey == currentKey && entry.detectedAt >= current.detectedAt)
                    else -> entry.detectedAt >= current.detectedAt
                }
                if (incomingWins) {
                    bySeries[entry.seriesId] = entry
                }
            }
        }
        return bySeries.values
            .sortedByDescending { it.detectedAt }
            .take(maxItems)
    }

    fun formatBannerPrimaryText(lead: UnseenNewEpisode): String {
        return "Yeni Bölüm: ${lead.seriesTitle} • ${lead.episodeLabel}"
    }

    fun formatBannerMoreBadge(totalCount: Int): String? {
        val extra = totalCount - 1
        return if (extra > 0) "+$extra dizi daha" else null
    }

    fun formatPhoneNotificationBody(episode: UnseenNewEpisode): String {
        return "${episode.seriesTitle} - ${episode.episodeLabel} yayında!"
    }
}
