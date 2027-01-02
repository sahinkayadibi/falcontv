package com.example.falcontv.data.model

import androidx.annotation.DrawableRes
import com.example.falcontv.R
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

enum class BottomNavTab {
    HOME,
    DISCOVER,
    LIVE_TV,
    MY_LIST,
    SETTINGS,
    // Legacy compatibility routes redirected to DISCOVER sub-filters
    MOVIES,
    SERIES,
    PLATFORMS
}

data class GenreCategory(
    val id: Int,
    val name: String
)

data class LiveTvChannel(
    val id: String,
    val name: String,
    val category: String,
    val logoUrl: String,
    val streamUrl: String,
    val accentHex: Long = 0xFF8B5CF6,
    val headers: Map<String, String> = emptyMap(),
    val userAgent: String? = null,
    val referer: String? = null,
    val origin: String? = null,
    val playlistId: String = "",
    val playlistName: String = "",
    val tvgId: String = ""
) {
    fun toContentItem(): ContentItem = ContentItem(
        id = id,
        title = name,
        posterUrl = logoUrl,
        detailUrl = streamUrl,
        category = category,
        providerName = playlistName.ifBlank { "Canlı TV" }
    )
}

data class UserM3uPlaylist(
    val id: String,
    val name: String,
    val sourceUrl: String = "",
    val rawContent: String = "",
    val channelCount: Int = 0,
    val enabled: Boolean = true,
    val addedAt: Long = 0L,
    val lastUpdatedAt: Long = 0L,
    val isRemoteDefault: Boolean = false
) {
    val isRemoteUrl: Boolean
        get() = sourceUrl.isNotBlank()
}

private val GAIN_WORD_REGEX = Regex("""\bgain\b""")
private val TOD_WORD_REGEX = Regex("""\btod\b""")
private val TRT_WORD_REGEX = Regex("""\btrt\b""")
private val WB_WORD_REGEX = Regex("""\bwb\b""")

private fun normalizePlatformKey(nameOrId: String): String =
    nameOrId.trim()
        .lowercase(Locale.ROOT)
        .lowercase(Locale.forLanguageTag("tr"))
        .replace("i\u0307", "i")
        .replace('ı', 'i')

@DrawableRes
fun getPlatformLogoRes(nameOrId: String?): Int? {
    if (nameOrId.isNullOrBlank()) return null
    val key = normalizePlatformKey(nameOrId)

    return when {
        key == "tabii" || key == "trt tabii" || key.contains("tabii") -> R.drawable.logo_tabii
        key == "blutv" || key == "hbo max (blutv)" || key.contains("blutv") -> R.drawable.logo_blutv
        key == "gain" || key == "gain tv" || GAIN_WORD_REGEX.containsMatchIn(key) -> R.drawable.logo_gain
        key == "tod" || key == "tod tv" || key == "bein connect" || TOD_WORD_REGEX.containsMatchIn(key) || key.contains("bein") -> R.drawable.logo_tod
        key == "trt" || key == "trt1" || key == "trt 1" || key.startsWith("trt ") || TRT_WORD_REGEX.containsMatchIn(key) -> R.drawable.ic_platform_trt
        key == "pixar" || key.contains("pixar") -> R.drawable.ic_platform_pixar
        key == "warner_bros" || key.contains("warner") || WB_WORD_REGEX.containsMatchIn(key) -> R.drawable.ic_platform_warner_bros
        key == "universal" || key.contains("universal") -> R.drawable.ic_platform_universal
        else -> null
    }
}

fun isCompactPlatformLogoRes(resId: Int?): Boolean {
    return resId == R.drawable.logo_prime_dark ||
        resId == R.drawable.logo_kanald_dark ||
        resId == R.drawable.logo_startv_dark ||
        resId == R.drawable.logo_hbomax_dark
}

/**
 * Koyu cam/poster zeminlerde görünürlüğü artırmak için beyaz/açık renklendirme (tint)
 * gerektiren koyu mürekkepli şeffaf yerel platform logoları.
 */
fun requiresLightTintOnDarkSurface(resId: Int?): Boolean {
    return resId == R.drawable.ic_platform_pixar ||
        resId == R.drawable.ic_platform_warner_bros ||
        resId == R.drawable.ic_platform_universal
}

@DrawableRes
fun getPlatformTransparentLogoRes(nameOrId: String?): Int? {
    if (nameOrId.isNullOrBlank()) return null
    val key = normalizePlatformKey(nameOrId)

    return when {
        key == "tabii" || key == "trt tabii" || key.contains("tabii") -> R.drawable.logo_tabii_dark
        key == "blutv" || key == "hbo max (blutv)" || key.contains("blutv") -> R.drawable.logo_blutv_dark
        key == "amazon prime video" || key == "prime video" || key == "amazon" || key == "prime" || key.contains("amazon prime") || key.contains("prime video") -> R.drawable.logo_prime_dark
        key == "kanal d" || key == "kanald" || key.contains("kanal d") -> R.drawable.logo_kanald_dark
        key == "star tv" || key == "startv" || key == "star" || key.contains("star tv") -> R.drawable.logo_startv_dark
        key == "hbo max" || key == "max" || key == "max (hbo)" || key == "hbo" || key.contains("hbo max") || key.contains("hbo") -> R.drawable.logo_hbomax_dark
        key == "gain" || key == "gain tv" || GAIN_WORD_REGEX.containsMatchIn(key) -> R.drawable.logo_gain_dark
        key == "tod" || key == "tod tv" || key == "bein connect" || TOD_WORD_REGEX.containsMatchIn(key) || key.contains("bein") -> R.drawable.logo_tod_dark
        key == "trt" || key == "trt1" || key == "trt 1" || key.startsWith("trt ") || TRT_WORD_REGEX.containsMatchIn(key) -> R.drawable.ic_platform_trt
        key == "pixar" || key.contains("pixar") -> R.drawable.ic_platform_pixar
        key == "warner_bros" || key.contains("warner") || WB_WORD_REGEX.containsMatchIn(key) -> R.drawable.ic_platform_warner_bros
        key == "universal" || key.contains("universal") -> R.drawable.ic_platform_universal
        else -> null
    }
}

data class PlatformLogoInfo(
    val name: String,
    val logoUrl: String? = null,
    @param:DrawableRes val localLogoRes: Int? = null,
    val isSquareIcon: Boolean = false
) {
    val hasLogo: Boolean
        get() = localLogoRes != null || !logoUrl.isNullOrBlank()

    val model: Any?
        get() = localLogoRes ?: logoUrl?.takeIf { it.isNotBlank() }

    companion object {
        val NONE = PlatformLogoInfo(name = "", logoUrl = null, localLogoRes = null, isSquareIcon = false)
    }
}

data class ResolvedPlatformLogo(
    val model: Any,
    val isSquareIcon: Boolean,
    val isCompactLogo: Boolean = false,
    val requiresLightTintOnDark: Boolean = false
)

private fun isLikelyWatchProviderSquareUrl(url: String): Boolean {
    val cleanPath = url.substringBefore("?").lowercase(Locale.ROOT)
    return cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg")
}

