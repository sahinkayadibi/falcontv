package com.example.falcontv.data.notification

import android.content.Context
import com.example.falcontv.data.model.EpisodeNumberKey
import com.example.falcontv.data.model.EpisodeTrackingHelper
import com.example.falcontv.data.model.TrackedSeriesRef
import com.example.falcontv.data.model.UnseenNewEpisode
import com.example.falcontv.data.repository.MediaRepository
import com.example.falcontv.data.tmdb.TmdbClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared engine that inspects tracked TV series (Favorites + Continue Watching),
 * records initial baselines without firing false alerts, and detects genuinely newer episodes.
 */
class NewEpisodeChecker(
    context: Context,
    private val repository: MediaRepository = MediaRepository(context.applicationContext),
    private val tmdbClient: TmdbClient = TmdbClient(DEFAULT_TMDB_API_KEY)
) {

    data class CheckResult(
        val newlyDetected: List<UnseenNewEpisode>,
        val allUnseen: List<UnseenNewEpisode>,
        val checkedCount: Int
    )

    suspend fun checkTrackedSeries(maxSeriesToCheck: Int = MAX_SERIES_PER_RUN): CheckResult =
        withContext(Dispatchers.IO) {
            val trackedList = repository.getTrackedSeriesForEpisodeNotifications()
                .take(maxSeriesToCheck)
            if (trackedList.isEmpty()) {
                return@withContext CheckResult(
                    newlyDetected = emptyList(),
                    allUnseen = repository.getUnseenNewEpisodes(),
                    checkedCount = 0
                )
            }

            val todayIsoDate = currentIsoDate()
            val lastKnownSnapshot = repository.getLastKnownEpisodes()
            val semaphore = Semaphore(MAX_CONCURRENCY)

            val resolvedPairs = coroutineScope {
                trackedList.map { tracked ->
                    async {
                        semaphore.withPermit {
                            val latest = withTimeoutOrNull(PER_SERIES_TIMEOUT_MS) {
                                resolveLatestEpisode(tracked, todayIsoDate)
                            }
                            tracked to latest
                        }
                    }
                }.awaitAll()
            }

            val updatedLastKnown = repository.getLastKnownEpisodes().toMutableMap()
            var lastKnownChanged = false
            val newlyDetected = mutableListOf<UnseenNewEpisode>()
            val now = System.currentTimeMillis()

            resolvedPairs.forEach { (tracked, latestPair) ->
                if (latestPair == null) return@forEach
                val (latestKey, latestTitle) = latestPair
                val referenceMap = if (updatedLastKnown.containsKey(tracked.seriesId)) {
                    updatedLastKnown
                } else {
                    lastKnownSnapshot
                }
                val eval = EpisodeTrackingHelper.evaluateSeriesEpisodeUpdate(
                    tracked = tracked,
                    latestKey = latestKey,
                    latestEpisodeTitle = latestTitle,
                    lastKnownMap = referenceMap,
                    nowMillis = now
                )
                if (updatedLastKnown[tracked.seriesId] != eval.updatedLastKnownKey) {
                    updatedLastKnown[tracked.seriesId] = eval.updatedLastKnownKey
                    lastKnownChanged = true
                }
                eval.unseenNewEpisode?.let { unseen ->
                    newlyDetected.add(unseen)
                }
            }

            if (lastKnownChanged) {
                repository.saveLastKnownEpisodes(updatedLastKnown)
            }

            val allUnseen = if (newlyDetected.isNotEmpty()) {
                repository.addUnseenNewEpisodes(newlyDetected)
            } else {
                repository.getUnseenNewEpisodes()
            }

            repository.saveLastEpisodeCheckAt(now)
            CheckResult(
                newlyDetected = newlyDetected,
                allUnseen = allUnseen,
                checkedCount = trackedList.size
            )
        }

    /**
     * Records the current latest episode as baseline when a series enters the tracked list
     * for the very first time so older episodes never trigger a notification.
     */
    suspend fun recordInitialBaselineIfMissing(tracked: TrackedSeriesRef) =
        withContext(Dispatchers.IO) {
            if (tracked.seriesId.isBlank()) return@withContext
            val existing = repository.getLastKnownEpisodes()[tracked.seriesId]
            if (!existing.isNullOrBlank()) return@withContext

            val latest = withTimeoutOrNull(PER_SERIES_TIMEOUT_MS) {
                resolveLatestEpisode(tracked, currentIsoDate())
            } ?: return@withContext

            repository.saveLastKnownEpisode(tracked.seriesId, latest.first.storageKey)
        }

    private suspend fun resolveLatestEpisode(
        tracked: TrackedSeriesRef,
        todayIsoDate: String
    ): Pair<EpisodeNumberKey, String>? {
        return try {
            val url = tracked.detailUrl.trim()
            if (url.startsWith("tmdb://tv/", ignoreCase = true)) {
                resolveLatestTmdbTvEpisode(url, todayIsoDate)
            } else {
                resolveLatestProviderEpisode(url)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun resolveLatestTmdbTvEpisode(
        detailUrl: String,
        todayIsoDate: String
    ): Pair<EpisodeNumberKey, String>? {
        val tmdbId = detailUrl
            .substringAfter("tmdb://tv/", "")
            .substringBefore("?")
            .substringBefore("/")
            .toIntOrNull()
            ?: return null
        if (tmdbId <= 0) return null

        val tv = tmdbClient.getTvDetails(tmdbId).getOrNull() ?: return null

        val lastAired = tv.lastEpisodeToAir
        if (lastAired != null && lastAired.seasonNumber > 0 && lastAired.episodeNumber > 0) {
            val isValidAirDate = lastAired.airDate.isNullOrBlank() ||
                EpisodeTrackingHelper.isAiredOnOrBefore(lastAired.airDate, todayIsoDate)
            if (isValidAirDate) {
                return EpisodeNumberKey(
                    season = lastAired.seasonNumber,
                    episode = lastAired.episodeNumber
                ) to lastAired.name.orEmpty().trim()
            }
        }

        // Fallback: inspect seasons from newest to oldest to find the latest aired episode
        val orderedSeasons = tv.seasons.orEmpty()
            .filter { it.seasonNumber > 0 && it.episodeCount > 0 }
            .sortedByDescending { it.seasonNumber }

        for (season in orderedSeasons.take(2)) {
            val seasonDetail = tmdbClient.getTvSeasonDetails(tmdbId, season.seasonNumber).getOrNull()
                ?: continue
            val airedEpisodes = seasonDetail.episodes.orEmpty()
                .filter { ep ->
                    ep.episodeNumber > 0 &&
                        EpisodeTrackingHelper.isAiredOnOrBefore(ep.airDate, todayIsoDate)
                }
            val latest = airedEpisodes.maxByOrNull { it.episodeNumber }
            if (latest != null) {
                return EpisodeNumberKey(
                    season = season.seasonNumber,
                    episode = latest.episodeNumber
                ) to latest.name.orEmpty().trim()
            }
        }
        return null
    }

    private suspend fun resolveLatestProviderEpisode(
        detailUrl: String
    ): Pair<EpisodeNumberKey, String>? {
        if (detailUrl.isBlank()) return null
        val detail = repository.fetchContentDetail(detailUrl).getOrNull() ?: return null
        if (!detail.isSeries && detail.episodes.size <= 1) return null
        val latest = EpisodeTrackingHelper.extractLatestEpisode(detail.episodes) ?: return null
        return latest.first to latest.second.title.trim()
    }

    private fun currentIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    companion object {
        const val DEFAULT_TMDB_API_KEY = "b449f32abc0c4d9b7178470eb59fd20e"
        private const val MAX_SERIES_PER_RUN = 25
        private const val MAX_CONCURRENCY = 3
        private const val PER_SERIES_TIMEOUT_MS = 12_000L
    }
}
