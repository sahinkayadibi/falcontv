package com.example.falcontv.data.model

import android.content.Context
import android.net.Uri
import com.example.falcontv.data.tmdb.TmdbMovie
import com.example.falcontv.data.tmdb.TmdbSearchResult
import com.example.falcontv.data.tmdb.TmdbTvShow
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID

enum class AccountTier(
    val label: String,
    val badgeColorHex: Long,
    val badgeContentColorHex: Long
) {
    PREMIUM("Premium", 0xFFF59E0B, 0xFF1F1300),
    LITE("Lite", 0xFF0EA5E9, 0xFFFFFFFF),
    FREE("Free", 0xFF64748B, 0xFFFFFFFF)
}

data class PresetAvatarOption(
    val id: String,
    val label: String,
    val iconKey: String,
    val startColorHex: Long,
    val endColorHex: Long,
    val isKidsFriendly: Boolean = false
)

object ProfileAvatarCatalog {
    val PRESETS: List<PresetAvatarOption> = listOf(
        PresetAvatarOption("falcon", "Şahin", "bolt", 0xFF7C3AED, 0xFF2563EB),
        PresetAvatarOption("cinema", "Sinema", "movie", 0xFFDC2626, 0xFFF97316),
        PresetAvatarOption("ocean", "Okyanus", "water", 0xFF0284C7, 0xFF06B6D4),
        PresetAvatarOption("emerald", "Zümrüt", "star", 0xFF059669, 0xFF10B981),
        PresetAvatarOption("aurora", "Aurora", "sparkles", 0xFFA855F7, 0xFFEC4899),
        PresetAvatarOption("gold", "VIP", "crown", 0xFFD97706, 0xFFF59E0B),
        PresetAvatarOption("gamer", "Oyuncu", "gamepad", 0xFF4F46E5, 0xFF0EA5E9),
        PresetAvatarOption("music", "Müzik", "music", 0xFFDB2777, 0xFF8B5CF6),
        PresetAvatarOption("kids_star", "Çocuk Yıldız", "child", 0xFF06B6D4, 0xFF22C55E, isKidsFriendly = true),
        PresetAvatarOption("kids_smile", "Neşeli", "face", 0xFFF97316, 0xFFFACC15, isKidsFriendly = true),
        PresetAvatarOption("kids_rocket", "Kaşif", "rocket", 0xFF3B82F6, 0xFF38BDF8, isKidsFriendly = true),
        PresetAvatarOption("kids_pet", "Sevimli", "pets", 0xFFEC4899, 0xFFF472B6, isKidsFriendly = true)
    )

    fun findPreset(id: String?): PresetAvatarOption {
        return PRESETS.firstOrNull { it.id == id } ?: PRESETS.first()
    }
}

data class UserProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Falcon İzleyici",
    val isKids: Boolean = false,
    val tier: AccountTier = AccountTier.FREE,
    val avatarPresetId: String = "falcon",
    val customAvatarPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun normalized(): UserProfile {
        val safeId = safeString(id).trim().ifBlank { UUID.randomUUID().toString() }
        val isKidsProfile = isKids || isKidsProfileId(safeId)
        val rawName = safeString(name).trim()
        val isFallbackName = rawName.isBlank() ||
            (isKidsProfile && rawName.equals(UserProfileManager.DEFAULT_MAIN_PROFILE_NAME, ignoreCase = true))
        val safeName = if (isFallbackName) {
            if (isKidsProfile) DEFAULT_KIDS_PROFILE_NAME else UserProfileManager.DEFAULT_MAIN_PROFILE_NAME
        } else {
            rawName
        }
        val safeTier = safeOrDefault(tier, AccountTier.FREE)
        val rawPreset = safeString(avatarPresetId).trim()
        val isFallbackPreset = rawPreset.isBlank() ||
            (isKidsProfile && isFallbackName && rawPreset.equals(DEFAULT_MAIN_AVATAR_PRESET_ID, ignoreCase = true))
        val safePreset = if (isFallbackPreset) {
            if (isKidsProfile) DEFAULT_KIDS_AVATAR_PRESET_ID else DEFAULT_MAIN_AVATAR_PRESET_ID
        } else {
            rawPreset
        }
        return UserProfile(
            id = safeId,
            name = safeName,
            isKids = isKids,
            tier = safeTier,
            avatarPresetId = safePreset,
            customAvatarPath = customAvatarPath?.takeIf { path -> path.isNotBlank() && File(path).exists() },
            createdAt = createdAt
        )
    }

    private companion object {
        const val DEFAULT_KIDS_PROFILE_NAME = "Çocuk"
        const val DEFAULT_MAIN_AVATAR_PRESET_ID = "falcon"
        const val DEFAULT_KIDS_AVATAR_PRESET_ID = "kids_star"

        fun safeString(value: String?): String = value.orEmpty()
        fun <T> safeOrDefault(value: T?, default: T): T = value ?: default
        fun isKidsProfileId(id: String): Boolean {
            val normalizedId = id.trim().lowercase(Locale.ROOT)
            return normalizedId == UserProfileManager.DEFAULT_KIDS_PROFILE_ID ||
                normalizedId == "kids" ||
                normalizedId.startsWith("kids_") ||
                normalizedId.startsWith("kids-") ||
                normalizedId.endsWith("_kids") ||
                normalizedId.endsWith("-kids")
        }
    }
}

