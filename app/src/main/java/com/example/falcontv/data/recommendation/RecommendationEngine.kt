package com.example.falcontv.data.recommendation

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DismissedItem
import com.example.falcontv.data.model.WatchProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.pow

object RecommendationEngine {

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
            // Favorites get a flat +1.5 bonus. We assume it's recent for simplicity or just apply full weight.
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

        // If no positive signal exists, return empty (don't show "For You" row)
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

            // Normalize by genre count so multi-genre items don't artificially dominate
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
        // Split by common delimiters like comma, slash, bullet, or ampersand
        return categoryRaw.split(Regex("[,/•&|]"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }
}