fun buildPlatformLogoInfo(
    rawName: String?,
    tmdbLogoPathOrUrl: String?,
    isSquareIcon: Boolean = false
): PlatformLogoInfo? {
    val cleanName = rawName?.trim().orEmpty()
    val localRes = getPlatformTransparentLogoRes(cleanName)
    if (localRes != null) {
        return PlatformLogoInfo(
            name = cleanName.ifBlank { "Platform" },
            logoUrl = null,
            localLogoRes = localRes,
            isSquareIcon = false
        )
    }
    val rawLogo = tmdbLogoPathOrUrl?.trim().orEmpty()
    if (rawLogo.isBlank() || rawLogo.endsWith(".svg", ignoreCase = true)) {
        return null
    }
    val resolvedUrl = if (rawLogo.startsWith("http://", ignoreCase = true) || rawLogo.startsWith("https://", ignoreCase = true)) {
        rawLogo
    } else {
        val normalizedPath = if (rawLogo.startsWith("/")) rawLogo else "/$rawLogo"
        "https://image.tmdb.org/t/p/w185$normalizedPath"
    }
    return PlatformLogoInfo(
        name = cleanName,
        logoUrl = resolvedUrl,
        localLogoRes = null,
        isSquareIcon = isSquareIcon
    )
}

fun getPlatformTransparentLogo(providerName: String?): Any? {
    if (providerName.isNullOrBlank()) return null
    val localRes = getPlatformTransparentLogoRes(providerName)
    if (localRes != null) return localRes

    val key = normalizePlatformKey(providerName)
    val cachedUrl = DiscoveryCatalogs.platformLogoCache[key]
    if (!cachedUrl.isNullOrBlank()) return cachedUrl

    val p = DiscoveryCatalogs.DEFAULT_PLATFORMS.find {
        it.id == key ||
            normalizePlatformKey(it.name) == key ||
            normalizePlatformKey(it.shortMark) == key
    }
    return p?.logoUrl?.takeIf { it.isNotBlank() }
}

fun resolvePlatformLogo(
    providerName: String?,
    platformLogoUrl: String? = null,
    platformIds: List<String>? = null,
    isSquareIcon: Boolean = false
): ResolvedPlatformLogo? {
    getPlatformTransparentLogoRes(providerName)?.let { resId ->
        return ResolvedPlatformLogo(
            model = resId,
            isSquareIcon = false,
            isCompactLogo = isCompactPlatformLogoRes(resId),
            requiresLightTintOnDark = requiresLightTintOnDarkSurface(resId)
        )
    }
    platformIds?.firstNotNullOfOrNull { getPlatformTransparentLogoRes(it) }?.let { resId ->
        return ResolvedPlatformLogo(
            model = resId,
            isSquareIcon = false,
            isCompactLogo = isCompactPlatformLogoRes(resId),
            requiresLightTintOnDark = requiresLightTintOnDarkSurface(resId)
        )
    }

    platformLogoUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
        return ResolvedPlatformLogo(
            model = url,
            isSquareIcon = isSquareIcon || isLikelyWatchProviderSquareUrl(url),
            isCompactLogo = false,
            requiresLightTintOnDark = false
        )
    }

    getPlatformTransparentLogo(providerName)?.let { model ->
        val resId = model as? Int
        return ResolvedPlatformLogo(
            model = model,
            isSquareIcon = resId == null,
            isCompactLogo = isCompactPlatformLogoRes(resId),
            requiresLightTintOnDark = requiresLightTintOnDarkSurface(resId)
        )
    }
    platformIds?.firstNotNullOfOrNull { getPlatformTransparentLogo(it) }?.let { model ->
        val resId = model as? Int
        return ResolvedPlatformLogo(
            model = model,
            isSquareIcon = resId == null,
            isCompactLogo = isCompactPlatformLogoRes(resId),
            requiresLightTintOnDark = requiresLightTintOnDarkSurface(resId)
        )
    }

    return null
}

fun resolvePlatformLogoModel(
    providerName: String?,
    platformLogoUrl: String? = null,
    platformIds: List<String>? = null
): Any? = resolvePlatformLogo(
    providerName = providerName,
    platformLogoUrl = platformLogoUrl,
    platformIds = platformIds
)?.model

data class StreamingPlatform(
    val id: String,
    val name: String,
    val category: String,
    val logoUrl: String,
    val brandColorHex: Long,
    val accentTextColorHex: Long = 0xFFFFFFFF,
    val shortMark: String,
    val tmdbWatchProviderId: Int? = null,
    val tmdbNetworkId: Int? = null,
    val tmdbNetworkIds: List<Int> = emptyList(),
    val tmdbCompanyIds: List<Int> = emptyList(),
    val tmdbOriginCountry: String? = null,
    val watchRegion: String = "TR",
    val inatBoxCategoryName: String? = null,
    val fallbackSearchQueries: List<String> = emptyList(),
    @param:DrawableRes val logoResId: Int? = null
) {
    @get:DrawableRes
    val localLogoRes: Int?
        get() = logoResId ?: getPlatformLogoRes(id) ?: getPlatformLogoRes(name)
}

data class HeroBannerItem(
    val id: String,
    val tmdbId: Int,
    val title: String,
    val originalTitle: String = "",
    val overview: String,
    val backdropUrl: String,
    val posterUrl: String,
    val rating: Double,
    val year: String,
    val durationLabel: String = "",
    val primaryGenre: String = "",
    val badgeLabel: String = "TREND #1 • FİLM",
    val detailUrl: String,
    val isMovie: Boolean = true,
    val logoUrl: String = ""
) {
    fun toContentItem(): ContentItem = ContentItem(
        id = id,
        title = title,
        posterUrl = posterUrl.ifBlank { backdropUrl },
        backdropUrl = backdropUrl.ifBlank { posterUrl },
        logoUrl = logoUrl,
        detailUrl = detailUrl,
        category = primaryGenre.ifBlank { if (isMovie) "Film" else "Dizi" },
        providerName = "TMDb",
        year = year,
        rating = DiscoveryCatalogs.formatImdbScore(rating),
        overview = overview.trim().takeIf { it.isNotBlank() }
    )
}

object DiscoveryCatalogs {
    val platformLogoCache = ConcurrentHashMap<String, String>()

    val DEFAULT_MOVIE_GENRES: List<GenreCategory> = listOf(
        GenreCategory(0, "Tümü"),
        GenreCategory(28, "Aksiyon"),
        GenreCategory(35, "Komedi"),
        GenreCategory(18, "Dram"),
        GenreCategory(878, "Bilim Kurgu"),
        GenreCategory(27, "Korku"),
        GenreCategory(53, "Gerilim"),
        GenreCategory(16, "Animasyon"),
        GenreCategory(12, "Macera"),
        GenreCategory(80, "Suç"),
        GenreCategory(14, "Fantastik"),
        GenreCategory(10749, "Romantik"),
        GenreCategory(99, "Belgesel"),
        GenreCategory(10751, "Aile")
    )

    val DEFAULT_SERIES_GENRES: List<GenreCategory> = listOf(
        GenreCategory(0, "Tümü"),
        GenreCategory(10759, "Aksiyon & Macera"),
        GenreCategory(18, "Dram"),
        GenreCategory(35, "Komedi"),
        GenreCategory(10765, "Bilim Kurgu & Fantazi"),
        GenreCategory(80, "Suç"),
        GenreCategory(9648, "Gizem"),
        GenreCategory(16, "Animasyon"),
        GenreCategory(99, "Belgesel"),
        GenreCategory(10751, "Aile"),
        GenreCategory(10768, "Savaş & Politik")
    )

    const val LIVE_TV_FAVORITES_CATEGORY = "Favoriler"
    const val LIVE_TV_ALL_CATEGORY = "Tümü"
    const val LIVE_TV_M3U_CATEGORY = "M3U Listelerim"

