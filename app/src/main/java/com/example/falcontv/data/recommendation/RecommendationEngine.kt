package com.example.falcontv.data.recommendation

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.DismissedItem
import com.example.falcontv.data.model.HiddenContentHelper
import com.example.falcontv.data.model.WatchProgress
import com.example.falcontv.data.model.WatchProgressHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

data class SeedEnrichment(
    val contentKey: String,
    val tmdbId: Int,
    val isSeries: Boolean,
    val genreIds: List<Int> = emptyList(),
    val actorIds: List<Int> = emptyList(),
    val originalLanguage: String = "",
    val releaseYear: Int? = null,
    val lastSeasonNumber: Int? = null,
    val lastSeasonEpisodeCount: Int? = null,
    val totalEpisodes: Int? = null
)

data class WeightedSeed(
    val contentKey: String,
    val tmdbId: Int,
    val isSeries: Boolean,
    val weight: Double
)

data class RecommendationCandidate(
    val item: ContentItem,
    val tmdbId: Int,
    val isSeries: Boolean,
    val genreIds: List<Int> = emptyList(),
    val originalLanguage: String = "",
    val originCountry: List<String> = emptyList(),
    val releaseYear: Int? = null,
    val voteAverage: Double = 0.0,
    val voteCount: Int = 0,
    val popularity: Double = 0.0,
    val seedAffinityWeight: Double = 0.0,
    val actorAffinityBoost: Double = 0.0
)

