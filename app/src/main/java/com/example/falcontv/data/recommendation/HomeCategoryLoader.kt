package com.example.falcontv.data.recommendation

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DismissedItem
import com.example.falcontv.data.model.HOME_CATEGORY_CACHE_TTL_MS
import com.example.falcontv.data.model.HOME_CATEGORY_MAX_PAGES
import com.example.falcontv.data.model.HOME_FOREIGN_MAX_BACKFILL_PAGES
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.HomeCategoryDateHelper
import com.example.falcontv.data.model.HomeCategoryType
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.tmdb.TmdbClient
import com.example.falcontv.data.tmdb.TmdbMovie
import com.example.falcontv.data.tmdb.TmdbTvShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class HomeCategoryPageFetchResult(
    val items: List<ContentItem>,
    val nextPageToLoad: Int,
    val totalPages: Int,
    val hasMore: Boolean,
    val errorMessage: String? = null
)

/**
 * Ana Sayfa 14 kategorisinin TMDB Discover + cihaz içi "Bana Özel" yükleme motoru.
 * - Tüm SharedPreferences / Gson okumaları Dispatchers.IO üzerinde çalışır.
 * - Eşzamanlı ağ istekleri Semaphore(3) ile sınırlandırılır (Fire TV Stick uyumlu).
 * - Tohum zenginleştirme ve TMDB recommendations en fazla 2-3 içerikle sınırlandırılıp bellekte önbelleklenir.
 */