    fun isSystemLiveTvCategory(category: String): Boolean {
        val trimmed = category.trim()
        return trimmed.equals(LIVE_TV_FAVORITES_CATEGORY, ignoreCase = true) ||
            trimmed.equals(LIVE_TV_ALL_CATEGORY, ignoreCase = true) ||
            trimmed.equals(LIVE_TV_M3U_CATEGORY, ignoreCase = true)
    }

    val LIVE_TV_CATEGORIES: List<String> = listOf(
        "Tümü",
        "Ulusal",
        "Haber",
        "Spor",
        "Belgesel",
        "Çocuk",
        "Müzik",
        "Sinema"
    )

    val DEFAULT_LIVE_TV_CHANNELS: List<LiveTvChannel> = listOf(
        // Ulusal
        LiveTvChannel(
            id = "tv_trt1",
            name = "TRT 1",
            category = "Ulusal",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-1-logo.png",
            streamUrl = "https://tv-trt1.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFFE11D48
        ),
        LiveTvChannel(
            id = "tv_atv",
            name = "ATV",
            category = "Ulusal",
            logoUrl = "https://i.imgur.com/8K4wK3L.png",
            streamUrl = "https://trkvz-live.daioncdn.net/atv/atv.m3u8",
            accentHex = 0xFF0EA5E9
        ),
        LiveTvChannel(
            id = "tv_kanald",
            name = "Kanal D",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3c/Kanal_D_logo.svg/240px-Kanal_D_logo.svg.png",
            streamUrl = "https://demiroren-live.daioncdn.net/kanald/kanald.m3u8",
            accentHex = 0xFF2563EB
        ),
        LiveTvChannel(
            id = "tv_showtv",
            name = "Show TV",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/Show_TV_logo.svg/240px-Show_TV_logo.svg.png",
            streamUrl = "https://ciner-live.daioncdn.net/showtv/showtv.m3u8",
            accentHex = 0xFFDC2626
        ),
        LiveTvChannel(
            id = "tv_startv",
            name = "Star TV",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/50/Star_TV_logo.svg/240px-Star_TV_logo.svg.png",
            streamUrl = "https://dogus-live.daioncdn.net/startv/startv.m3u8",
            accentHex = 0xFF7C3AED
        ),
        LiveTvChannel(
            id = "tv_now",
            name = "NOW",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/NOW_Turkey_logo.svg/240px-NOW_Turkey_logo.svg.png",
            streamUrl = "https://uycyyuuzyh.turknet.ercdn.net/nphindgytw/nowtv/nowtv.m3u8",
            accentHex = 0xFFEF4444
        ),
        LiveTvChannel(
            id = "tv_tv8",
            name = "TV8",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/3/3e/TV8_logo.svg/240px-TV8_logo.svg.png",
            streamUrl = "https://tv8-live.daioncdn.net/tv8/tv8.m3u8",
            accentHex = 0xFF0284C7
        ),
        LiveTvChannel(
            id = "tv_kanal7",
            name = "Kanal 7",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c8/Kanal_7_logo.svg/240px-Kanal_7_logo.svg.png",
            streamUrl = "https://kanal7-live.daioncdn.net/kanal7/kanal7.m3u8",
            accentHex = 0xFF1D4ED8
        ),
        LiveTvChannel(
            id = "tv_beyaztv",
            name = "Beyaz TV",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/53/Beyaz_TV_logo.svg/240px-Beyaz_TV_logo.svg.png",
            streamUrl = "https://beyaztv-live.daioncdn.net/beyaztv/beyaztv.m3u8",
            accentHex = 0xFF6366F1
        ),
        LiveTvChannel(
            id = "tv_360",
            name = "360 TV",
            category = "Ulusal",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c2/360_TV_logo.svg/240px-360_TV_logo.svg.png",
            streamUrl = "https://turkmedya-live.ercdn.net/tv360/tv360.m3u8",
            accentHex = 0xFF14B8A6
        ),
        // Haber
        LiveTvChannel(
            id = "tv_trthaber",
            name = "TRT Haber",
            category = "Haber",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-haber-logo.png",
            streamUrl = "https://tv-trthaber.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFFDC2626
        ),
        LiveTvChannel(
            id = "tv_ntv",
            name = "NTV",
            category = "Haber",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/b/b5/NTV_logo.svg/240px-NTV_logo.svg.png",
            streamUrl = "https://dogus-live.daioncdn.net/ntv/ntv.m3u8",
            accentHex = 0xFF0369A1
        ),
        LiveTvChannel(
            id = "tv_cnnturk",
            name = "CNN Türk",
            category = "Haber",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/6/66/CNN_T%C3%BCrk_logo.svg/240px-CNN_T%C3%BCrk_logo.svg.png",
            streamUrl = "https://demiroren-live.daioncdn.net/cnnturk/cnnturk.m3u8",
            accentHex = 0xFFB91C1C
        ),
        LiveTvChannel(
            id = "tv_haberturk",
            name = "Habertürk",
            category = "Haber",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/07/Habert%C3%BCrk_TV_logo.svg/240px-Habert%C3%BCrk_TV_logo.svg.png",
            streamUrl = "https://ciner-live.daioncdn.net/haberturktv/haberturktv.m3u8",
            accentHex = 0xFF991B1B
        ),
        LiveTvChannel(
            id = "tv_ahaber",
            name = "A Haber",
            category = "Haber",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/4/45/A_Haber_logo.svg/240px-A_Haber_logo.svg.png",
            streamUrl = "https://trkvz-live.daioncdn.net/ahaber/ahaber.m3u8",
            accentHex = 0xFFEA580C
        ),
        LiveTvChannel(
            id = "tv_bloomberght",
            name = "Bloomberg HT",
            category = "Haber",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/Bloomberg_HT_logo.svg/240px-Bloomberg_HT_logo.svg.png",
            streamUrl = "https://ciner-live.daioncdn.net/bloomberght/bloomberght.m3u8",
            accentHex = 0xFF4F46E5
        ),
        LiveTvChannel(
            id = "tv_trtworld",
            name = "TRT World",
            category = "Haber",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-world-logo.png",
            streamUrl = "https://tv-trtworld.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFF0891B2
        ),
        // Spor
        LiveTvChannel(
            id = "tv_trtspor",
            name = "TRT Spor",
            category = "Spor",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-spor-logo.png",
            streamUrl = "https://tv-trtspor1.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFF16A34A
        ),
        LiveTvChannel(
            id = "tv_trtsporyildiz",
            name = "TRT Spor Yıldız",
            category = "Spor",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-spor-yildiz-logo.png",
            streamUrl = "https://tv-trtspor2.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFF15803D
        ),
        LiveTvChannel(
            id = "tv_aspor",
            name = "A Spor",
            category = "Spor",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f2/A_Spor_logo.svg/240px-A_Spor_logo.svg.png",
            streamUrl = "https://trkvz-live.daioncdn.net/aspor/aspor.m3u8",
            accentHex = 0xFF059669
        ),
        LiveTvChannel(
            id = "tv_htspor",
            name = "HT Spor",
            category = "Spor",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/07/Habert%C3%BCrk_TV_logo.svg/240px-Habert%C3%BCrk_TV_logo.svg.png",
            streamUrl = "https://ciner-live.daioncdn.net/htspor/htspor.m3u8",
            accentHex = 0xFF10B981
        ),
        // Belgesel
        LiveTvChannel(
            id = "tv_trtbelgesel",
            name = "TRT Belgesel",
            category = "Belgesel",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-belgesel-logo.png",
            streamUrl = "https://tv-trtbelgesel.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFFCA8A04
        ),
        LiveTvChannel(
            id = "tv_trt2",
            name = "TRT 2",
            category = "Belgesel",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-2-logo.png",
            streamUrl = "https://tv-trt2.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFFD97706
        ),
        LiveTvChannel(
            id = "tv_dmax",
            name = "DMAX",
            category = "Belgesel",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/d/d3/DMAX_logo.svg/240px-DMAX_logo.svg.png",
            streamUrl = "https://dogus-live.daioncdn.net/dmax/dmax.m3u8",
            accentHex = 0xFFEA580C
        ),
        LiveTvChannel(
            id = "tv_tlc",
            name = "TLC",
            category = "Belgesel",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/74/TLC_Logo.svg/240px-TLC_Logo.svg.png",
            streamUrl = "https://dogus-live.daioncdn.net/tlc/tlc.m3u8",
            accentHex = 0xFFE11D48
        ),
        // Çocuk
        LiveTvChannel(
            id = "tv_trtcocuk",
            name = "TRT Çocuk",
            category = "Çocuk",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-cocuk-logo.png",
            streamUrl = "https://tv-trtcocuk.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFFF59E0B
        ),
        LiveTvChannel(
            id = "tv_minikago",
            name = "Minika GO",
            category = "Çocuk",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/1/10/Minika_GO_logo.svg/240px-Minika_GO_logo.svg.png",
            streamUrl = "https://trkvz-live.daioncdn.net/minikago/minikago.m3u8",
            accentHex = 0xFF06B6D4
        ),
        LiveTvChannel(
            id = "tv_minikacocuk",
            name = "Minika Çocuk",
            category = "Çocuk",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0a/Minika_%C3%87ocuk_logo.svg/240px-Minika_%C3%87ocuk_logo.svg.png",
            streamUrl = "https://trkvz-live.daioncdn.net/minikacocuk/minikacocuk.m3u8",
            accentHex = 0xFFEC4899
        ),
        // Müzik
        LiveTvChannel(
            id = "tv_trtmuzik",
            name = "TRT Müzik",
            category = "Müzik",
            logoUrl = "https://cdn-i.pr.trt.com.tr/trttv/2021/05/03/trt-muzik-logo.png",
            streamUrl = "https://tv-trtmuzik.medya.trt.com.tr/master.m3u8",
            accentHex = 0xFF9333EA
        ),
        LiveTvChannel(
            id = "tv_kralpop",
            name = "Kral Pop TV",
            category = "Müzik",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/5/55/Kral_Pop_TV_logo.svg/240px-Kral_Pop_TV_logo.svg.png",
            streamUrl = "https://dogus-live.daioncdn.net/kralpoptv/kralpoptv.m3u8",
            accentHex = 0xFFDB2777
        ),
        // Sinema
        LiveTvChannel(
            id = "tv_tv2",
            name = "teve2",
            category = "Sinema",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/7/7c/Teve2_logo.svg/240px-Teve2_logo.svg.png",
            streamUrl = "https://demiroren-live.daioncdn.net/teve2/teve2.m3u8",
            accentHex = 0xFF8B5CF6
        ),
        LiveTvChannel(
            id = "tv_a2",
            name = "a2",
            category = "Sinema",
            logoUrl = "https://upload.wikimedia.org/wikipedia/commons/thumb/2/20/A2_TV_logo.svg/240px-A2_TV_logo.svg.png",
            streamUrl = "https://trkvz-live.daioncdn.net/a2tv/a2tv.m3u8",
            accentHex = 0xFFF97316
        )
    )