data class UserProfilesState(
    val profiles: List<UserProfile> = emptyList(),
    val activeProfileId: String = ""
) {
    val activeProfile: UserProfile
        get() = profiles.firstOrNull { it.id == activeProfileId }
            ?: profiles.firstOrNull()
            ?: UserProfile(id = UserProfileManager.DEFAULT_MAIN_PROFILE_ID)

    val isKidsMode: Boolean
        get() = activeProfile.isKids
}

/**
 * Çocuk Profili aktifken 13+ / yetişkin içerikleri hem TMDB sorgu seviyesinde
 * hem de istemci (liste, arama, platform, detay) seviyesinde filtreleyen merkezi motor.
 */
object KidsContentFilter {
    // Korku (27), Gerilim (53), Suç (80), Savaş (10752), Savaş & Politika (10768)
    val BLOCKED_MOVIE_GENRE_IDS: List<Int> = listOf(27, 53, 80, 10752)
    val BLOCKED_TV_GENRE_IDS: List<Int> = listOf(27, 53, 80, 10768)
    val BLOCKED_GENRE_ID_SET: Set<Int> = setOf(27, 53, 80, 10752, 10768)

    // Aile (10751), Animasyon (16), Çocuk TV (10762)
    val PREFERRED_MOVIE_GENRE_IDS: List<Int> = listOf(10751, 16)
    val PREFERRED_TV_GENRE_IDS: List<Int> = listOf(10751, 16, 10762)
    val PREFERRED_GENRE_ID_SET: Set<Int> = setOf(10751, 16, 10762)

    const val TMDB_KIDS_CERTIFICATION_COUNTRY: String = "US"
    const val TMDB_KIDS_MAX_CERTIFICATION: String = "PG"

    private val blockedGenreKeywords = listOf(
        "korku", "horror", "gerilim", "thriller", "suç", "suc", "crime",
        "savaş", "savas", "war", "erotik", "erotic", "yetişkin", "yetiskin",
        "adult", "slasher", "gore", "polisiye"
    )

    private val blockedTitleKeywords = listOf(
        "+18", "18+", "+16", "16+", "xxx", "erotik", "erotic"
    )

    private val preferredCategoryKeywords = listOf(
        "aile", "family", "animasyon", "animation", "çocuk", "cocuk", "kids", "çizgi", "cizgi"
    )

    private val blockedAgeTokens = setOf(
        "13+", "14+", "15+", "16+", "17+", "18+", "21+",
        "PG-13", "PG13", "TV-14", "TV14", "R", "NC-17", "NC17",
        "TV-MA", "TVMA", "13", "14", "15", "16", "17", "18", "X", "XXX"
    )

    fun isBlockedGenreId(genreId: Int): Boolean = genreId in BLOCKED_GENRE_ID_SET