data class UserRecommendationProfile(
    val hasPersonalSignals: Boolean = false,
    val topSeriesSeeds: List<WeightedSeed> = emptyList(),
    val topMovieSeeds: List<WeightedSeed> = emptyList(),
    val recentWatchedSeriesTmdbIds: List<Int> = emptyList(),
    val excludedContentKeys: Set<String> = emptySet(),
    val movieGenreWeights: Map<Int, Double> = emptyMap(),
    val seriesGenreWeights: Map<Int, Double> = emptyMap(),
    val actorWeights: Map<Int, Double> = emptyMap(),
    val languageWeights: Map<String, Double> = emptyMap(),
    val preferredYearCenter: Double? = null
) {
    fun topGenreIds(isSeries: Boolean, limit: Int = 3): List<Int> {
        val weights = if (isSeries) seriesGenreWeights else movieGenreWeights
        return weights.entries
            .filter { it.key > 0 && it.value > 0.0 }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    fun preferredLanguageOrNull(): String? {
        val positive = languageWeights.entries.filter { it.key.isNotBlank() && it.value > 0.0 }
        if (positive.isEmpty()) return null
        val total = positive.sumOf { it.value }
        val top = positive.maxByOrNull { it.value } ?: return null
        return if (total > 0.0 && (top.value / total) >= 0.45 && top.value >= 1.2) {
            top.key
        } else {
            null
        }
    }

    fun topActorIds(limit: Int = 2): List<Int> {
        return actorWeights.entries
            .filter { it.key > 0 && it.value > 0.0 }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }
}

object RecommendationEngine {

    private val yearRegex = Regex("""(19|20)\d{2}""")
    private val tmdbMovieRegex = Regex("""tmdb://movie/(\d+)""", RegexOption.IGNORE_CASE)
    private val tmdbTvRegex = Regex("""tmdb://tv/(\d+)""", RegexOption.IGNORE_CASE)
    private val seasonEpisodeRegex = Regex("""[Ss](\d+)[Ee](\d+)""")

    fun extractYearInt(raw: String?): Int? {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return null
        return yearRegex.find(text)?.value?.toIntOrNull()?.takeIf { it in 1900..2100 }
    }

    private fun parseTmdbRef(url: String): Pair<Boolean, Int>? {
        val trimmed = url.trim()
        tmdbTvRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { id ->
            if (id > 0) return true to id
        }
        tmdbMovieRegex.find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { id ->
            if (id > 0) return false to id
        }
        return null
    }

    private fun decayFactor(nowMs: Long, eventMs: Long, halfLifeDays: Double = 30.0): Double {
        if (eventMs <= 0L) return 0.75
        val daysAgo = TimeUnit.MILLISECONDS.toDays((nowMs - eventMs).coerceAtLeast(0L)).toDouble()
        return 0.5.pow(daysAgo / halfLifeDays)
    }

    private fun isSeriesItem(item: ContentItem): Boolean {
        val url = item.detailUrl.lowercase(Locale.ROOT)
        if (url.startsWith("tmdb://tv/")) return true
        if (url.startsWith("tmdb://movie/")) return false
        val cat = item.category.lowercase(Locale("tr", "TR"))
        return cat.contains("dizi") || cat.contains("series") || cat.contains("sezon") || cat.contains("bölüm")
    }

    private fun parseSeasonEpisode(progress: WatchProgress): Pair<Int, Int>? {
        val seasonQ = Regex("""season=(\d+)""").find(progress.episodeUrl)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val episodeQ = Regex("""episode=(\d+)""").find(progress.episodeUrl)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (seasonQ != null && episodeQ != null) return seasonQ to episodeQ
        val m = seasonEpisodeRegex.find(progress.episodeCode) ?: seasonEpisodeRegex.find(progress.episodeTitle)
        val s = m?.groupValues?.getOrNull(1)?.toIntOrNull()
        val e = m?.groupValues?.getOrNull(2)?.toIntOrNull()
        return if (s != null && e != null) s to e else null
    }

    suspend fun buildProfile(
        watchHistory: List<WatchProgress>,
        favorites: List<ContentItem>,
        savedItems: List<ContentItem>,
        dismissed: List<DismissedItem>,
        hiddenItems: List<ContentItem>,
        favoriteAddedTs: Map<String, Long> = emptyMap(),
        savedAddedTs: Map<String, Long> = emptyMap(),
        seedEnrichments: Map<String, SeedEnrichment> = emptyMap()
    ): UserRecommendationProfile = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()
        val movieGenreWeights = HashMap<Int, Double>()
        val seriesGenreWeights = HashMap<Int, Double>()
        val actorWeights = HashMap<Int, Double>()
        val languageWeights = HashMap<String, Double>()
        val seedWeightMap = HashMap<String, WeightedSeed>()
        val excludedKeys = HashSet<String>()
        var weightedYearSum = 0.0
        var weightedYearTotal = 0.0
        var positiveSignalCount = 0

        fun addGenres(isSeries: Boolean, genreIds: List<Int>, weight: Double) {
            if (weight == 0.0) return
            val map = if (isSeries) seriesGenreWeights else movieGenreWeights
            for (g in genreIds) {
                if (g > 0) map[g] = (map[g] ?: 0.0) + weight
            }
        }

        fun addEnrichmentSignals(enrichment: SeedEnrichment, weight: Double) {
            if (weight <= 0.0) return
            if (enrichment.genreIds.isNotEmpty()) {
                addGenres(enrichment.isSeries, enrichment.genreIds, weight * 0.75)
            }
            for ((idx, actorId) in enrichment.actorIds.withIndex()) {
                if (actorId > 0) {
                    val rankDecay = 1.0 / (1.0 + idx * 0.25)
                    actorWeights[actorId] = (actorWeights[actorId] ?: 0.0) + weight * rankDecay
                }
            }
            val lang = enrichment.originalLanguage.trim().lowercase(Locale.ROOT)
            if (lang.isNotBlank()) {
                languageWeights[lang] = (languageWeights[lang] ?: 0.0) + weight
            }
            enrichment.releaseYear?.let { yr ->
                weightedYearSum += yr * weight
                weightedYearTotal += weight
            }
        }

        fun accumulateSeed(contentKey: String, detailUrl: String, weight: Double) {
            if (weight <= 0.0 || contentKey.isBlank()) return
            val ref = parseTmdbRef(detailUrl) ?: parseTmdbRef(contentKey) ?: return
            val existing = seedWeightMap[contentKey]
            seedWeightMap[contentKey] = WeightedSeed(
                contentKey = contentKey,
                tmdbId = ref.second,
                isSeries = ref.first,
                weight = (existing?.weight ?: 0.0) + weight
            )
        }

        // 1. İzleme geçmişi sinyalleri
        val recentSeriesIds = LinkedHashSet<Int>()
        val latestProgressByContent = watchHistory
            .sortedByDescending { it.lastWatchedAt }
            .groupBy { WatchProgressHelper.extractContentKey(it.episodeUrl, it.contentDetailUrl) }

        for ((contentKey, records) in latestProgressByContent) {
            if (contentKey.isBlank()) continue
            val latest = records.firstOrNull() ?: continue
            val tmdbRef = parseTmdbRef(latest.contentDetailUrl) ?: parseTmdbRef(latest.episodeUrl)
            val isSeries = latest.isSeries || (tmdbRef?.first == true)
            if (isSeries && tmdbRef != null && tmdbRef.second > 0) {
                recentSeriesIds.add(tmdbRef.second)
            }

            val bestFraction = records.maxOf { it.progressFraction }.toDouble()
            val completionScore = when {
                bestFraction < 0.08 -> 0.0
                bestFraction < 0.35 -> 0.45
                bestFraction < 0.75 -> 0.95
                else -> 1.5
            }
            if (completionScore <= 0.0) continue

            val enrichment = seedEnrichments[contentKey]
            val isFullyFinished = if (!isSeries) {
                records.any { it.isCompleted } || bestFraction >= 0.85
            } else {
                val se = parseSeasonEpisode(latest)
                val lastS = enrichment?.lastSeasonNumber
                val lastE = enrichment?.lastSeasonEpisodeCount
                if (se != null && lastS != null && lastE != null && lastS > 0 && lastE > 0) {
                    se.first >= lastS && se.second >= lastE && (latest.isCompleted || latest.progressFraction >= 0.85f)
                } else {
                    false
                }
            }
            // İzlenen film veya biten/aktif izlenen içerikleri tekrar önerme
            if (bestFraction >= 0.15 || isFullyFinished) {
                excludedKeys.add(contentKey)
            }

            val finalWeight = completionScore * decayFactor(now, latest.lastWatchedAt)
            if (finalWeight > 0.0) {
                positiveSignalCount++
                val genres = enrichment?.genreIds?.takeIf { it.isNotEmpty() }
                    ?: DiscoveryCatalogs.matchGenreIdsFromCategoryText(latest.category, isSeries)
                addGenres(isSeries, genres, finalWeight)
                if (enrichment != null) {
                    addEnrichmentSignals(enrichment, finalWeight)
                } else {
                    extractYearInt(latest.year)?.let { yr ->
                        weightedYearSum += yr * finalWeight
                        weightedYearTotal += finalWeight
                    }
                }
                accumulateSeed(contentKey, latest.contentDetailUrl.ifBlank { latest.episodeUrl }, finalWeight)
            }
        }

        // 2. Favoriler (+1.75 temel ağırlık, tarih düşümlü)
        for (fav in favorites) {
            val key = WatchProgressHelper.extractContentKey(fav.detailUrl)
            if (key.isNotBlank()) excludedKeys.add(key)
            val isSeries = isSeriesItem(fav)
            val addedAt = favoriteAddedTs[key] ?: 0L
            val weight = 1.75 * decayFactor(now, addedAt, halfLifeDays = 45.0)
            positiveSignalCount++
            val enrichment = seedEnrichments[key]
            val genres = fav.genreIds?.takeIf { it.isNotEmpty() }
                ?: enrichment?.genreIds?.takeIf { it.isNotEmpty() }
                ?: DiscoveryCatalogs.matchGenreIdsFromCategoryText(fav.category, isSeries)
            addGenres(isSeries, genres, weight)
            if (enrichment != null) {
                addEnrichmentSignals(enrichment, weight)
            } else {
                extractYearInt(fav.year)?.let { yr ->
                    weightedYearSum += yr * weight
                    weightedYearTotal += weight
                }
            }
            accumulateSeed(key, fav.detailUrl, weight)
        }

        // 3. Kaydettiklerim (+1.25 temel ağırlık, tarih düşümlü)
        for (saved in savedItems) {
            val key = WatchProgressHelper.extractContentKey(saved.detailUrl)
            if (key.isNotBlank()) excludedKeys.add(key)
            val isSeries = isSeriesItem(saved)
            val addedAt = savedAddedTs[key] ?: 0L
            val weight = 1.25 * decayFactor(now, addedAt, halfLifeDays = 45.0)
            positiveSignalCount++
            val enrichment = seedEnrichments[key]
            val genres = saved.genreIds?.takeIf { it.isNotEmpty() }
                ?: enrichment?.genreIds?.takeIf { it.isNotEmpty() }
                ?: DiscoveryCatalogs.matchGenreIdsFromCategoryText(saved.category, isSeries)
            addGenres(isSeries, genres, weight)
            if (enrichment != null) {
                addEnrichmentSignals(enrichment, weight)
            } else {
                extractYearInt(saved.year)?.let { yr ->
                    weightedYearSum += yr * weight
                    weightedYearTotal += weight
                }
            }
            accumulateSeed(key, saved.detailUrl, weight)
        }

        // 4. Negatif sinyaller (Önerilerden Kaldırılanlar & Gizlenenler)
        for (d in dismissed) {
            val key = WatchProgressHelper.extractContentKey(d.detailUrl)
            if (key.isNotBlank()) excludedKeys.add(key)
            val isSeries = d.detailUrl.startsWith("tmdb://tv/", ignoreCase = true) ||
                d.category.lowercase(Locale("tr", "TR")).contains("dizi")
            val genres = DiscoveryCatalogs.matchGenreIdsFromCategoryText(d.category, isSeries)
            addGenres(isSeries, genres, -0.4)
        }
        for (hidden in hiddenItems) {
            val key = WatchProgressHelper.extractContentKey(hidden.detailUrl)
            if (key.isNotBlank()) excludedKeys.add(key)
        }

        val allSeeds = seedWeightMap.values.sortedByDescending { it.weight }
        val topSeriesSeeds = allSeeds.filter { it.isSeries }.take(6)
        val topMovieSeeds = allSeeds.filter { !it.isSeries }.take(6)
        val hasSignals = positiveSignalCount > 0 && (
            topSeriesSeeds.isNotEmpty() ||
                topMovieSeeds.isNotEmpty() ||
                movieGenreWeights.values.any { it > 0.0 } ||
                seriesGenreWeights.values.any { it > 0.0 }
            )

        UserRecommendationProfile(
            hasPersonalSignals = hasSignals,
            topSeriesSeeds = topSeriesSeeds,
            topMovieSeeds = topMovieSeeds,
            recentWatchedSeriesTmdbIds = recentSeriesIds.toList(),
            excludedContentKeys = excludedKeys,
            movieGenreWeights = movieGenreWeights,
            seriesGenreWeights = seriesGenreWeights,
            actorWeights = actorWeights,
            languageWeights = languageWeights,
            preferredYearCenter = if (weightedYearTotal > 0.0) weightedYearSum / weightedYearTotal else null
        )
    }

    suspend fun rankCandidates(
        candidates: List<RecommendationCandidate>,
        profile: UserRecommendationProfile,
        hiddenItems: List<ContentItem>,
        dismissedItems: List<DismissedItem>,
        limit: Int = 28
    ): List<ContentItem> = withContext(Dispatchers.Default) {
        if (candidates.isEmpty()) return@withContext emptyList()

        val dismissedKeys = dismissedItems.mapNotNull {
            WatchProgressHelper.extractContentKey(it.detailUrl).takeIf { k -> k.isNotBlank() }
        }.toSet()
        val dismissedIds = dismissedItems.map { it.id }.toSet()

        // Aynı içeriği birleştir (en yüksek seed/oyuncu katkısını koru)
        val mergedByKey = LinkedHashMap<String, RecommendationCandidate>(candidates.size)
        for (cand in candidates) {
            val key = WatchProgressHelper.extractContentKey(cand.item.detailUrl)
                .ifBlank { cand.item.id }
            if (key in profile.excludedContentKeys || key in dismissedKeys || cand.item.id in dismissedIds) {
                continue
            }
            if (HiddenContentHelper.isHidden(cand.item, hiddenItems)) continue

            val prev = mergedByKey[key]
            if (prev == null) {
                mergedByKey[key] = cand
            } else {
                mergedByKey[key] = prev.copy(
                    seedAffinityWeight = maxOf(prev.seedAffinityWeight, cand.seedAffinityWeight) +
                        minOf(prev.seedAffinityWeight, cand.seedAffinityWeight) * 0.25,
                    actorAffinityBoost = maxOf(prev.actorAffinityBoost, cand.actorAffinityBoost),
                    genreIds = if (prev.genreIds.isNotEmpty()) prev.genreIds else cand.genreIds
                )
            }
        }

        val maxGenreWeight = maxOf(
            profile.movieGenreWeights.values.maxOrNull() ?: 1.0,
            profile.seriesGenreWeights.values.maxOrNull() ?: 1.0,
            1.0
        )
        val preferredLang = profile.preferredLanguageOrNull()
        val yearCenter = profile.preferredYearCenter

        mergedByKey.values
            .map { cand ->
                val genreMap = if (cand.isSeries) profile.seriesGenreWeights else profile.movieGenreWeights
                val genreScore = if (cand.genreIds.isNotEmpty()) {
                    cand.genreIds.sumOf { genreMap[it] ?: 0.0 } / cand.genreIds.size / maxGenreWeight
                } else {
                    0.0
                }
                val seedScore = cand.seedAffinityWeight.coerceAtMost(3.0) * 1.15
                val actorScore = cand.actorAffinityBoost
                val langBonus = if (preferredLang != null && cand.originalLanguage.equals(preferredLang, ignoreCase = true)) {
                    0.55
                } else {
                    0.0
                }
                val eraBonus = if (yearCenter != null && cand.releaseYear != null) {
                    val diff = abs(cand.releaseYear - yearCenter)
                    when {
                        diff <= 5.0 -> 0.30
                        diff <= 12.0 -> 0.15
                        else -> 0.0
                    }
                } else {
                    0.0
                }
                val ratingQuality = ((cand.voteAverage - 5.5) / 4.5).coerceIn(-0.4, 1.0)
                val confidence = (ln((cand.voteCount.coerceAtLeast(1) + 1).toDouble()) / 8.0).coerceIn(0.0, 1.0)
                val popScore = (ln(cand.popularity.coerceAtLeast(1.0) + 1.0) / 7.0).coerceIn(0.0, 1.0)

                val totalScore = (genreScore * 2.2) +
                    seedScore +
                    actorScore +
                    langBonus +
                    eraBonus +
                    (ratingQuality * confidence * 1.15) +
                    (popScore * 0.45)

                cand.item to totalScore
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    suspend fun generateRecommendations(
        catalog: List<ContentItem>,
        watchHistory: List<WatchProgress>,
        favorites: List<ContentItem>,
        dismissed: List<DismissedItem>,
        maxResults: Int = 15
    ): List<ContentItem> = withContext(Dispatchers.Default) {
        val now = System.currentTimeMillis()

        // 1. Calculate Interaction Profile
        val genreScores = mutableMapOf<String, Double>()

        fun addGenreScore(category: String, score: Double) {
            val genres = splitGenres(category)
            for (genre in genres) {
                genreScores[genre] = (genreScores[genre] ?: 0.0) + score
            }
        }

        // 1.a Process Watch History
        for (progress in watchHistory) {
            val completionRatio = if (progress.durationMs > 0) {
                (progress.positionMs.toDouble() / progress.durationMs.toDouble()).coerceIn(0.0, 1.0)
            } else 0.0

            val completionScore = when {
                completionRatio < 0.1 -> 0.0
                completionRatio < 0.4 -> 0.3
                completionRatio < 0.75 -> 0.7
                else -> 1.2
            }

            if (completionScore > 0) {
                val daysAgo = TimeUnit.MILLISECONDS.toDays(now - progress.lastWatchedAt).toDouble().coerceAtLeast(0.0)
                val timeDecay = 0.5.pow(daysAgo / 30.0)

                val finalScore = completionScore * timeDecay
                addGenreScore(progress.category, finalScore)
            }
        }

        // 1.b Process Favorites
        val favoriteIds = favorites.map { it.id }.toSet()
        for (fav in favorites) {
            addGenreScore(fav.category, 1.5)
        }

        // 1.c Apply Negative Signal from Dismissed Items
        val dismissedIds = dismissed.map { it.id }.toSet()
        val dismissedUrls = dismissed.map { it.detailUrl }.toSet()
        for (dismiss in dismissed) {
            val genres = splitGenres(dismiss.category)
            for (genre in genres) {
                genreScores[genre] = (genreScores[genre] ?: 0.0) - 0.3
            }
        }

        val maxProfileScore = genreScores.values.maxOrNull() ?: 0.0
        if (maxProfileScore <= 0.0) {
            return@withContext emptyList()
        }

        // 2. Score Catalog Candidates
        val watchedUrls = watchHistory.filter { it.progressFraction > 0.1f }.map { it.contentDetailUrl }.toSet()

        val candidates = catalog.filter { item ->
            item.id !in favoriteIds &&
            item.detailUrl !in watchedUrls &&
            item.id !in dismissedIds &&
            item.detailUrl !in dismissedUrls
        }

        val scoredCandidates = candidates.mapNotNull { item ->
            val genres = splitGenres(item.category)
            if (genres.isEmpty()) return@mapNotNull null

            var totalScore = 0.0
            for (genre in genres) {
                totalScore += genreScores[genre] ?: 0.0
            }

            val normalizedScore = totalScore / genres.size

            if (normalizedScore > 0.0) {
                item to normalizedScore
            } else {
                null
            }
        }

        // 3. Sort and Return Top N
        scoredCandidates
            .sortedByDescending { it.second }
            .take(maxResults)
            .map { it.first }
    }

    private fun splitGenres(categoryRaw: String): List<String> {
        if (categoryRaw.isBlank()) return emptyList()
        return categoryRaw.split(Regex("[,/•&|]"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }


}