    val PLATFORM_CATEGORIES: List<String> = listOf(
        "Tümü",
        "Global",
        "Yerli",
        "Sinema & Sanat",
        "Spor"
    )

    val DEFAULT_PLATFORMS: List<StreamingPlatform> = listOf(
        StreamingPlatform(
            id = "netflix",
            name = "Netflix",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/pbpMk2JmcoNnQwx5JGpXngfoWtp.jpg",
            brandColorHex = 0xFFE50914,
            shortMark = "N",
            tmdbWatchProviderId = 8,
            tmdbNetworkId = 213,
            inatBoxCategoryName = "Netflix"
        ),
        StreamingPlatform(
            id = "disney_plus",
            name = "Disney+",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/97yvRBw1GzX7fXprcF80er19ot.jpg",
            brandColorHex = 0xFF113CCF,
            shortMark = "D+",
            tmdbWatchProviderId = 337,
            tmdbNetworkId = 2739,
            inatBoxCategoryName = "Disney+"
        ),
        StreamingPlatform(
            id = "prime_video",
            name = "Amazon Prime Video",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/dQeAar5H991VYporEjUspolDarG.jpg",
            brandColorHex = 0xFF00A8E1,
            shortMark = "prime",
            tmdbWatchProviderId = 119,
            tmdbNetworkId = 1024,
            inatBoxCategoryName = "Amazon Prime"
        ),
        StreamingPlatform(
            id = "max",
            name = "Max (HBO)",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/fksCUZ9QDWZMUwL2LgMtLckROUN.jpg",
            brandColorHex = 0xFF002BE7,
            shortMark = "max",
            tmdbWatchProviderId = 1899,
            tmdbNetworkId = 49,
            watchRegion = "US",
            inatBoxCategoryName = "HBO Max"
        ),
        StreamingPlatform(
            id = "apple_tv",
            name = "Apple TV+",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/2E03IAZsX4ZaUqM7tXlctEPMGWS.jpg",
            brandColorHex = 0xFF1C1C1E,
            shortMark = "tv+",
            tmdbWatchProviderId = 350,
            tmdbNetworkId = 2552,
            watchRegion = "US"
        ),
        StreamingPlatform(
            id = "blutv",
            name = "HBO Max (BluTV)",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFF3A1382,
            shortMark = "HBO MAX",
            tmdbWatchProviderId = 341,
            tmdbNetworkId = 2890,
            inatBoxCategoryName = "HBO Max",
            fallbackSearchQueries = listOf(
                "Prens", "Behzat Ç.", "Saygı", "İlk ve Son", "Alef",
                "Bozkır", "Börü", "Yeşilçam", "Doğu", "Magarsus", "Kıyma", "Çekiç ve Gül",
                "The Last of Us", "House of the Dragon"
            ),
            logoResId = R.drawable.logo_blutv
        ),
        StreamingPlatform(
            id = "exxen",
            name = "EXXEN",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFFFFCB05,
            accentTextColorHex = 0xFF111111,
            shortMark = "EXXEN",
            tmdbWatchProviderId = 1791,
            tmdbNetworkId = 4438,
            inatBoxCategoryName = "EXXEN",
            fallbackSearchQueries = listOf(
                "Gibi", "Leyla ile Mecnun", "Konuşanlar", "Sadece Arkadaşız",
                "Hükümsüz", "Şeref Bey", "Vahşi Şeyler", "Sihirli Annem",
                "Aşk Kumardır", "Ölüm Zamanı", "İlginç Bazı Olaylar", "Yetiş Zeynep"
            )
        ),
        StreamingPlatform(
            id = "gain",
            name = "GAİN",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFFE11D48,
            shortMark = "GAİN",
            tmdbWatchProviderId = 1861,
            tmdbNetworkId = 4796,
            inatBoxCategoryName = "Gain",
            fallbackSearchQueries = listOf(
                "Ayak İşleri", "10 Bin Adım", "Mahsun J", "Ru", "Aslında Özgürsün",
                "Hamlet", "Şahsiyet", "Doğu", "Etkileyici", "Cezailer", "Arın", "Esas Oğlan"
            ),
            logoResId = R.drawable.logo_gain
        ),
        StreamingPlatform(
            id = "tabii",
            name = "tabii",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFF00C48C,
            accentTextColorHex = 0xFF061B15,
            shortMark = "tabii",
            tmdbNetworkId = 6854,
            tmdbNetworkIds = listOf(6854),
            tmdbCompanyIds = listOf(295652),
            tmdbOriginCountry = "TR",
            inatBoxCategoryName = "Tabii",
            fallbackSearchQueries = listOf(
                "Gassal", "Mevlana Celaleddin-i Rumi", "Kudüs Fatihi Selahaddin Eyyubi",
                "Mehmed: Fetihler Sultanı", "Yeşil Deniz: Milenyum", "Modern Doğu Masalları",
                "Şebeke", "Hay Sultan", "Teşkilat", "Gönül Dağı", "Son Gün", "Hür",
                "Altay", "Akif", "Küçük Dahi İbn-i Sina", "Tozkoparan İskender"
            ),
            logoResId = R.drawable.logo_tabii
        ),
        StreamingPlatform(
            id = "mubi",
            name = "MUBI",
            category = "Sinema & Sanat",
            logoUrl = "https://image.tmdb.org/t/p/original/fj9Y8iIMFUC6952HwxbGixTQPb7.jpg",
            brandColorHex = 0xFF001489,
            shortMark = "MUBI",
            tmdbWatchProviderId = 11,
            inatBoxCategoryName = "MUBI Filmleri"
        ),
        StreamingPlatform(
            id = "paramount_plus",
            name = "Paramount+",
            category = "Global",
            logoUrl = "https://image.tmdb.org/t/p/original/h5DcR0J2EESLitnhR8xLG1QymTE.jpg",
            brandColorHex = 0xFF0064FF,
            shortMark = "P+",
            tmdbWatchProviderId = 531,
            tmdbNetworkId = 4330,
            watchRegion = "US"
        ),
        StreamingPlatform(
            id = "tod",
            name = "TOD / beIN",
            category = "Spor",
            logoUrl = "",
            brandColorHex = 0xFF4B1D8C,
            shortMark = "TOD",
            tmdbWatchProviderId = null,
            fallbackSearchQueries = listOf(
                "Erkek Severse", "Hayaller ve Hayatlar", "Var Bunlar", "Sorgu",
                "Zamanın Kapıları", "Fandom", "Oğlum", "Aile", "Dune", "Oppenheimer",
                "Interstellar", "Gladyatör", "Sarmaşık Zamanı", "Aşka Düşman"
            ),
            logoResId = R.drawable.logo_tod
        ),
        StreamingPlatform(
            id = "trt",
            name = "TRT",
            category = "Yerli",
            logoUrl = "",
            brandColorHex = 0xFFE30A17,
            accentTextColorHex = 0xFFFFFFFF,
            shortMark = "TRT",
            // Verified TMDB IDs: 869=TRT 1 (TR), 6854=tabii (TR), 937=TRT Çocuk (TR), 4232=TRT Belgesel (TR)
            tmdbNetworkId = 869,
            tmdbNetworkIds = listOf(869, 6854, 937, 4232),
            // Verified TMDB companies: 85580=TRT, 157936=TRT BELGESEL, 178407=TRT 12 PUNTO, 295652=TRT Tabii, 320065=TRT Sinema
            tmdbCompanyIds = listOf(85580, 157936, 178407, 295652, 320065),
            tmdbOriginCountry = "TR",
            inatBoxCategoryName = "Tabii",
            fallbackSearchQueries = listOf(
                "Teşkilat", "Gönül Dağı", "Mehmed: Fetihler Sultanı", "Kudüs Fatihi Selahaddin Eyyubi",
                "Gassal", "Diriliş: Ertuğrul", "Payitaht Abdülhamid", "Masumlar Apartmanı",
                "Uyanış: Büyük Selçuklu", "Alparslan: Büyük Selçuklu", "Barbaroslar: Akdeniz'in Kılıcı",
                "Seksenler", "Leyla ile Mecnun", "Yeşil Deniz", "Rafadan Tayfa",
                "Mevlana Celaleddin-i Rumi", "Kesişme: İyi ki Varsın Eren", "Son Akşam Yemeği"
            ),
            logoResId = R.drawable.ic_platform_trt
        ),
        StreamingPlatform(
            id = "pixar",
            name = "PIXAR",
            category = "Sinema & Sanat",
            logoUrl = "",
            brandColorHex = 0xFF0B2E59,
            accentTextColorHex = 0xFFFFFFFF,
            shortMark = "PIXAR",
            tmdbCompanyIds = listOf(3),
            logoResId = R.drawable.ic_platform_pixar
        ),
        StreamingPlatform(
            id = "warner_bros",
            name = "Warner Bros.",
            category = "Sinema & Sanat",
            logoUrl = "",
            brandColorHex = 0xFF0047AB,
            accentTextColorHex = 0xFFFFD166,
            shortMark = "WB",
            // Verified TMDB companies: 174=Warner Bros. Pictures, 1957=Warner Bros. Television
            tmdbCompanyIds = listOf(174, 1957),
            logoResId = R.drawable.ic_platform_warner_bros
        ),
        StreamingPlatform(
            id = "universal",
            name = "UNIVERSAL",
            category = "Sinema & Sanat",
            logoUrl = "",
            brandColorHex = 0xFF0F2B5B,
            accentTextColorHex = 0xFFE2E8F0,
            shortMark = "UNIVERSAL",
            tmdbCompanyIds = listOf(33),
            logoResId = R.drawable.ic_platform_universal
        )
    )

