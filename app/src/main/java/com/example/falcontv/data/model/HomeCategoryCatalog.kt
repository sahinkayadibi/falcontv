package com.example.falcontv.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

const val HOME_CATEGORY_CACHE_TTL_MS = 3L * 60L * 60L * 1000L // 3 saat
const val HOME_CATEGORY_MAX_PAGES = 10
const val HOME_FOREIGN_MAX_BACKFILL_PAGES = 3

/**
 * Ana Sayfa'daki 14 kategorilik keşif satırı tanımları (tam istenen sırayla).
 */
enum class HomeCategoryType(
    val id: String,
    val title: String,
    val isSeries: Boolean = false,
    val isMixed: Boolean = false,
    val isPersonalized: Boolean = false,
    val isDomestic: Boolean = false,
    val isForeign: Boolean = false,
    val isPlatformPopular: Boolean = false,
    val isNewRelease: Boolean = false,
    val minVoteCount: Int = 0,
    val newReleaseWindowMonths: Int = 9
) {
    TOP_10_TR(
        id = "top_10_tr",
        title = "Türkiye'de İlk 10",
        isSeries = false,
        isDomestic = true,
        isPlatformPopular = true,
        minVoteCount = 3
    ),
    NEW_RELEASES(
        id = "new_releases",
        title = "Yeni Eklenenler",
        isMixed = true,
        isNewRelease = true,
        minVoteCount = 2,
        newReleaseWindowMonths = 3 // ~90 days
    ),
    FOR_YOU_SERIES(
        id = "for_you_series",
        title = "Bana Özel Diziler",
        isSeries = true,
        isPersonalized = true
    ),
    FOR_YOU_MOVIES(
        id = "for_you_movies",
        title = "Bana Özel Filmler",
        isSeries = false,
        isPersonalized = true
    ),
    POPULAR_TR_ALL(
        id = "popular_tr_all",
        title = "Popüler Yerli Yapımlar",
        isMixed = true,
        isDomestic = true,
        minVoteCount = 10
    ),
    POPULAR_FOREIGN_ALL(
        id = "popular_foreign_all",
        title = "Popüler Yabancı Yapımlar",
        isMixed = true,
        isForeign = true,
        minVoteCount = 50 // Will be overridden or used as base
    ),
    HIGH_RATED_8_PLUS(
        id = "high_rated_8_plus",
        title = "IMDb 8.0+ Seçkisi",
        isMixed = true,
        minVoteCount = 500 // Will be overridden internally for tv/movie
    ),
    KIDS_ANIMATION_MOVIES(
        id = "kids_animation_movies",
        title = "Çocuk Animasyon Filmleri",
        isSeries = false
    ),
    KIDS_ANIMATION_SERIES(
        id = "kids_animation_series",
        title = "Çizgi Filmler & Çocuk Dizileri",
        isSeries = true
    ),
    SCI_FI_FANTASY(
        id = "sci_fi_fantasy",
        title = "Bilim Kurgu & Fantastik",
        isMixed = true,
        minVoteCount = 100
    ),
    ACTION_ADVENTURE(
        id = "action_adventure",
        title = "Aksiyon & Macera",
        isMixed = true,
        minVoteCount = 100
    ),
    CRIME_MYSTERY(
        id = "crime_mystery",
        title = "Suç & Gizem",
        isMixed = true,
        minVoteCount = 100
    ),
    COMEDY(
        id = "comedy",
        title = "Komedi",
        isMixed = true,
        minVoteCount = 100
    ),
    ROMANCE(
        id = "romance",
        title = "Romantik",
        isMixed = true,
        minVoteCount = 100
    ),
    DOCUMENTARY(
        id = "documentary",
        title = "Belgesel",
        isMixed = true,
        minVoteCount = 50
    );

    companion object {
        val ORDERED_LIST: List<HomeCategoryType> = entries.toList()
    }
}

/**
 * Tek bir Ana Sayfa kategori satırının sayfalama ve önbellek durumu.
 */
data class HomeCategoryRowState(
    val category: HomeCategoryType,
    val items: List<ContentItem> = emptyList(),
    val nextPageToLoad: Int = 1,
    val totalPages: Int = HOME_CATEGORY_MAX_PAGES,
    val isLoadingInitial: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasLoadedInitial: Boolean = false,
    val hasMore: Boolean = true,
    val loadedAtMs: Long = 0L,
    val errorMessage: String? = null
) {
    fun isCacheFresh(nowMs: Long = System.currentTimeMillis()): Boolean {
        return hasLoadedInitial && items.isNotEmpty() && (nowMs - loadedAtMs) < HOME_CATEGORY_CACHE_TTL_MS
    }
}

object HomeCategoryDateHelper {
    private fun formatter(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayIso(): String = formatter().format(Date())

    fun monthsAgoIso(months: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -months.coerceIn(1, 24))
        return formatter().format(cal.time)
    }
}