    fun isBlockedAgeRating(ageRating: String?): Boolean {
        if (ageRating.isNullOrBlank()) return false
        val clean = ageRating.trim().uppercase(Locale.US)
        if (clean in blockedAgeTokens) return true
        val parsed = SmartSign.parseAgeRating(clean)
        if (parsed == SmartSign.AGE_13 || parsed == SmartSign.AGE_16 || parsed == SmartSign.AGE_18) {
            return true
        }
        val numMatch = Regex("""(\d{1,2})\+?""").find(clean)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (numMatch != null && numMatch >= 13) return true
        return false
    }

    fun isBlockedGenreName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val lower = name.trim().lowercase(Locale.forLanguageTag("tr"))
        return blockedGenreKeywords.any { lower.contains(it) }
    }

    fun isAllowedTmdbMovie(movie: TmdbMovie): Boolean {
        if (movie.adult) return false
        val ids = movie.genreIds.orEmpty()
        if (ids.any { it in BLOCKED_GENRE_ID_SET }) return false
        val lowerTitle = movie.title.lowercase(Locale.forLanguageTag("tr"))
        if (blockedTitleKeywords.any { lowerTitle.contains(it) }) return false
        return true
    }

    fun isAllowedTmdbTv(tv: TmdbTvShow): Boolean {
        if (tv.adult) return false
        val ids = tv.genreIds.orEmpty()
        if (ids.any { it in BLOCKED_GENRE_ID_SET }) return false
        val lowerName = tv.name.lowercase(Locale.forLanguageTag("tr"))
        if (blockedTitleKeywords.any { lowerName.contains(it) }) return false
        return true
    }

    fun isAllowedTmdbSearchResult(result: TmdbSearchResult): Boolean {
        if (result.adult) return false
        val ids = result.genreIds.orEmpty()
        if (ids.any { it in BLOCKED_GENRE_ID_SET }) return false
        val text = "${result.title.orEmpty()} ${result.name.orEmpty()}".lowercase(Locale.forLanguageTag("tr"))
        if (blockedTitleKeywords.any { text.contains(it) }) return false
        return true
    }

    fun isAllowedContentItem(item: ContentItem): Boolean {
        if (item.isAdult) return false
        if (isBlockedAgeRating(item.safeAgeRating)) return false
        val ids = item.genreIds.orEmpty()
        if (ids.any { it in BLOCKED_GENRE_ID_SET }) return false
        val safeCategory = safeString(item.category)
        if (isBlockedGenreName(safeCategory)) return false
        val lowerTitle = safeString(item.title).lowercase(Locale.forLanguageTag("tr"))
        if (blockedTitleKeywords.any { lowerTitle.contains(it) }) return false
        return true
    }

    fun isAllowedContentDetail(
        detail: ContentDetail,
        isAdultFlag: Boolean = false
    ): Boolean {
        if (isAdultFlag) return false
        if (isBlockedAgeRating(detail.safeAgeRating)) return false
        if (safeList(detail.genres).any { isBlockedGenreName(it) }) return false
        if (isBlockedGenreName(safeString(detail.category))) return false
        val signs = detail.getSmartSigns()
        if (signs.any {
                it == SmartSign.AGE_13 ||
                    it == SmartSign.AGE_16 ||
                    it == SmartSign.AGE_18 ||
                    it == SmartSign.SEXUAL_CONTENT ||
                    it == SmartSign.VIOLENCE_FEAR
            }
        ) {
            return false
        }
        return true
    }

    fun isPreferredKidsItem(item: ContentItem): Boolean {
        val ids = item.genreIds.orEmpty()
        if (ids.any { it in PREFERRED_GENRE_ID_SET }) return true
        val lowerCat = safeString(item.category).lowercase(Locale.forLanguageTag("tr"))
        return preferredCategoryKeywords.any { lowerCat.contains(it) }
    }

    private fun safeString(value: String?): String = value.orEmpty()

    private fun <T> safeList(value: List<T?>?): List<T> = value?.filterNotNull().orEmpty()

    fun filterItems(items: List<ContentItem>, isKidsMode: Boolean, prioritizeKids: Boolean = true): List<ContentItem> {
        if (!isKidsMode) return items
        val allowed = items.filter { isAllowedContentItem(it) }
        if (!prioritizeKids) return allowed
        val (preferred, others) = allowed.partition { isPreferredKidsItem(it) }
        return preferred + others
    }

    fun isAllowedHeroBanner(hero: HeroBannerItem, isKidsMode: Boolean): Boolean {
        if (!isKidsMode) return true
        if (isBlockedGenreName(hero.primaryGenre)) return false
        val lowerTitle = hero.title.lowercase(Locale.forLanguageTag("tr"))
        if (blockedTitleKeywords.any { lowerTitle.contains(it) }) return false
        return true
    }
}