    data class PlatformTmdbQueryPlan(
        val movieCompanyIds: List<Int>,
        val movieWatchProviderId: Int?,
        val tvNetworkIds: List<Int>,
        val tvCompanyIds: List<Int>,
        val tvWatchProviderId: Int?,
        val originCountry: String?,
        val watchRegion: String
    ) {
        val shouldQueryMovies: Boolean
            get() = movieCompanyIds.isNotEmpty() || (movieWatchProviderId != null && movieWatchProviderId > 0)

        val shouldQueryTv: Boolean
            get() = tvNetworkIds.isNotEmpty() ||
                tvCompanyIds.isNotEmpty() ||
                (tvWatchProviderId != null && tvWatchProviderId > 0)
    }

    data class DiscoverFilterPlatformParams(
        val watchProviderIds: List<Int>,
        val networkIds: List<Int>,
        val companyIds: List<Int>,
        val originCountry: String?,
        val hasAnyPlatformFilter: Boolean
    )

    /**
     * Platform için güvenli TMDB /discover/movie ve /discover/tv filtre planı üretir.
     * - `/discover/movie` uç noktası `with_networks` desteklemediğinden film sorgusunda yalnızca
     *   `with_companies` ve/veya `with_watch_providers` kullanılır; ikisi de yoksa film sorgusu atlanır.
     * - `tmdbOriginCountry` (ör. "TR") tanımlıysa hem film hem dizi sorgularında korunur.
     */
    fun buildPlatformTmdbQueryPlan(platform: StreamingPlatform): PlatformTmdbQueryPlan {
        val networkIds = buildList {
            platform.tmdbNetworkId?.takeIf { it > 0 }?.let { add(it) }
            platform.tmdbNetworkIds.filter { it > 0 }.forEach { add(it) }
        }.distinct()
        val companyIds = platform.tmdbCompanyIds.filter { it > 0 }.distinct()
        val watchProviderId = platform.tmdbWatchProviderId?.takeIf { it > 0 }
        val originCountry = platform.tmdbOriginCountry?.trim()?.takeIf { it.isNotBlank() }
        val watchRegion = platform.watchRegion.trim().ifBlank { "TR" }
        return PlatformTmdbQueryPlan(
            movieCompanyIds = companyIds,
            movieWatchProviderId = watchProviderId,
            tvNetworkIds = networkIds,
            tvCompanyIds = companyIds,
            tvWatchProviderId = watchProviderId,
            originCountry = originCountry,
            watchRegion = watchRegion
        )
    }