class HomeCategoryLoader(
    private val tmdbClient: TmdbClient,
    private val repository: MediaRepository
) {
    private val networkSemaphore = Semaphore(3)

    private data class CachedSeedRecs(
        val loadedAtMs: Long,
        val candidates: List<RecommendationCandidate>
    )

    private val seedEnrichmentCache = ConcurrentHashMap<String, SeedEnrichment>()
    private val seedRecommendationsCache = ConcurrentHashMap<String, CachedSeedRecs>()
    private val relaxedVoteThresholdCategories = ConcurrentHashMap.newKeySet<HomeCategoryType>()
    
    private val asianCyrillicRegex = Regex("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}\\p{IsCyrillic}]")

    private fun resolveLatinTitleOrNull(primary: String, fallback: String?): String? {
        val cleanPrimary = primary.trim()
        if (cleanPrimary.isNotBlank() && !asianCyrillicRegex.containsMatchIn(cleanPrimary)) {
            return cleanPrimary
        }
        val cleanFallback = fallback?.trim().orEmpty()
        if (cleanFallback.isNotBlank() && !asianCyrillicRegex.containsMatchIn(cleanFallback)) {
            return cleanFallback
        }
        return null
    }

    fun clearTransientRecommendationCache() {
        // Seed enrichments (genre/cast/language/season) rarely change; keep them bounded
        if (seedEnrichmentCache.size > 48) {
            seedEnrichmentCache.clear()
        }
        val now = System.currentTimeMillis()
        seedRecommendationsCache.entries.removeIf { (_, v) ->
            (now - v.loadedAtMs) > HOME_CATEGORY_CACHE_TTL_MS
        }
    }

    suspend fun fetchCategoryPage(
        category: HomeCategoryType,
        startPage: Int,
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult {
        val raw = if (category == HomeCategoryType.TOP_10_TR) {
            fetchTop10TrPage(existingIds)
        } else if (category == HomeCategoryType.KIDS_ANIMATION_SERIES) {
            fetchKidsAnimationSeriesPage(category, startPage, existingIds)
        } else if (category.isPersonalized) {
            fetchPersonalizedPage(category, startPage, existingIds)
        } else if (category.isMixed) {
            fetchMixedDiscoverPage(category, startPage, existingIds)
        } else {
            fetchStandardDiscoverPage(category, startPage, existingIds)
        }
        return if (tmdbClient.isKidsMode) {
            raw.copy(items = KidsContentFilter.filterItems(raw.items, isKidsMode = true))
        } else {
            raw
        }
    }

    private suspend fun fetchStandardDiscoverPage(
        category: HomeCategoryType,
        startPage: Int,
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult = withContext(Dispatchers.IO) {
        if (startPage > HOME_CATEGORY_MAX_PAGES) {
            return@withContext HomeCategoryPageFetchResult(
                items = emptyList(),
                nextPageToLoad = startPage,
                totalPages = HOME_CATEGORY_MAX_PAGES,
                hasMore = false
            )
        }

        val (hiddenItems, dismissedItems) = readFilterListsIo()
        val dismissedKeys = dismissedItems.mapNotNull {
            WatchProgressHelper.extractContentKey(it.detailUrl).takeIf { k -> k.isNotBlank() }
        }.toSet()

        val today = if (category.isNewRelease) HomeCategoryDateHelper.todayIso() else null
        val fromDate = if (category.isNewRelease) HomeCategoryDateHelper.monthsAgoIso(category.newReleaseWindowMonths) else null
        val origLang = if (category.isDomestic) "tr" else null
        val watchRegion = if (category.isPlatformPopular) "TR" else null
        val monetization = if (category.isPlatformPopular) "flatrate" else null
        val useRelaxedVote = category in relaxedVoteThresholdCategories
        val voteCountGte = if (useRelaxedVote) null else category.minVoteCount.takeIf { it > 0 }

        val withGenres = mutableListOf<Int>()
        val withoutGenres = mutableListOf<Int>()
        var requireAllGenres = false
        
        when (category) {
            HomeCategoryType.KIDS_ANIMATION_MOVIES -> {
                withGenres.addAll(listOf(16, 10751))
                requireAllGenres = true
                withoutGenres.addAll(listOf(27, 53, 80, 10752))
            }
            else -> {}
        }

        val collected = ArrayList<ContentItem>(24)
        val seenIds = HashSet<String>(existingIds.size + 32).apply { addAll(existingIds) }
        val maxPagesToScan = if (category.isForeign) HOME_FOREIGN_MAX_BACKFILL_PAGES else 1
        val targetMinItems = if (category.isForeign) 12 else 1

        var currentPage = startPage
        var pagesScanned = 0
        var effectiveTotalPages = HOME_CATEGORY_MAX_PAGES
        var lastError: String? = null

        while (pagesScanned < maxPagesToScan && currentPage <= effectiveTotalPages && currentPage <= HOME_CATEGORY_MAX_PAGES) {
            pagesScanned++
            if (category.isSeries) {
                val res = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(
                        genreIds = withGenres,
                        requireAllGenres = requireAllGenres,
                        withoutGenres = withoutGenres,
                        watchRegion = watchRegion,
                        withWatchMonetizationTypes = monetization,
                        withOriginalLanguage = origLang,
                        firstAirDateGte = fromDate,
                        firstAirDateLte = today,
                        voteCountGte = voteCountGte,
                        page = currentPage,
                        sortBy = "popularity.desc"
                    )
                }
                val pageData = res.getOrNull()
                if (pageData == null) {
                    lastError = res.exceptionOrNull()?.message
                    break
                }
                effectiveTotalPages = minOf(pageData.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                var rawResults = pageData.results

                // Yerli yeni/platform kategorilerinde vote_count eşiği ilk sayfada çok dar gelirse gevşet
                if (currentPage == 1 && category.isDomestic && voteCountGte != null && rawResults.size < 8) {
                    val relaxedRes = networkSemaphore.withPermit {
                        tmdbClient.discoverTvShowsPage(
                            genreIds = withGenres,
                            requireAllGenres = requireAllGenres,
                            withoutGenres = withoutGenres,
                            watchRegion = watchRegion,
                            withWatchMonetizationTypes = monetization,
                            withOriginalLanguage = origLang,
                            firstAirDateGte = fromDate,
                            firstAirDateLte = today,
                            voteCountGte = null,
                            page = 1,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (relaxedRes != null && relaxedRes.results.size > rawResults.size) {
                        relaxedVoteThresholdCategories.add(category)
                        effectiveTotalPages = minOf(relaxedRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        rawResults = relaxedRes.results
                    }
                }

                for (tv in rawResults) {
                    if (tv.name.isBlank() || tv.posterPath.isNullOrBlank()) continue
                    if (category.isForeign && isTurkishTv(tv)) continue
                    val item = tv.toHomeContentItem()
                    if (!seenIds.add(item.id)) continue
                    val contentKey = WatchProgressHelper.extractContentKey(item.detailUrl)
                    if (contentKey in dismissedKeys) continue
                    if (HiddenContentHelper.isHidden(item, hiddenItems)) continue
                    collected.add(item)
                }
            } else {
                val res = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(
                        genreIds = withGenres,
                        requireAllGenres = requireAllGenres,
                        withoutGenres = withoutGenres,
                        watchRegion = watchRegion,
                        withWatchMonetizationTypes = monetization,
                        withOriginalLanguage = origLang,
                        primaryReleaseDateGte = fromDate,
                        primaryReleaseDateLte = today,
                        voteCountGte = voteCountGte,
                        page = currentPage,
                        sortBy = "popularity.desc"
                    )
                }
                val pageData = res.getOrNull()
                if (pageData == null) {
                    lastError = res.exceptionOrNull()?.message
                    break
                }
                effectiveTotalPages = minOf(pageData.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                var rawResults = pageData.results

                if (currentPage == 1 && category.isDomestic && voteCountGte != null && rawResults.size < 8) {
                    val relaxedRes = networkSemaphore.withPermit {
                        tmdbClient.discoverMoviesPage(
                            genreIds = withGenres,
                            requireAllGenres = requireAllGenres,
                            withoutGenres = withoutGenres,
                            watchRegion = watchRegion,
                            withWatchMonetizationTypes = monetization,
                            withOriginalLanguage = origLang,
                            primaryReleaseDateGte = fromDate,
                            primaryReleaseDateLte = today,
                            voteCountGte = null,
                            page = 1,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (relaxedRes != null && relaxedRes.results.size > rawResults.size) {
                        relaxedVoteThresholdCategories.add(category)
                        effectiveTotalPages = minOf(relaxedRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        rawResults = relaxedRes.results
                    }
                }

                for (movie in rawResults) {
                    if (movie.title.isBlank() || movie.posterPath.isNullOrBlank()) continue
                    if (category.isForeign && isTurkishMovie(movie)) continue
                    val item = movie.toHomeContentItem()
                    if (!seenIds.add(item.id)) continue
                    val contentKey = WatchProgressHelper.extractContentKey(item.detailUrl)
                    if (contentKey in dismissedKeys) continue
                    if (HiddenContentHelper.isHidden(item, hiddenItems)) continue
                    collected.add(item)
                }
            }

            currentPage++
            if (collected.size >= targetMinItems) break
        }

        val hasMore = currentPage <= effectiveTotalPages &&
            currentPage <= HOME_CATEGORY_MAX_PAGES &&
            (collected.isNotEmpty() || (category.isForeign && pagesScanned >= maxPagesToScan))

        HomeCategoryPageFetchResult(
            items = collected,
            nextPageToLoad = currentPage,
            totalPages = effectiveTotalPages,
            hasMore = hasMore,
            errorMessage = if (collected.isEmpty()) lastError else null
        )
    }
    
    private suspend fun fetchMixedDiscoverPage(
        category: HomeCategoryType,
        startPage: Int,
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult = withContext(Dispatchers.IO) {
        if (startPage > HOME_CATEGORY_MAX_PAGES) {
            return@withContext HomeCategoryPageFetchResult(emptyList(), startPage, HOME_CATEGORY_MAX_PAGES, false)
        }
        val (hiddenItems, dismissedItems) = readFilterListsIo()
        val dismissedKeys = dismissedItems.mapNotNull { WatchProgressHelper.extractContentKey(it.detailUrl) }.toSet()
        val seenIds = HashSet<String>().apply { addAll(existingIds) }
        
        var currentPage = startPage
        var effectiveTotalPages = HOME_CATEGORY_MAX_PAGES
        val collected = mutableListOf<ContentItem>()
        var lastError: String? = null
        val targetMinItems = 12
        
        val today = if (category.isNewRelease) HomeCategoryDateHelper.todayIso() else null
        val fromDate = if (category.isNewRelease) HomeCategoryDateHelper.monthsAgoIso(category.newReleaseWindowMonths) else null
        
        val isPopTR = category == HomeCategoryType.POPULAR_TR_ALL
        val isPopForeign = category == HomeCategoryType.POPULAR_FOREIGN_ALL
        val isHighRated = category == HomeCategoryType.HIGH_RATED_8_PLUS
        
        var pagesScanned = 0
        val maxPagesToScan = 4

        while (collected.size < targetMinItems && pagesScanned < maxPagesToScan && currentPage <= effectiveTotalPages && currentPage <= HOME_CATEGORY_MAX_PAGES) {
            pagesScanned++
            var mRawResults: List<com.example.falcontv.data.tmdb.TmdbMovie> = emptyList()
            var tRawResults: List<com.example.falcontv.data.tmdb.TmdbTvShow> = emptyList()
            var mSuccess = false
            var tSuccess = false

            if (isPopTR) {
                val mCall = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(withOriginCountry = "TR", voteCountGte = 10, page = currentPage, sortBy = "popularity.desc")
                }
                val tCall = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(withOriginCountry = "TR", voteCountGte = 10, page = currentPage, sortBy = "popularity.desc")
                }
                val mRes = mCall.getOrNull()
                val tRes = tCall.getOrNull()
                mSuccess = mRes != null
                tSuccess = tRes != null
                if (!mSuccess && !tSuccess) {
                    lastError = mCall.exceptionOrNull()?.message ?: tCall.exceptionOrNull()?.message
                    break
                }
                if (mRes != null) mRawResults = mRes.results
                if (tRes != null) tRawResults = tRes.results
                effectiveTotalPages = minOf((mRes?.totalPages ?: 1).coerceAtLeast(tRes?.totalPages ?: 1), HOME_CATEGORY_MAX_PAGES)
                
            } else if (isHighRated) {
                val mCall = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(voteAverageGte = 8.0, voteCountGte = 500, page = currentPage, sortBy = "vote_average.desc")
                }
                val tCall = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(voteAverageGte = 8.0, voteCountGte = 300, page = currentPage, sortBy = "vote_average.desc")
                }
                val mRes = mCall.getOrNull()
                val tRes = tCall.getOrNull()
                mSuccess = mRes != null
                tSuccess = tRes != null
                if (!mSuccess && !tSuccess) {
                    lastError = mCall.exceptionOrNull()?.message ?: tCall.exceptionOrNull()?.message
                    break
                }
                if (mRes != null) mRawResults = mRes.results
                if (tRes != null) tRawResults = tRes.results
                effectiveTotalPages = minOf((mRes?.totalPages ?: 1).coerceAtLeast(tRes?.totalPages ?: 1), HOME_CATEGORY_MAX_PAGES)
                
            } else if (isPopForeign) {
                val mCall = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(watchRegion = "TR", withWatchMonetizationTypes = "flatrate|free", voteCountGte = 50, page = currentPage, sortBy = "popularity.desc")
                }
                val tCall = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(watchRegion = "TR", withWatchMonetizationTypes = "flatrate|free", voteCountGte = 30, page = currentPage, sortBy = "popularity.desc")
                }
                var mRes = mCall.getOrNull()
                var tRes = tCall.getOrNull()
                
                if (currentPage == 1 && ((mRes?.results?.size ?: 0) + (tRes?.results?.size ?: 0) < 12)) {
                    mRes = networkSemaphore.withPermit {
                        tmdbClient.discoverMoviesPage(watchRegion = "TR", voteCountGte = null, page = currentPage, sortBy = "popularity.desc")
                    }.getOrNull() ?: mRes
                    tRes = networkSemaphore.withPermit {
                        tmdbClient.discoverTvShowsPage(watchRegion = "TR", voteCountGte = null, page = currentPage, sortBy = "popularity.desc")
                    }.getOrNull() ?: tRes
                }
                mSuccess = mRes != null
                tSuccess = tRes != null
                if (!mSuccess && !tSuccess) {
                    lastError = mCall.exceptionOrNull()?.message ?: tCall.exceptionOrNull()?.message
                    break
                }
                if (mRes != null) mRawResults = mRes.results
                if (tRes != null) tRawResults = tRes.results
                effectiveTotalPages = minOf((mRes?.totalPages ?: 1).coerceAtLeast(tRes?.totalPages ?: 1), HOME_CATEGORY_MAX_PAGES)
                
            } else if (category in listOf(HomeCategoryType.SCI_FI_FANTASY, HomeCategoryType.ACTION_ADVENTURE, HomeCategoryType.CRIME_MYSTERY, HomeCategoryType.COMEDY, HomeCategoryType.ROMANCE, HomeCategoryType.DOCUMENTARY)) {
                val withGenresM = mutableListOf<Int>()
                val withGenresT = mutableListOf<Int>()
                when (category) {
                    HomeCategoryType.SCI_FI_FANTASY -> { withGenresM.addAll(listOf(878, 14)); withGenresT.add(10765) }
                    HomeCategoryType.ACTION_ADVENTURE -> { withGenresM.addAll(listOf(28, 12)); withGenresT.add(10759) }
                    HomeCategoryType.CRIME_MYSTERY -> { withGenresM.addAll(listOf(80, 9648)); withGenresT.addAll(listOf(80, 9648)) }
                    HomeCategoryType.COMEDY -> { withGenresM.add(35); withGenresT.add(35) }
                    HomeCategoryType.ROMANCE -> { withGenresM.add(10749); withGenresT.add(10749) } // TV may not have 10749, but TMDB discovers anyway
                    HomeCategoryType.DOCUMENTARY -> { withGenresM.add(99); withGenresT.add(99) }
                    else -> {}
                }
                val mCall = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(genreIds = withGenresM, voteCountGte = category.minVoteCount, page = currentPage, sortBy = "popularity.desc")
                }
                val tCall = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(genreIds = withGenresT, voteCountGte = category.minVoteCount, page = currentPage, sortBy = "popularity.desc")
                }
                val mRes = mCall.getOrNull()
                val tRes = tCall.getOrNull()
                mSuccess = mRes != null
                tSuccess = tRes != null
                if (!mSuccess && !tSuccess) {
                    lastError = mCall.exceptionOrNull()?.message ?: tCall.exceptionOrNull()?.message
                    break
                }
                if (mRes != null) mRawResults = mRes.results
                if (tRes != null) tRawResults = tRes.results
                effectiveTotalPages = minOf((mRes?.totalPages ?: 1).coerceAtLeast(tRes?.totalPages ?: 1), HOME_CATEGORY_MAX_PAGES)
                
            } else if (category.isNewRelease) {
                val mCall = networkSemaphore.withPermit {
                    tmdbClient.discoverMoviesPage(primaryReleaseDateGte = fromDate, primaryReleaseDateLte = today, voteCountGte = 2, page = currentPage, sortBy = "popularity.desc")
                }
                val tCall = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(firstAirDateGte = fromDate, firstAirDateLte = today, voteCountGte = 2, page = currentPage, sortBy = "popularity.desc")
                }
                var mRes = mCall.getOrNull()
                var tRes = tCall.getOrNull()
                
                if (currentPage == 1 && ((mRes?.results?.size ?: 0) + (tRes?.results?.size ?: 0) < 10)) {
                    val extendedFrom = HomeCategoryDateHelper.monthsAgoIso(6)
                    mRes = networkSemaphore.withPermit {
                        tmdbClient.discoverMoviesPage(primaryReleaseDateGte = extendedFrom, primaryReleaseDateLte = today, voteCountGte = 2, page = currentPage, sortBy = "popularity.desc")
                    }.getOrNull() ?: mRes
                    tRes = networkSemaphore.withPermit {
                        tmdbClient.discoverTvShowsPage(firstAirDateGte = extendedFrom, firstAirDateLte = today, voteCountGte = 2, page = currentPage, sortBy = "popularity.desc")
                    }.getOrNull() ?: tRes
                }
                mSuccess = mRes != null
                tSuccess = tRes != null
                if (!mSuccess && !tSuccess) {
                    lastError = mCall.exceptionOrNull()?.message ?: tCall.exceptionOrNull()?.message
                    break
                }
                if (mRes != null) mRawResults = mRes.results
                if (tRes != null) tRawResults = tRes.results
                effectiveTotalPages = minOf((mRes?.totalPages ?: 1).coerceAtLeast(tRes?.totalPages ?: 1), HOME_CATEGORY_MAX_PAGES)
            }
            
            // Clean up pop foreign TR content
            if (isPopForeign) {
                mRawResults = mRawResults.filter { m ->
                    m.originalLanguage != "tr" && m.originCountry?.contains("TR") != true
                }
                tRawResults = tRawResults.filter { t ->
                    t.originalLanguage != "tr" && t.originCountry?.contains("TR") != true
                }
            }
            
            // Mix them 1 by 1 (filter out untranslated non-Latin titles or fall back to Latin original title)
            val maxLen = maxOf(mRawResults.size, tRawResults.size)
            for (i in 0 until maxLen) {
                if (i < mRawResults.size) {
                    val m = mRawResults[i]
                    val displayTitle = resolveLatinTitleOrNull(m.title, m.originalTitle)
                    if (displayTitle != null && !m.posterPath.isNullOrBlank()) {
                        val item = m.toHomeContentItem(overrideTitle = displayTitle)
                        if (seenIds.add(item.id) && WatchProgressHelper.extractContentKey(item.detailUrl) !in dismissedKeys && !HiddenContentHelper.isHidden(item, hiddenItems)) {
                            collected.add(item)
                        }
                    }
                }
                if (i < tRawResults.size) {
                    val t = tRawResults[i]
                    val displayName = resolveLatinTitleOrNull(t.name, t.originalName)
                    if (displayName != null && !t.posterPath.isNullOrBlank()) {
                        val item = t.toHomeContentItem(overrideTitle = displayName)
                        if (seenIds.add(item.id) && WatchProgressHelper.extractContentKey(item.detailUrl) !in dismissedKeys && !HiddenContentHelper.isHidden(item, hiddenItems)) {
                            collected.add(item)
                        }
                    }
                }
            }
            
            currentPage++
        }
        
        val hasMore = currentPage <= effectiveTotalPages && currentPage <= HOME_CATEGORY_MAX_PAGES && collected.isNotEmpty()
        
        if (isPopForeign) {
            android.util.Log.d("ForeignRow", "final=${collected.size} ilk5=${collected.take(5).joinToString { it.title }}")
        }

        HomeCategoryPageFetchResult(
            items = collected,
            nextPageToLoad = currentPage,
            totalPages = effectiveTotalPages,
            hasMore = hasMore,
            errorMessage = if (collected.isEmpty()) lastError else null
        )
    }

    private suspend fun fetchKidsAnimationSeriesPage(
        category: HomeCategoryType,
        startPage: Int,
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult = withContext(Dispatchers.IO) {
        val (hiddenItems, dismissedItems) = readFilterListsIo()
        val dismissedKeys = dismissedItems.mapNotNull { WatchProgressHelper.extractContentKey(it.detailUrl) }.toSet()
        val seenIds = HashSet<String>().apply { addAll(existingIds) }

        var currentPage = startPage
        var effectiveTotalPages = HOME_CATEGORY_MAX_PAGES
        val collected = mutableListOf<ContentItem>()
        var lastError: String? = null
        
        while (collected.size < 12 && currentPage <= effectiveTotalPages && currentPage <= HOME_CATEGORY_MAX_PAGES) {
            val localRes = networkSemaphore.withPermit {
                tmdbClient.discoverTvShowsPage(
                    genreIds = listOf(16, 10762),
                    requireAllGenres = true,
                    withoutGenres = listOf(80, 9648, 10768),
                    withOriginCountry = "TR",
                    page = currentPage,
                    sortBy = "popularity.desc"
                )
            }.getOrNull()
            
            var globalRes = networkSemaphore.withPermit {
                tmdbClient.discoverTvShowsPage(
                    genreIds = listOf(16, 10762),
                    requireAllGenres = true,
                    withoutGenres = listOf(80, 9648, 10768),
                    watchRegion = "TR",
                    withWatchMonetizationTypes = "flatrate|free",
                    voteCountGte = 20,
                    page = currentPage,
                    sortBy = "popularity.desc"
                )
            }.getOrNull()
            
            if (currentPage == 1 && (globalRes == null || globalRes.results.size < 8)) {
                globalRes = networkSemaphore.withPermit {
                    tmdbClient.discoverTvShowsPage(
                        genreIds = listOf(16, 10762),
                        requireAllGenres = true,
                        withoutGenres = listOf(80, 9648, 10768),
                        watchRegion = "TR",
                        withWatchMonetizationTypes = "flatrate|free",
                        voteCountGte = null,
                        page = currentPage,
                        sortBy = "popularity.desc"
                    )
                }.getOrNull()
            }

            if (localRes == null && globalRes == null) {
                if (currentPage == startPage) lastError = "Failed to load kids series"
                break
            }
            
            val maxPages = maxOf(localRes?.totalPages ?: 1, globalRes?.totalPages ?: 1)
            effectiveTotalPages = minOf(maxPages, HOME_CATEGORY_MAX_PAGES)
            
            val rawTrList = localRes?.results ?: emptyList()
            val rawGlobalList = globalRes?.results ?: emptyList()
            val raw = rawTrList.size + rawGlobalList.size
            val trList = rawTrList.filter { tv -> 16 in tv.genreIds.orEmpty() }
            val globalList = rawGlobalList.filter { tv -> 16 in tv.genreIds.orEmpty() }
            val filtered = trList.size + globalList.size
            android.util.Log.d("KidsSeriesFilter", "önce=$raw sonra=$filtered")

            val allCandidates = mutableListOf<com.example.falcontv.data.tmdb.TmdbTvShow>()
            
            fun processList(list: List<com.example.falcontv.data.tmdb.TmdbTvShow>, isLocal: Boolean) {
                for (tv in list) {
                    if (tv.name.isBlank() || tv.posterPath.isNullOrBlank()) continue
                    if (!isLocal && asianCyrillicRegex.containsMatchIn(tv.name)) continue
                    if (!isLocal && isTurkishTv(tv)) continue
                    allCandidates.add(tv)
                }
            }
            
            processList(trList, true)
            processList(globalList, false)

            val (withOverview, noOverview) = allCandidates.partition { !it.overview.isNullOrBlank() }
            val prioritizedCandidates = if (withOverview.size >= 10) withOverview else (withOverview + noOverview)

            val deduplicated = mutableMapOf<String, com.example.falcontv.data.tmdb.TmdbTvShow>()
            for (tv in prioritizedCandidates) {
                val normTitle = tv.name.trim().lowercase(java.util.Locale("tr", "TR"))
                val existing = deduplicated[normTitle]
                if (existing == null) {
                    deduplicated[normTitle] = tv
                } else {
                    val tvYear = tv.firstAirDate?.take(4)?.toIntOrNull() ?: 0
                    val existingYear = existing.firstAirDate?.take(4)?.toIntOrNull() ?: 0
                    if (tvYear > existingYear || (tvYear == existingYear && tv.voteAverage > existing.voteAverage)) {
                        deduplicated[normTitle] = tv
                    }
                }
            }

            val finalLocal = deduplicated.values.filter { tv -> trList.any { it.id == tv.id } }
            val finalGlobal = deduplicated.values.filter { tv -> globalList.any { it.id == tv.id } }
            
            val mergedCandidates = mutableListOf<com.example.falcontv.data.tmdb.TmdbTvShow>()
            var l = 0
            var g = 0
            while (l < finalLocal.size || g < finalGlobal.size) {
                if (l < finalLocal.size) mergedCandidates.add(finalLocal[l++])
                if (g < finalGlobal.size) mergedCandidates.add(finalGlobal[g++])
            }
            
            android.util.Log.d("KidsRow", "yerli=${finalLocal.size} globalTR=${finalGlobal.size} final=${mergedCandidates.size} ilk5=${mergedCandidates.take(5).joinToString { it.name }}")

            for (tv in mergedCandidates) {
                val item = tv.toHomeContentItem()
                if (!seenIds.add(item.id)) continue
                val contentKey = WatchProgressHelper.extractContentKey(item.detailUrl)
                if (contentKey in dismissedKeys) continue
                if (HiddenContentHelper.isHidden(item, hiddenItems)) continue
                collected.add(item)
            }
            
            currentPage++
        }
        
        HomeCategoryPageFetchResult(
            items = collected,
            nextPageToLoad = currentPage,
            totalPages = effectiveTotalPages,
            hasMore = currentPage <= effectiveTotalPages && currentPage <= HOME_CATEGORY_MAX_PAGES,
            errorMessage = if (collected.isEmpty()) lastError else null
        )
    }

    private suspend fun fetchTop10TrPage(
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult = withContext(Dispatchers.IO) {
        val (hiddenItems, dismissedItems) = readFilterListsIo()
        val dismissedKeys = dismissedItems.mapNotNull {
            WatchProgressHelper.extractContentKey(it.detailUrl).takeIf { k -> k.isNotBlank() }
        }.toSet()

        val moviesDeferred = async {
            networkSemaphore.withPermit {
                tmdbClient.discoverMoviesPage(
                    watchRegion = "TR",
                    withWatchMonetizationTypes = "flatrate",
                    sortBy = "popularity.desc",
                    page = 1
                )
            }
        }
        val tvDeferred = async {
            networkSemaphore.withPermit {
                tmdbClient.discoverTvShowsPage(
                    watchRegion = "TR",
                    withWatchMonetizationTypes = "flatrate",
                    sortBy = "popularity.desc",
                    page = 1
                )
            }
        }

        val mList = moviesDeferred.await().getOrNull()?.results.orEmpty()
            .filter { it.title.isNotBlank() && !it.posterPath.isNullOrBlank() }
            .map { it.toHomeContentItem() }
        val tvList = tvDeferred.await().getOrNull()?.results.orEmpty()
            .filter { it.name.isNotBlank() && !it.posterPath.isNullOrBlank() }
            .map { it.toHomeContentItem() }

        val combined = ArrayList<ContentItem>(10)
        val seenIds = HashSet<String>(existingIds.size + 16).apply { addAll(existingIds) }
        val maxLen = maxOf(mList.size, tvList.size)

        for (i in 0 until maxLen) {
            if (i < mList.size) {
                val item = mList[i]
                val key = WatchProgressHelper.extractContentKey(item.detailUrl)
                if (seenIds.add(item.id) && key !in dismissedKeys && !HiddenContentHelper.isHidden(item, hiddenItems)) {
                    combined.add(item)
                }
            }
            if (combined.size >= 10) break

            if (i < tvList.size) {
                val item = tvList[i]
                val key = WatchProgressHelper.extractContentKey(item.detailUrl)
                if (seenIds.add(item.id) && key !in dismissedKeys && !HiddenContentHelper.isHidden(item, hiddenItems)) {
                    combined.add(item)
                }
            }
            if (combined.size >= 10) break
        }

        if (combined.size < 10) {
            val backupTrending = networkSemaphore.withPermit {
                tmdbClient.getTrendingMovies().getOrDefault(emptyList())
            }
            for (m in backupTrending) {
                if (m.title.isBlank() || m.posterPath.isNullOrBlank()) continue
                val item = m.toHomeContentItem()
                val key = WatchProgressHelper.extractContentKey(item.detailUrl)
                if (seenIds.add(item.id) && key !in dismissedKeys && !HiddenContentHelper.isHidden(item, hiddenItems)) {
                    combined.add(item)
                }
                if (combined.size >= 10) break
            }
        }

        HomeCategoryPageFetchResult(
            items = combined.take(10),
            nextPageToLoad = 2,
            totalPages = 1,
            hasMore = false
        )
    }

    private suspend fun fetchPersonalizedPage(
        category: HomeCategoryType,
        pageToLoad: Int,
        existingIds: Set<String>
    ): HomeCategoryPageFetchResult {
        if (pageToLoad > HOME_CATEGORY_MAX_PAGES) {
            return HomeCategoryPageFetchResult(
                items = emptyList(),
                nextPageToLoad = pageToLoad,
                totalPages = HOME_CATEGORY_MAX_PAGES,
                hasMore = false
            )
        }

        val isSeries = category.isSeries

        // 1. Tüm SharedPreferences + Gson okumalarını Dispatchers.IO üzerinde gerçekleştir
        val snapshot = withContext(Dispatchers.IO) {
            UserSignalsSnapshot(
                watchHistory = repository.getAllWatchProgress(),
                favorites = repository.getFavoriteItems(),
                savedItems = repository.getSavedItems(),
                dismissed = repository.getDismissedRecommendations(),
                hiddenItems = repository.getHiddenItems(),
                favoriteAddedTs = repository.getFavoriteAddedTimestamps(),
                savedAddedTs = repository.getSavedAddedTimestamps()
            )
        }

        // 2. İlk profil hesaplaması (Dispatchers.Default)
        var profile = RecommendationEngine.buildProfile(
            watchHistory = snapshot.watchHistory,
            favorites = snapshot.favorites,
            savedItems = snapshot.savedItems,
            dismissed = snapshot.dismissed,
            hiddenItems = snapshot.hiddenItems,
            favoriteAddedTs = snapshot.favoriteAddedTs,
            savedAddedTs = snapshot.savedAddedTs,
            seedEnrichments = seedEnrichmentCache.toMap()
        )

        // 3. En yüksek ağırlıklı EN FAZLA 3 tohum içerik için hafif TMDB detay önbellekleme
        //    (Dizilerde son bölüm kontrolü de aynı max 3 kayıtla sınırlıdır; toplu istek atılmaz)
        if (profile.hasPersonalSignals && pageToLoad == 1) {
            val topSeeds = (if (isSeries) profile.topSeriesSeeds else profile.topMovieSeeds).take(3)
            val targetsToEnrich = linkedMapOf<String, Pair<Boolean, Int>>()
            topSeeds.forEach { seed ->
                targetsToEnrich[seed.contentKey] = seed.isSeries to seed.tmdbId
            }
            if (isSeries) {
                profile.recentWatchedSeriesTmdbIds.take(3).forEach { tvId ->
                    val key = "tmdb://tv/$tvId"
                    if (targetsToEnrich.size < 3) {
                        targetsToEnrich.putIfAbsent(key, true to tvId)
                    }
                }
            }
            val missing = targetsToEnrich.entries.filter { (key, _) ->
                !seedEnrichmentCache.containsKey(key)
            }.take(3)

            if (missing.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    coroutineScope {
                        missing.map { (key, ref) ->
                            async {
                                fetchAndCacheSeedEnrichment(key, ref.first, ref.second)
                            }
                        }.awaitAll()
                    }
                }
                // Zenginleştirilmiş oyuncu/dil/sezon bilgisiyle profili yeniden hesapla
                profile = RecommendationEngine.buildProfile(
                    watchHistory = snapshot.watchHistory,
                    favorites = snapshot.favorites,
                    savedItems = snapshot.savedItems,
                    dismissed = snapshot.dismissed,
                    hiddenItems = snapshot.hiddenItems,
                    favoriteAddedTs = snapshot.favoriteAddedTs,
                    savedAddedTs = snapshot.savedAddedTs,
                    seedEnrichments = seedEnrichmentCache.toMap()
                )
            }
        }

        // 4. Aday havuzu oluşturma (Dispatchers.IO, Semaphore(3) korumalı)
        val candidates = ArrayList<RecommendationCandidate>(48)
        var effectiveTotalPages = HOME_CATEGORY_MAX_PAGES

        withContext(Dispatchers.IO) {
            if (profile.hasPersonalSignals) {
                val topSeeds = (if (isSeries) profile.topSeriesSeeds else profile.topMovieSeeds).take(3)
                val topGenres = profile.topGenreIds(isSeries = isSeries, limit = 3)
                val preferredLang = profile.preferredLanguageOrNull()

                // Sayfa 1'de en güçlü 2-3 tohumdan TMDB /recommendations (bellekte 3 saat önbellekli)
                if (pageToLoad == 1 && topSeeds.isNotEmpty()) {
                    val recLists = coroutineScope {
                        topSeeds.map { seed ->
                            async {
                                fetchCachedSeedRecommendations(seed)
                            }
                        }.awaitAll()
                    }
                    recLists.forEach { candidates.addAll(it) }
                }

                // Tür bazlı TMDB Discover (tüm sayfalar 1..10 için)
                if (isSeries) {
                    val discoverRes = networkSemaphore.withPermit {
                        tmdbClient.discoverTvShowsPage(
                            genreIds = topGenres,
                            withOriginalLanguage = if (pageToLoad <= 3) preferredLang else null,
                            voteCountGte = if (preferredLang == "tr") 3 else 15,
                            page = pageToLoad,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (discoverRes != null) {
                        effectiveTotalPages = minOf(discoverRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        discoverRes.results.forEach { tv ->
                            if (tv.name.isNotBlank() && !tv.posterPath.isNullOrBlank()) {
                                candidates.add(tv.toRecommendationCandidate())
                            }
                        }
                    }
                    // Tercih edilen dil dar geldiyse genel kaliteli dizilerle zenginleştir
                    if (candidates.size < 14) {
                        val fallbackRes = networkSemaphore.withPermit {
                            tmdbClient.discoverTvShowsPage(
                                genreIds = topGenres,
                                voteCountGte = 20,
                                page = pageToLoad,
                                sortBy = "popularity.desc"
                            )
                        }.getOrNull()
                        if (fallbackRes != null) {
                            effectiveTotalPages = maxOf(
                                effectiveTotalPages,
                                minOf(fallbackRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                            )
                            fallbackRes.results.forEach { tv ->
                                if (tv.name.isNotBlank() && !tv.posterPath.isNullOrBlank()) {
                                    candidates.add(tv.toRecommendationCandidate())
                                }
                            }
                        }
                    }
                } else {
                    val discoverRes = networkSemaphore.withPermit {
                        tmdbClient.discoverMoviesPage(
                            genreIds = topGenres,
                            withOriginalLanguage = if (pageToLoad <= 3) preferredLang else null,
                            voteCountGte = if (preferredLang == "tr") 5 else 40,
                            page = pageToLoad,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (discoverRes != null) {
                        effectiveTotalPages = minOf(discoverRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        discoverRes.results.forEach { m ->
                            if (m.title.isNotBlank() && !m.posterPath.isNullOrBlank()) {
                                candidates.add(m.toRecommendationCandidate())
                            }
                        }
                    }
                    // Oyuncu profili bonusu: ilk sayfada en yüksek puanlı 2 oyuncudan film keşfi
                    val topActors = profile.topActorIds(limit = 2)
                    if (pageToLoad == 1 && topActors.isNotEmpty()) {
                        val actorRes = networkSemaphore.withPermit {
                            tmdbClient.discoverMoviesPage(
                                withCast = topActors,
                                voteCountGte = 20,
                                page = 1,
                                sortBy = "popularity.desc"
                            )
                        }.getOrNull()
                        actorRes?.results.orEmpty().forEach { m ->
                            if (m.title.isNotBlank() && !m.posterPath.isNullOrBlank()) {
                                candidates.add(m.toRecommendationCandidate(actorBoost = 1.05))
                            }
                        }
                    }
                    if (candidates.size < 14) {
                        val fallbackRes = networkSemaphore.withPermit {
                            tmdbClient.discoverMoviesPage(
                                genreIds = topGenres,
                                voteCountGte = 50,
                                page = pageToLoad,
                                sortBy = "popularity.desc"
                            )
                        }.getOrNull()
                        if (fallbackRes != null) {
                            effectiveTotalPages = maxOf(
                                effectiveTotalPages,
                                minOf(fallbackRes.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                            )
                            fallbackRes.results.forEach { m ->
                                if (m.title.isNotBlank() && !m.posterPath.isNullOrBlank()) {
                                    candidates.add(m.toRecommendationCandidate())
                                }
                            }
                        }
                    }
                }
            } else {
                // Soğuk başlangıç (henüz geçmiş/favori/kayıtlı yok): popüler ve yüksek puanlı kaliteli başlangıç tohumu
                if (isSeries) {
                    val starter = networkSemaphore.withPermit {
                        tmdbClient.discoverTvShowsPage(
                            voteCountGte = 40,
                            voteAverageGte = 7.0,
                            page = pageToLoad,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (starter != null) {
                        effectiveTotalPages = minOf(starter.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        starter.results.forEach { tv ->
                            if (tv.name.isNotBlank() && !tv.posterPath.isNullOrBlank()) {
                                candidates.add(tv.toRecommendationCandidate())
                            }
                        }
                    }
                } else {
                    val starter = networkSemaphore.withPermit {
                        tmdbClient.discoverMoviesPage(
                            voteCountGte = 150,
                            voteAverageGte = 7.0,
                            page = pageToLoad,
                            sortBy = "popularity.desc"
                        )
                    }.getOrNull()
                    if (starter != null) {
                        effectiveTotalPages = minOf(starter.totalPages.coerceAtLeast(1), HOME_CATEGORY_MAX_PAGES)
                        starter.results.forEach { m ->
                            if (m.title.isNotBlank() && !m.posterPath.isNullOrBlank()) {
                                candidates.add(m.toRecommendationCandidate())
                            }
                        }
                    }
                }
            }
        }

        // 5. Yerel puanlama + sıralama + mevcut ID elemesi (Dispatchers.Default)
        val ranked = RecommendationEngine.rankCandidates(
            candidates = candidates,
            profile = profile,
            hiddenItems = snapshot.hiddenItems,
            dismissedItems = snapshot.dismissed,
            limit = if (pageToLoad == 1) 28 else 22
        ).filter { it.id !in existingIds }

        val nextPage = pageToLoad + 1
        return HomeCategoryPageFetchResult(
            items = ranked,
            nextPageToLoad = nextPage,
            totalPages = effectiveTotalPages,
            hasMore = nextPage <= effectiveTotalPages && nextPage <= HOME_CATEGORY_MAX_PAGES && ranked.isNotEmpty()
        )
    }

    private suspend fun fetchAndCacheSeedEnrichment(
        contentKey: String,
        isSeries: Boolean,
        tmdbId: Int
    ) {
        if (tmdbId <= 0 || seedEnrichmentCache.containsKey(contentKey)) return
        if (isSeries) {
            val detail = networkSemaphore.withPermit {
                tmdbClient.getTvDetails(tmdbId)
            }.getOrNull() ?: return
            val validSeasons = detail.seasons.orEmpty().filter { it.seasonNumber > 0 }
            val lastSeason = validSeasons.maxByOrNull { it.seasonNumber }
            seedEnrichmentCache[contentKey] = SeedEnrichment(
                contentKey = contentKey,
                tmdbId = tmdbId,
                isSeries = true,
                genreIds = detail.genres.orEmpty().map { it.id },
                actorIds = detail.credits?.cast.orEmpty().take(6).map { it.id }.filter { it > 0 },
                originalLanguage = detail.originalLanguage.orEmpty(),
                releaseYear = RecommendationEngine.extractYearInt(detail.releaseYear),
                lastSeasonNumber = lastSeason?.seasonNumber,
                lastSeasonEpisodeCount = lastSeason?.episodeCount,
                totalEpisodes = detail.numberOfEpisodes
            )
        } else {
            val detail = networkSemaphore.withPermit {
                tmdbClient.getMovieDetails(tmdbId)
            }.getOrNull() ?: return
            seedEnrichmentCache[contentKey] = SeedEnrichment(
                contentKey = contentKey,
                tmdbId = tmdbId,
                isSeries = false,
                genreIds = detail.genres.orEmpty().map { it.id },
                actorIds = detail.credits?.cast.orEmpty().take(6).map { it.id }.filter { it > 0 },
                originalLanguage = detail.originalLanguage.orEmpty(),
                releaseYear = RecommendationEngine.extractYearInt(detail.releaseYear)
            )
        }
    }

    private suspend fun fetchCachedSeedRecommendations(seed: WeightedSeed): List<RecommendationCandidate> {
        val cacheKey = "${if (seed.isSeries) "tv" else "movie"}:${seed.tmdbId}"
        val now = System.currentTimeMillis()
        seedRecommendationsCache[cacheKey]?.let { cached ->
            if ((now - cached.loadedAtMs) < HOME_CATEGORY_CACHE_TTL_MS) {
                return cached.candidates.map { it.copy(seedAffinityWeight = seed.weight) }
            }
        }
        val fetched = if (seed.isSeries) {
            networkSemaphore.withPermit {
                tmdbClient.getTvRecommendations(seed.tmdbId, page = 1)
            }.getOrDefault(emptyList())
                .filter { it.name.isNotBlank() && !it.posterPath.isNullOrBlank() }
                .take(15)
                .map { it.toRecommendationCandidate(seedWeight = seed.weight) }
        } else {
            networkSemaphore.withPermit {
                tmdbClient.getMovieRecommendations(seed.tmdbId, page = 1)
            }.getOrDefault(emptyList())
                .filter { it.title.isNotBlank() && !it.posterPath.isNullOrBlank() }
                .take(15)
                .map { it.toRecommendationCandidate(seedWeight = seed.weight) }
        }
        if (fetched.isNotEmpty()) {
            seedRecommendationsCache[cacheKey] = CachedSeedRecs(now, fetched)
        }
        return fetched
    }

    private fun readFilterListsIo(): Pair<List<ContentItem>, List<DismissedItem>> {
        return repository.getHiddenItems() to repository.getDismissedRecommendations()
    }

    private data class UserSignalsSnapshot(
        val watchHistory: List<WatchProgress>,
        val favorites: List<ContentItem>,
        val savedItems: List<ContentItem>,
        val dismissed: List<DismissedItem>,
        val hiddenItems: List<ContentItem>,
        val favoriteAddedTs: Map<String, Long>,
        val savedAddedTs: Map<String, Long>
    )

    companion object {
        private fun isTurkishMovie(m: TmdbMovie): Boolean {
            if (m.originalLanguage.equals("tr", ignoreCase = true)) return true
            if (m.originCountry.orEmpty().any { it.equals("TR", ignoreCase = true) }) return true
            return false
        }

        private fun isTurkishTv(tv: TmdbTvShow): Boolean {
            if (tv.originalLanguage.equals("tr", ignoreCase = true)) return true
            if (tv.originCountry.orEmpty().any { it.equals("TR", ignoreCase = true) }) return true
            return false
        }

        fun TmdbMovie.toHomeContentItem(overrideTitle: String? = null): ContentItem {
            val resolvedTitle = overrideTitle?.takeIf { it.isNotBlank() } ?: title
            val encodedTitle = URLEncoder.encode(resolvedTitle, "UTF-8")
            val primaryGenre = DiscoveryCatalogs.resolveGenreName(genreIds, isMovie = true)
            return ContentItem(
                id = "tmdb_movie_$id",
                title = resolvedTitle,
                posterUrl = fullPosterUrl,
                backdropUrl = fullBackdropUrl,
                detailUrl = "tmdb://movie/$id?title=$encodedTitle",
                category = primaryGenre,
                providerName = "TMDb",
                year = releaseYear,
                rating = DiscoveryCatalogs.formatImdbScore(voteAverage),
                genreIds = genreIds,
                overview = overview?.trim()?.takeIf { it.isNotBlank() },
                isAdult = adult
            )
        }

        fun TmdbTvShow.toHomeContentItem(overrideTitle: String? = null): ContentItem {
            val resolvedName = overrideTitle?.takeIf { it.isNotBlank() } ?: name
            val encodedTitle = URLEncoder.encode(resolvedName, "UTF-8")
            val primaryGenre = DiscoveryCatalogs.resolveGenreName(genreIds, isMovie = false)
            return ContentItem(
                id = "tmdb_tv_$id",
                title = resolvedName,
                posterUrl = fullPosterUrl,
                backdropUrl = fullBackdropUrl,
                detailUrl = "tmdb://tv/$id?title=$encodedTitle",
                category = primaryGenre,
                providerName = "TMDb",
                year = releaseYear,
                rating = DiscoveryCatalogs.formatImdbScore(voteAverage),
                genreIds = genreIds,
                overview = overview?.trim()?.takeIf { it.isNotBlank() },
                isAdult = adult
            )
        }

        private fun TmdbMovie.toRecommendationCandidate(
            seedWeight: Double = 0.0,
            actorBoost: Double = 0.0
        ): RecommendationCandidate = RecommendationCandidate(
            item = toHomeContentItem(),
            tmdbId = id,
            isSeries = false,
            genreIds = genreIds.orEmpty(),
            originalLanguage = originalLanguage.orEmpty(),
            originCountry = originCountry.orEmpty(),
            releaseYear = RecommendationEngine.extractYearInt(releaseYear),
            voteAverage = voteAverage,
            voteCount = voteCount,
            popularity = popularity,
            seedAffinityWeight = seedWeight,
            actorAffinityBoost = actorBoost
        )

        private fun TmdbTvShow.toRecommendationCandidate(
            seedWeight: Double = 0.0,
            actorBoost: Double = 0.0
        ): RecommendationCandidate = RecommendationCandidate(
            item = toHomeContentItem(),
            tmdbId = id,
            isSeries = true,
            genreIds = genreIds.orEmpty(),
            originalLanguage = originalLanguage.orEmpty(),
            originCountry = originCountry.orEmpty(),
            releaseYear = RecommendationEngine.extractYearInt(releaseYear),
            voteAverage = voteAverage,
            voteCount = voteCount,
            popularity = popularity,
            seedAffinityWeight = seedWeight,
            actorAffinityBoost = actorBoost
        )
    }
}
