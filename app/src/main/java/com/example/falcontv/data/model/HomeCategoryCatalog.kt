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
    val isSeries: Boolean,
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
    POPULAR_TR_SERIES(
        id = "popular_tr_series",
        title = "Popüler Yerli Diziler",
        isSeries = true,
        isDomestic = true,
        minVoteCount = 5
    ),
    PLATFORM_TR_SERIES(
        id = "platform_tr_series",
        title = "Platformlarda Popüler Yerli Diziler",
        isSeries = true,
        isDomestic = true,
        isPlatformPopular = true,
        minVoteCount = 3
    ),
    POPULAR_FOREIGN_SERIES(
        id = "popular_foreign_series",
        title = "Popüler Yabancı Diziler",
        isSeries = true,
        isForeign = true,
        minVoteCount = 50
    ),
    PLATFORM_FOREIGN_SERIES(
        id = "platform_foreign_series",
        title = "Platformlarda Popüler Yabancı Diziler",
        isSeries = true,
        isForeign = true,
        isPlatformPopular = true,
        minVoteCount = 30
    ),
    NEW_TR_SERIES(
        id = "new_tr_series",
        title = "Yeni Yerli Diziler",
        isSeries = true,
        isDomestic = true,
        isNewRelease = true,
        minVoteCount = 2,
        newReleaseWindowMonths = 10
    ),
    NEW_TR_MOVIES(
        id = "new_tr_movies",
        title = "Yeni Yerli Filmler",
        isSeries = false,
        isDomestic = true,
        isNewRelease = true,
        minVoteCount = 2,
        newReleaseWindowMonths = 10
    ),
    POPULAR_TR_MOVIES(
        id = "popular_tr_movies",
        title = "Popüler Yerli Filmler",
        isSeries = false,
        isDomestic = true,
        minVoteCount = 10
    ),
    PLATFORM_TR_MOVIES(
        id = "platform_tr_movies",
        title = "Platformlarda Popüler Yerli Filmler",
        isSeries = false,
        isDomestic = true,
        isPlatformPopular = true,
        minVoteCount = 5
    ),
    NEW_FOREIGN_SERIES(
        id = "new_foreign_series",
        title = "Yeni Yabancı Diziler",
        isSeries = true,
        isForeign = true,
        isNewRelease = true,
        minVoteCount = 15,
        newReleaseWindowMonths = 9
    ),
    NEW_FOREIGN_MOVIES(
        id = "new_foreign_movies",
        title = "Yeni Yabancı Filmler",
        isSeries = false,
        isForeign = true,
        isNewRelease = true,
        minVoteCount = 25,
        newReleaseWindowMonths = 9
    ),
    POPULAR_FOREIGN_MOVIES(
        id = "popular_foreign_movies",
        title = "Popüler Yabancı Filmler",
        isSeries = false,
        isForeign = true,
        minVoteCount = 100
    ),
    PLATFORM_FOREIGN_MOVIES(
        id = "platform_foreign_movies",
        title = "Platformlarda Popüler Yabancı Filmler",
        isSeries = false,
        isForeign = true,
        isPlatformPopular = true,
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