    fun buildDiscoverFilterPlatformParams(
        platforms: List<StreamingPlatform>,
        isSeries: Boolean
    ): DiscoverFilterPlatformParams {
        if (platforms.isEmpty()) {
            return DiscoverFilterPlatformParams(
                watchProviderIds = emptyList(),
                networkIds = emptyList(),
                companyIds = emptyList(),
                originCountry = null,
                hasAnyPlatformFilter = false
            )
        }
        val watchProviderIds = platforms.mapNotNull { it.tmdbWatchProviderId?.takeIf { id -> id > 0 } }.distinct()
        val companyIds = platforms.flatMap { it.tmdbCompanyIds }.filter { it > 0 }.distinct()
        val networkIds = if (isSeries) {
            platforms.flatMap { p ->
                buildList {
                    p.tmdbNetworkId?.takeIf { it > 0 }?.let { add(it) }
                    p.tmdbNetworkIds.filter { it > 0 }.forEach { add(it) }
                }
            }.distinct()
        } else {
            emptyList()
        }
        val originCountries = platforms.mapNotNull { it.tmdbOriginCountry?.trim()?.takeIf { c -> c.isNotBlank() } }.distinct()
        val originCountry = if (originCountries.size == 1 && platforms.all { !it.tmdbOriginCountry.isNullOrBlank() }) {
            originCountries.first()
        } else {
            null
        }
        val hasAnyFilter = if (isSeries) {
            watchProviderIds.isNotEmpty() || networkIds.isNotEmpty() || companyIds.isNotEmpty()
        } else {
            watchProviderIds.isNotEmpty() || companyIds.isNotEmpty()
        }
        return DiscoverFilterPlatformParams(
            watchProviderIds = watchProviderIds,
            networkIds = networkIds,
            companyIds = companyIds,
            originCountry = originCountry,
            hasAnyPlatformFilter = hasAnyFilter
        )
    }

    fun applyPlatformOrder(
        platforms: List<StreamingPlatform>,
        savedOrderIds: List<String>
    ): List<StreamingPlatform> {
        if (savedOrderIds.isEmpty()) return platforms
        val byId = platforms.associateBy { it.id }
        val ordered = mutableListOf<StreamingPlatform>()
        val used = mutableSetOf<String>()
        for (id in savedOrderIds) {
            val match = byId[id]
            if (match != null && used.add(id)) {
                ordered.add(match)
            }
        }
        for (p in platforms) {
            if (used.add(p.id)) {
                ordered.add(p)
            }
        }
        return ordered
    }