class UserProfileManager(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<UserProfilesState> = _state.asStateFlow()

    val activeProfile: UserProfile
        get() = _state.value.activeProfile

    val isKidsMode: Boolean
        get() = _state.value.isKidsMode

    private fun loadState(): UserProfilesState {
        val rawList = prefs.getString(KEY_PROFILES_JSON, null)
        val parsedList: List<UserProfile> = if (!rawList.isNullOrBlank()) {
            runCatching {
                val type = object : TypeToken<List<UserProfile?>>() {}.type
                gson.fromJson<List<UserProfile?>>(rawList, type)
                    ?.filterNotNull()
                    ?.map { it.normalized() }
                    ?.distinctBy { it.id }
                    .orEmpty()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val ensuredProfiles = if (parsedList.isEmpty()) {
            defaultProfiles()
        } else {
            parsedList
        }

        val savedActiveId = prefs.getString(KEY_ACTIVE_PROFILE_ID, null).orEmpty()
        val resolvedActiveId = ensuredProfiles.firstOrNull { it.id == savedActiveId }?.id
            ?: ensuredProfiles.first().id

        val initialState = UserProfilesState(
            profiles = ensuredProfiles,
            activeProfileId = resolvedActiveId
        )
        if (parsedList.isEmpty() || savedActiveId != resolvedActiveId) {
            persistState(initialState)
        }
        return initialState
    }

    private fun defaultProfiles(): List<UserProfile> = listOf(
        UserProfile(
            id = DEFAULT_MAIN_PROFILE_ID,
            name = DEFAULT_MAIN_PROFILE_NAME,
            isKids = false,
            tier = AccountTier.FREE,
            avatarPresetId = "falcon"
        ),
        UserProfile(
            id = DEFAULT_KIDS_PROFILE_ID,
            name = "Çocuk",
            isKids = true,
            tier = AccountTier.FREE,
            avatarPresetId = "kids_star"
        )
    )

    private fun persistState(newState: UserProfilesState) {
        prefs.edit()
            .putString(KEY_PROFILES_JSON, gson.toJson(newState.profiles))
            .putString(KEY_ACTIVE_PROFILE_ID, newState.activeProfileId)
            .apply()
    }

    fun switchProfile(profileId: String): UserProfile {
        val current = _state.value
        val target = current.profiles.firstOrNull { it.id == profileId } ?: current.activeProfile
        if (target.id == current.activeProfileId) return target
        val updated = current.copy(activeProfileId = target.id)
        persistState(updated)
        _state.value = updated
        return target
    }

    fun switchToKidsProfile(): UserProfile {
        val current = _state.value
        val existingKids = current.profiles.firstOrNull { it.isKids }
        return if (existingKids != null) {
            switchProfile(existingKids.id)
        } else {
            val created = createProfile(
                name = "Çocuk",
                isKids = true,
                tier = current.activeProfile.tier,
                avatarPresetId = "kids_star"
            )
            switchProfile(created.id)
        }
    }

    fun switchToAdultProfile(): UserProfile {
        val current = _state.value
        val existingAdult = current.profiles.firstOrNull { !it.isKids }
        return if (existingAdult != null) {
            switchProfile(existingAdult.id)
        } else {
            val created = createProfile(
                name = DEFAULT_MAIN_PROFILE_NAME,
                isKids = false,
                tier = current.activeProfile.tier,
                avatarPresetId = "falcon"
            )
            switchProfile(created.id)
        }
    }

    fun createProfile(
        name: String,
        isKids: Boolean,
        tier: AccountTier,
        avatarPresetId: String,
        customAvatarPath: String? = null,
        activateImmediately: Boolean = true
    ): UserProfile {
        val current = _state.value
        val profile = UserProfile(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { if (isKids) "Çocuk" else "Yeni Profil" },
            isKids = isKids,
            tier = tier,
            avatarPresetId = avatarPresetId.ifBlank { if (isKids) "kids_star" else "falcon" },
            customAvatarPath = customAvatarPath?.takeIf { File(it).exists() },
            createdAt = System.currentTimeMillis()
        ).normalized()

        val nextProfiles = current.profiles + profile
        val nextActiveId = if (activateImmediately) profile.id else current.activeProfileId
        val updated = UserProfilesState(profiles = nextProfiles, activeProfileId = nextActiveId)
        persistState(updated)
        _state.value = updated
        return profile
    }

    fun updateProfile(
        profileId: String,
        name: String? = null,
        isKids: Boolean? = null,
        tier: AccountTier? = null,
        avatarPresetId: String? = null,
        customAvatarPath: String? = null,
        clearCustomAvatar: Boolean = false
    ): UserProfile? {
        val current = _state.value
        var updatedProfile: UserProfile? = null
        val nextProfiles = current.profiles.map { profile ->
            if (profile.id != profileId) {
                profile
            } else {
                val oldAvatarPath = profile.customAvatarPath
                val resolvedAvatarPath = when {
                    clearCustomAvatar -> {
                        deleteAvatarFileQuietly(oldAvatarPath)
                        null
                    }
                    customAvatarPath != null -> {
                        if (oldAvatarPath != null && oldAvatarPath != customAvatarPath) {
                            deleteAvatarFileQuietly(oldAvatarPath)
                        }
                        customAvatarPath
                    }
                    else -> oldAvatarPath
                }
                val next = profile.copy(
                    name = name?.trim()?.ifBlank { profile.name } ?: profile.name,
                    isKids = isKids ?: profile.isKids,
                    tier = tier ?: profile.tier,
                    avatarPresetId = avatarPresetId?.ifBlank { profile.avatarPresetId } ?: profile.avatarPresetId,
                    customAvatarPath = resolvedAvatarPath
                ).normalized()
                updatedProfile = next
                next
            }
        }
        if (updatedProfile == null) return null
        val updatedState = current.copy(profiles = nextProfiles)
        persistState(updatedState)
        _state.value = updatedState
        return updatedProfile
    }

    fun deleteProfile(profileId: String): Boolean {
        val current = _state.value
        if (current.profiles.size <= 1) return false
        val target = current.profiles.firstOrNull { it.id == profileId } ?: return false
        deleteAvatarFileQuietly(target.customAvatarPath)
        val remaining = current.profiles.filterNot { it.id == profileId }
        val nextActiveId = if (current.activeProfileId == profileId) {
            remaining.first().id
        } else {
            current.activeProfileId
        }
        val updated = UserProfilesState(profiles = remaining, activeProfileId = nextActiveId)
        persistState(updated)
        _state.value = updated
        return true
    }

    fun copyGalleryImageToProfileAvatar(profileId: String, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, AVATAR_DIR_NAME).apply {
                if (!exists()) mkdirs()
            }
            val safeId = profileId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val destFile = File(dir, "avatar_${safeId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (!destFile.exists() || destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            destFile.absolutePath
        }.getOrNull()
    }

    fun syncDefaultNameFromAccount(accountDisplayName: String) {
        val clean = accountDisplayName.trim()
        if (clean.isBlank()) return
        val current = _state.value
        val main = current.profiles.firstOrNull { it.id == DEFAULT_MAIN_PROFILE_ID } ?: return
        if (main.name == DEFAULT_MAIN_PROFILE_NAME) {
            updateProfile(profileId = main.id, name = clean)
        }
    }

    private fun deleteAvatarFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == AVATAR_DIR_NAME) {
                file.delete()
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "falcon_user_profiles_v1"
        private const val KEY_PROFILES_JSON = "profiles_json"
        private const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
        private const val AVATAR_DIR_NAME = "profile_avatars"
        const val DEFAULT_MAIN_PROFILE_ID = "profile_default"
        const val DEFAULT_KIDS_PROFILE_ID = "profile_kids"
        const val DEFAULT_MAIN_PROFILE_NAME = "Falcon İzleyici"
    }
}