    fun movePlatform(
        platforms: List<StreamingPlatform>,
        fromIndex: Int,
        toIndex: Int
    ): List<StreamingPlatform> {
        if (fromIndex == toIndex) return platforms
        if (fromIndex !in platforms.indices || toIndex !in platforms.indices) return platforms
        val mutable = platforms.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    const val LIVE_TV_ALL_ORDER_KEY = "__all__"
    const val LIVE_TV_FAVORITES_ORDER_KEY = "__favorites__"

    fun normalizeLiveTvOrderCategoryKey(category: String): String =
        category.trim().lowercase(java.util.Locale.ROOT)

    fun liveTvFavoriteKey(url: String): String =
        WatchProgressHelper.extractContentKey(url)
            .ifBlank { url.trim().lowercase(java.util.Locale.ROOT) }

    fun liveTvChannelStableKey(channel: LiveTvChannel): String =
        channel.id.trim().lowercase(java.util.Locale.ROOT)
            .ifBlank { liveTvFavoriteKey(channel.streamUrl) }

    /**
     * Applies user's saved Live TV folder/category order while keeping system tabs
     * ("Favoriler", "Tümü", "M3U Listelerim") always pinned at the very top.
     */
    fun applyLiveTvCategoryOrder(
        categories: List<String>,
        savedOrder: List<String>
    ): List<String> {
        if (categories.size <= 1) return categories
        val hasFavorites = categories.any { it.equals(LIVE_TV_FAVORITES_CATEGORY, ignoreCase = true) }
        val hasAll = categories.any { it.equals(LIVE_TV_ALL_CATEGORY, ignoreCase = true) }
        val hasM3u = categories.any { it.equals(LIVE_TV_M3U_CATEGORY, ignoreCase = true) }
        val nonSystem = categories.filterNot { isSystemLiveTvCategory(it) }

        val ordered = ArrayList<String>(categories.size)
        if (hasFavorites) ordered.add(LIVE_TV_FAVORITES_CATEGORY)
        if (hasAll) ordered.add(LIVE_TV_ALL_CATEGORY)
        if (hasM3u) ordered.add(LIVE_TV_M3U_CATEGORY)

        if (savedOrder.isEmpty()) {
            ordered.addAll(nonSystem)
            return ordered
        }

        val byNorm = LinkedHashMap<String, String>(nonSystem.size)
        for (cat in nonSystem) {
            val norm = normalizeLiveTvOrderCategoryKey(cat)
            if (norm.isNotBlank() && !byNorm.containsKey(norm)) {
                byNorm[norm] = cat
            }
        }
        val used = HashSet<String>(nonSystem.size)
        for (saved in savedOrder) {
            if (isSystemLiveTvCategory(saved)) continue
            val norm = normalizeLiveTvOrderCategoryKey(saved)
            val match = byNorm[norm]
            if (match != null && used.add(norm)) {
                ordered.add(match)
            }
        }
        for (cat in nonSystem) {
            val norm = normalizeLiveTvOrderCategoryKey(cat)
            if (used.add(norm)) {
                ordered.add(cat)
            }
        }
        return ordered
    }

    /**
     * Moves a Live TV folder/category to another category's position.
     * System tabs ("Favoriler", "Tümü", "M3U Listelerim") always remain pinned at the top.
     */
    fun moveLiveTvCategory(
        categories: List<String>,
        fromCategory: String,
        toCategory: String
    ): List<String> {
        if (fromCategory == toCategory) return categories
        if (isSystemLiveTvCategory(fromCategory) || isSystemLiveTvCategory(toCategory)) return categories
        val fromIdx = categories.indexOfFirst { it.equals(fromCategory, ignoreCase = true) }
        val toIdx = categories.indexOfFirst { it.equals(toCategory, ignoreCase = true) }
        if (fromIdx == -1 || toIdx == -1) return categories
        val mutable = categories.toMutableList()
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        return mutable
    }

    /**
     * Moves a real Live TV folder by direction ("UP", "DOWN", "TOP", "BOTTOM") while keeping
     * system tabs ("Favoriler", "Tümü", "M3U Listelerim") permanently pinned at the top.
     */
    fun moveLiveTvFolderByDirection(
        categories: List<String>,
        rawGroupTitle: String,
        direction: String
    ): List<String> {
        if (isSystemLiveTvCategory(rawGroupTitle)) return categories
        val pinned = ArrayList<String>(3)
        if (categories.any { it.equals(LIVE_TV_FAVORITES_CATEGORY, ignoreCase = true) }) {
            pinned.add(LIVE_TV_FAVORITES_CATEGORY)
        }
        if (categories.any { it.equals(LIVE_TV_ALL_CATEGORY, ignoreCase = true) }) {
            pinned.add(LIVE_TV_ALL_CATEGORY)
        }
        if (categories.any { it.equals(LIVE_TV_M3U_CATEGORY, ignoreCase = true) }) {
            pinned.add(LIVE_TV_M3U_CATEGORY)
        }
        val movable = categories.filterNot { isSystemLiveTvCategory(it) }.toMutableList()
        if (movable.size <= 1) return categories

        val targetNorm = normalizeLiveTvOrderCategoryKey(rawGroupTitle)
        val fromIdx = movable.indexOfFirst { it == rawGroupTitle }
            .takeIf { it >= 0 }
            ?: movable.indexOfFirst { it.equals(rawGroupTitle, ignoreCase = true) }
                .takeIf { it >= 0 }
            ?: movable.indexOfFirst { normalizeLiveTvOrderCategoryKey(it) == targetNorm }
        if (fromIdx < 0) return categories

        val toIdx = when (direction.uppercase(java.util.Locale.ROOT)) {
            "UP" -> (fromIdx - 1).coerceAtLeast(0)
            "DOWN" -> (fromIdx + 1).coerceAtMost(movable.lastIndex)
            "TOP" -> 0
            "BOTTOM" -> movable.lastIndex
            else -> return categories
        }
        if (toIdx == fromIdx) return categories
        val moved = movable.removeAt(fromIdx)
        movable.add(toIdx, moved)
        return pinned + movable
    }

    /**
     * Applies saved custom channel ordering in O(N) time (safe for 20,000+ M3U channels)
     * and pins favorited channels to the very top (both globally and within every folder).
     */
    fun applyLiveTvChannelOrder(
        channels: List<LiveTvChannel>,
        categoryOrderMap: Map<String, List<String>>,
        favoriteOrderedKeys: List<String> = emptyList()
    ): List<LiveTvChannel> {
        if (channels.size <= 1) return channels
        if (categoryOrderMap.isEmpty() && favoriteOrderedKeys.isEmpty()) return channels
        var working = channels.toMutableList()

        // 1) Apply per-category orders cleanly inside each category's slots
        for ((catKey, orderedIds) in categoryOrderMap) {
            if (catKey == LIVE_TV_ALL_ORDER_KEY ||
                catKey == LIVE_TV_FAVORITES_ORDER_KEY ||
                orderedIds.isEmpty()
            ) {
                continue
            }
            val indices = ArrayList<Int>()
            val catChannels = ArrayList<LiveTvChannel>()
            for (i in working.indices) {
                if (normalizeLiveTvOrderCategoryKey(working[i].category) == catKey) {
                    indices.add(i)
                    catChannels.add(working[i])
                }
            }
            if (catChannels.size <= 1) continue
            val rank = HashMap<String, Int>(orderedIds.size * 2)
            orderedIds.forEachIndexed { idx, id -> rank.putIfAbsent(id, idx) }
            val reordered = catChannels.withIndex()
                .sortedWith(
                    compareBy<IndexedValue<LiveTvChannel>> { rank[it.value.id] ?: Int.MAX_VALUE }
                        .thenBy { it.index }
                )
                .map { it.value }
            for (k in indices.indices) {
                working[indices[k]] = reordered[k]
            }
        }

        // 2) Apply global ("__all__") order if the user reordered channels while viewing "Tümü"
        val globalOrder = categoryOrderMap[LIVE_TV_ALL_ORDER_KEY]
        if (!globalOrder.isNullOrEmpty()) {
            val rank = HashMap<String, Int>(globalOrder.size * 2)
            globalOrder.forEachIndexed { idx, id -> rank.putIfAbsent(id, idx) }
            working = working.withIndex()
                .sortedWith(
                    compareBy<IndexedValue<LiveTvChannel>> { rank[it.value.id] ?: Int.MAX_VALUE }
                        .thenBy { it.index }
                )
                .map { it.value }
                .toMutableList()
        }

        // 3) Pin all favorited channels directly to the top (both globally and in each folder)
        if (favoriteOrderedKeys.isNotEmpty()) {
            val favKeyRank = HashMap<String, Int>(favoriteOrderedKeys.size * 2)
            favoriteOrderedKeys.forEachIndexed { idx, key ->
                if (key.isNotBlank()) favKeyRank.putIfAbsent(key, idx)
            }
            val savedFavIds = categoryOrderMap[LIVE_TV_FAVORITES_ORDER_KEY].orEmpty()
            val savedFavRank = HashMap<String, Int>(savedFavIds.size * 2)
            savedFavIds.forEachIndexed { idx, id -> savedFavRank.putIfAbsent(id, idx) }

            val favorites = ArrayList<LiveTvChannel>()
            val nonFavorites = ArrayList<LiveTvChannel>(working.size)
            for (ch in working) {
                val key = liveTvFavoriteKey(ch.streamUrl)
                if (key in favKeyRank) {
                    favorites.add(ch)
                } else {
                    nonFavorites.add(ch)
                }
            }
            if (favorites.isNotEmpty()) {
                // Newly favorited channels (not yet in savedFavRank) appear right at the very top
                // ordered by most recently favorited; previously dragged favorites keep their custom order.
                val sortedFavorites = favorites.withIndex()
                    .sortedWith(
                        compareBy<IndexedValue<LiveTvChannel>> {
                            if (savedFavRank.containsKey(it.value.id)) 1 else 0
                        }
                            .thenBy { savedFavRank[it.value.id] ?: Int.MAX_VALUE }
                            .thenBy { favKeyRank[liveTvFavoriteKey(it.value.streamUrl)] ?: Int.MAX_VALUE }
                            .thenBy { it.index }
                    )
                    .map { it.value }
                val merged = ArrayList<LiveTvChannel>(working.size)
                merged.addAll(sortedFavorites)
                merged.addAll(nonFavorites)
                return merged
            }
        }

        return working
    }

    /**
     * Ensures favorite channels are always listed first while strictly preserving the existing
     * Live TV channel sequence (custom drag order + most-recently-favorited order) and deduplicating by id.
     */
    fun orderLiveTvChannelsFavoritesFirst(
        channels: List<LiveTvChannel>,
        favoriteKeySet: Set<String>
    ): List<LiveTvChannel> {
        if (channels.isEmpty()) return emptyList()
        val seenIds = HashSet<String>(channels.size * 2)
        if (favoriteKeySet.isEmpty()) {
            return channels.filter { seenIds.add(it.id) }
        }
        val favorites = ArrayList<LiveTvChannel>()
        val nonFavorites = ArrayList<LiveTvChannel>(channels.size)
        for (ch in channels) {
            if (!seenIds.add(ch.id)) continue
            if (liveTvFavoriteKey(ch.streamUrl) in favoriteKeySet) {
                favorites.add(ch)
            } else {
                nonFavorites.add(ch)
            }
        }
        if (favorites.isEmpty()) return nonFavorites
        val merged = ArrayList<LiveTvChannel>(favorites.size + nonFavorites.size)
        merged.addAll(favorites)
        merged.addAll(nonFavorites)
        return merged
    }

    fun moveLiveTvChannel(
        channels: List<LiveTvChannel>,
        fromChannelId: String,
        toChannelId: String
    ): List<LiveTvChannel> {
        if (fromChannelId == toChannelId) return channels
        val fromIdx = channels.indexOfFirst { it.id == fromChannelId }
        val toIdx = channels.indexOfFirst { it.id == toChannelId }
        if (fromIdx == -1 || toIdx == -1) return channels
        val mutable = channels.toMutableList()
        val moved = mutable.removeAt(fromIdx)
        mutable.add(toIdx, moved)
        return mutable
    }

    private val XTREAM_DIRECT_STREAM_REGEX = Regex(
        """(?i)^https?://[^/\s]+(?::\d+)?/(?:live/|movie/|series/)?[^/?#\s]+/[^/?#\s]+/\d+(?:\.(?:ts|m3u8|mp4|mkv|flv))?(?:\?.*)?$"""
    )

    /**
     * Returns true when a ContentItem (e.g. a Live TV channel saved in Favorites)
     * points directly to a playable stream URL rather than a scrapable HTML detail page.
     */
    fun isDirectLiveOrStreamContentItem(item: ContentItem): Boolean {
        val url = item.detailUrl.trim()
        if (url.isBlank() || url.startsWith("tmdb://", ignoreCase = true)) return false
        if (item.id.startsWith("m3u_", ignoreCase = true) ||
            item.id.startsWith("live_", ignoreCase = true) ||
            item.providerName.equals("Canlı TV", ignoreCase = true)
        ) {
            return true
        }
        val path = url.lowercase(java.util.Locale.ROOT).substringBefore('?').substringBefore('#')
        if (path.endsWith(".m3u8") ||
            path.endsWith(".mp4") ||
            path.endsWith(".ts") ||
            path.endsWith(".mkv") ||
            path.endsWith(".flv") ||
            path.endsWith(".mpd") ||
            path.contains("/live/") ||
            (url.contains("vixolity", ignoreCase = true) && url.contains("/vs/", ignoreCase = true))
        ) {
            return true
        }
        return XTREAM_DIRECT_STREAM_REGEX.matches(url)
    }

    fun resolveGenreName(genreIds: List<Int>?, isMovie: Boolean): String {
        val list = if (isMovie) DEFAULT_MOVIE_GENRES else DEFAULT_SERIES_GENRES
        val firstId = genreIds?.firstOrNull() ?: return if (isMovie) "Film" else "Dizi"
        return list.firstOrNull { it.id == firstId }?.name ?: if (isMovie) "Film" else "Dizi"
    }

    /**
     * Sayısal puanı (örn: 8.34 -> "8.3") poster sol üst köşesinde gösterilmek üzere biçimlendirir.
     */
    fun formatImdbScore(score: Double?): String {
        if (score == null || score.isNaN() || score <= 0.0 || score > 10.0) return ""
        return String.format(java.util.Locale.US, "%.1f", score)
    }

    /**
     * Metin tabanlı IMDb / TMDb puanını (örn: "IMDb 8,4", "7.9/10") temiz "8.4" biçimine çevirir.
     */
    fun sanitizeImdbScoreText(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return ""
        val match = Regex("""(\d{1,2}[.,]\d)""").find(text)?.value?.replace(',', '.')
            ?: Regex("""\b(10|[1-9])\b""").find(text)?.value
            ?: return ""
        val parsed = match.toDoubleOrNull() ?: return ""
        return formatImdbScore(parsed)
    }

    private val MOVIE_GENRE_ALIASES: Map<Int, List<String>> = mapOf(
        28 to listOf("aksiyon", "action"),
        35 to listOf("komedi", "comedy"),
        18 to listOf("dram", "drama"),
        878 to listOf("bilim kurgu", "bilim-kurgu", "bilimkurgu", "sci-fi", "scifi", "science fiction"),
        27 to listOf("korku", "horror"),
        53 to listOf("gerilim", "thriller"),
        16 to listOf("animasyon", "animation", "anime"),
        12 to listOf("macera", "adventure"),
        80 to listOf("suç", "suc", "crime"),
        14 to listOf("fantastik", "fantazi", "fantasy"),
        10749 to listOf("romantik", "romance", "aşk", "ask"),
        99 to listOf("belgesel", "documentary"),
        10751 to listOf("aile", "family")
    )

    private val SERIES_GENRE_ALIASES: Map<Int, List<String>> = mapOf(
        10759 to listOf("aksiyon", "macera", "action", "adventure", "action & adventure"),
        18 to listOf("dram", "drama"),
        35 to listOf("komedi", "comedy"),
        10765 to listOf("bilim kurgu", "bilim-kurgu", "bilimkurgu", "fantazi", "fantastik", "sci-fi", "scifi", "science fiction", "fantasy"),
        80 to listOf("suç", "suc", "crime"),
        9648 to listOf("gizem", "mystery"),
        16 to listOf("animasyon", "animation", "anime"),
        99 to listOf("belgesel", "documentary"),
        10751 to listOf("aile", "family"),
        10768 to listOf("savaş", "savas", "politik", "politika", "war", "politics")
    )

    /**
     * Film/Dizi tür ID'sini hedef medya türü için geçerli TMDB genre ID'sine normalize eder.
     */
    fun normalizeGenreIdForMediaType(genreId: Int, isSeries: Boolean): Int {
        if (genreId <= 0) return 0
        return if (isSeries) {
            when (genreId) {
                28, 12 -> 10759 // Action / Adventure -> Action & Adventure (TV)
                878, 14 -> 10765 // Sci-Fi / Fantasy -> Sci-Fi & Fantasy (TV)
                else -> genreId
            }
        } else {
            when (genreId) {
                10759 -> 28 // Action & Adventure (TV) -> Action (Movie)
                10765 -> 878 // Sci-Fi & Fantasy (TV) -> Sci-Fi (Movie)
                else -> genreId
            }
        }
    }

    /**
     * Türkçe veya İngilizce tür adından karşılık gelen TMDb tür ID'sini çözer.
     */
    fun resolveGenreIdByName(name: String, isSeries: Boolean): Int? {
        val normalized = name.trim().lowercase(java.util.Locale("tr", "TR"))
        if (normalized.isBlank()) return null
        val aliases = if (isSeries) SERIES_GENRE_ALIASES else MOVIE_GENRE_ALIASES
        aliases.entries.firstOrNull { (_, terms) ->
            terms.any { term -> normalized == term || normalized.contains(term) }
        }?.let { return it.key }
        val source = if (isSeries) DEFAULT_SERIES_GENRES else DEFAULT_MOVIE_GENRES
        return source.firstOrNull { genre ->
            genre.id > 0 && genre.name.lowercase(java.util.Locale("tr", "TR")).contains(normalized)
        }?.id
    }

    /**
     * Türkçe veya İngilizce tür adından (veya kategori etiketinden) karşılık gelen TMDb film/dizi tür kimliklerini eşler.
     */
    fun matchGenreIdsFromCategoryText(categoryText: String, isSeries: Boolean): List<Int> {
        val lower = categoryText.lowercase(java.util.Locale("tr", "TR"))
        if (lower.isBlank()) return emptyList()
        val matched = linkedSetOf<Int>()
        val aliases = if (isSeries) SERIES_GENRE_ALIASES else MOVIE_GENRE_ALIASES
        for ((genreId, terms) in aliases) {
            if (terms.any { lower.contains(it) }) {
                matched.add(genreId)
            }
        }
        val source = if (isSeries) DEFAULT_SERIES_GENRES else DEFAULT_MOVIE_GENRES
        for (genre in source) {
            if (genre.id <= 0) continue
            val parts = genre.name.lowercase(java.util.Locale("tr", "TR"))
                .split("&", "/", ",")
                .map { it.trim() }
                .filter { it.length >= 3 }
            if (parts.any { lower.contains(it) }) {
                matched.add(genre.id)
            }
        }
        return matched.toList()
    }
}
