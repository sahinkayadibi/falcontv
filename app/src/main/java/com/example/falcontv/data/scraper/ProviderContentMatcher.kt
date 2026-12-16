package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentItem
import java.util.Locale
import kotlin.math.abs

object ProviderContentMatcher {

    private val YEAR_REGEX = Regex("""\b((?:19|20)\d{2})\b""")
    private val SEQUEL_TOKEN_REGEX = Regex("""^(?:[2-9]|ii|iii|iv|v|part|bolum|reloaded|revolutions|resurrections)$""")

    fun findBestMatch(
        candidates: List<ContentItem>,
        title: String,
        originalTitle: String = "",
        year: String = "",
        expectSeries: Boolean = false
    ): ContentItem? {
        val queryVariants = buildQueryVariants(title, originalTitle)
        if (queryVariants.isEmpty() || candidates.isEmpty()) return null

        val expectedYear = YEAR_REGEX.find(year)?.groupValues?.getOrNull(1)?.toIntOrNull()

        var bestItem: ContentItem? = null
        var bestScore = Int.MIN_VALUE

        for (candidate in candidates) {
            if (!candidate.detailUrl.startsWith("http", ignoreCase = true) &&
                !InatBoxScraper.isInatBoxUrl(candidate.detailUrl)
            ) continue
            val score = scoreCandidate(candidate, queryVariants, expectedYear, expectSeries)
            if (score > bestScore) {
                bestScore = score
                bestItem = candidate
            }
        }

        return if (bestScore >= 55) bestItem else null
    }

    fun buildSearchQueries(title: String, originalTitle: String): List<String> {
        val cleanedPrimary = stripYearAndTags(title)
        val cleanedOriginal = stripYearAndTags(originalTitle)
        return listOf(cleanedOriginal, cleanedPrimary)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinctBy { normalizeText(it) }
    }

    private fun buildQueryVariants(title: String, originalTitle: String): List<String> {
        val raw = listOf(title, originalTitle)
            .map { stripYearAndTags(it) }
            .filter { it.isNotBlank() }

        val variants = linkedSetOf<String>()
        for (item in raw) {
            val norm = normalizeText(item)
            if (norm.isNotBlank()) variants.add(norm)
            val withoutArticle = stripLeadingArticle(norm)
            if (withoutArticle.isNotBlank()) variants.add(withoutArticle)
        }
        return variants.toList()
    }

    private fun scoreCandidate(
        candidate: ContentItem,
        queryVariants: List<String>,
        expectedYear: Int?,
        expectSeries: Boolean
    ): Int {
        val rawParts = candidate.title
            .split(Regex("""\s+[-/|]\s+"""))
            .map { stripYearAndTags(it) }
            .filter { it.isNotBlank() }
        val candidateVariants = linkedSetOf<String>()
        val fullNorm = normalizeText(stripYearAndTags(candidate.title))
        if (fullNorm.isNotBlank()) {
            candidateVariants.add(fullNorm)
            candidateVariants.add(stripLeadingArticle(fullNorm))
        }
        for (part in rawParts) {
            val norm = normalizeText(part)
            if (norm.isNotBlank()) {
                candidateVariants.add(norm)
                candidateVariants.add(stripLeadingArticle(norm))
            }
        }

        var titleScore = 0
        for (q in queryVariants) {
            val qTokens = tokenize(q)
            for (c in candidateVariants) {
                val cTokens = tokenize(c)
                if (q.isBlank() || c.isBlank()) continue

                val score = when {
                    q == c -> 100
                    qTokens.isNotEmpty() && qTokens == cTokens -> 92
                    q.length >= 4 && (c.contains(q) || q.contains(c)) -> {
                        val extraCandidateTokens = cTokens - qTokens
                        val hasUnexpectedSequel = extraCandidateTokens.any { SEQUEL_TOKEN_REGEX.matches(it) }
                        val extraWordPenalty = (extraCandidateTokens.size * 8).coerceAtMost(28)
                        val sequelPenalty = if (hasUnexpectedSequel) 25 else 0
                        (82 - extraWordPenalty - sequelPenalty).coerceAtLeast(35)
                    }
                    qTokens.isNotEmpty() && cTokens.isNotEmpty() -> {
                        val common = qTokens.intersect(cTokens).size
                        val coverage = common.toDouble() / qTokens.size.toDouble()
                        if (coverage >= 0.75) {
                            val extraPenalty = ((cTokens.size - common).coerceAtLeast(0) * 8).coerceAtMost(24)
                            (68 - extraPenalty).coerceAtLeast(30)
                        } else {
                            0
                        }
                    }
                    else -> 0
                }
                if (score > titleScore) titleScore = score
            }
        }

        if (titleScore < 50) return titleScore

        var total = titleScore

        val candidateYear = YEAR_REGEX.find(candidate.year)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: YEAR_REGEX.find(candidate.title)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (expectedYear != null && candidateYear != null) {
            val diff = abs(expectedYear - candidateYear)
            total += when {
                diff == 0 -> 25
                diff == 1 -> 10
                else -> -15
            }
        }

        val catLower = candidate.category.lowercase(Locale.ROOT)
        val urlLower = candidate.detailUrl.lowercase(Locale.ROOT)
        val isMixedPlatform = InatBoxScraper.isInatBoxUrl(candidate.detailUrl) &&
            catLower in setOf("netflix", "disney+", "amazon prime", "hbo max", "exxen", "gain", "tabii")
        val candidateExplicitlySeries = urlLower.contains("/dizi/") ||
            urlLower.contains("/diziler/") ||
            urlLower.contains("/series/") ||
            urlLower.contains("/tv/") ||
            urlLower.contains("-sezon") ||
            candidate.category.equals("Dizi", ignoreCase = true) ||
            catLower.contains("dizi") ||
            catLower.contains("series")
        val candidateExplicitlyMovie = !candidateExplicitlySeries && (
            urlLower.contains("/film/") ||
                urlLower.contains("/filmler/") ||
                urlLower.contains("/movie/") ||
                urlLower.contains("/movies/") ||
                candidate.category.equals("Film", ignoreCase = true)
            )
        total += when {
            isMixedPlatform -> 10
            expectSeries && candidateExplicitlySeries -> 20
            !expectSeries && candidateExplicitlyMovie -> 20
            expectSeries && candidateExplicitlyMovie -> -30
            !expectSeries && candidateExplicitlySeries -> -30
            else -> 5 // Neutral custom-site root slug (e.g. /gassal/ with category = providerName)
        }

        return total
    }

    private fun stripYearAndTags(input: String): String {
        return input
            .replace(Regex("""\(\s*(?:19|20)\d{2}\s*\)"""), " ")
            .replace(Regex("""(?i)\b(?:full\s*hd|hd\s*film|film\s*izle|dizi\s*izle|izle|türkçe\s*dublaj|turkce\s*dublaj|türkçe\s*altyazılı|turkce\s*altyazili)\b"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun normalizeForFilter(input: String): String = normalizeText(input)

    fun isSeriesContent(item: ContentItem): Boolean {
        val catLower = item.category.lowercase(Locale.ROOT)
        return item.detailUrl.startsWith("tmdb://tv/", ignoreCase = true) ||
            item.detailUrl.contains("/dizi/", ignoreCase = true) ||
            item.detailUrl.contains("/diziler/", ignoreCase = true) ||
            catLower.contains("dizi") ||
            catLower.contains("series") ||
            catLower == "tv"
    }

    fun mergeGlobalSearchResults(
        tmdbItems: List<ContentItem>,
        providerItems: List<ContentItem>
    ): List<ContentItem> {
        val merged = mutableListOf<ContentItem>()
        val seenUrls = mutableSetOf<String>()
        val seenKeys = mutableSetOf<Pair<String, Boolean>>()

        fun addIfNew(item: ContentItem, dedupeByTitleKey: Boolean) {
            val urlKey = item.detailUrl.trim().lowercase(Locale.ROOT)
            if (urlKey.isBlank() || !seenUrls.add(urlKey)) return
            val titleKey = normalizeText(stripYearAndTags(item.title))
            val seriesFlag = isSeriesContent(item)
            if (dedupeByTitleKey && titleKey.isNotBlank() && (titleKey to seriesFlag) in seenKeys) {
                return
            }
            if (titleKey.isNotBlank()) {
                seenKeys.add(titleKey to seriesFlag)
            }
            merged.add(item)
        }

        tmdbItems.forEach { addIfNew(it, dedupeByTitleKey = false) }
        providerItems.forEach { addIfNew(it, dedupeByTitleKey = true) }
        return merged
    }

    internal fun normalizeText(input: String): String {
        val mapped = buildString(input.length) {
            for (rawCh in input) {
                if (Character.getType(rawCh) == Character.NON_SPACING_MARK.toInt()) continue
                when (rawCh) {
                    'İ', 'I', 'ı' -> append('i')
                    else -> when (val ch = rawCh.lowercaseChar()) {
                        'ı', 'İ', 'î', 'ï', 'í', 'ì' -> append('i')
                        'ğ' -> append('g')
                        'ü', 'û', 'ú', 'ù' -> append('u')
                        'ş' -> append('s')
                        'ö', 'ô', 'ó', 'ò' -> append('o')
                        'ç' -> append('c')
                        'á', 'à', 'â', 'ä', 'ã' -> append('a')
                        'é', 'è', 'ê', 'ë' -> append('e')
                        'ñ' -> append('n')
                        else -> if (ch.isLetterOrDigit() || ch == ' ') append(ch) else append(' ')
                    }
                }
            }
        }
        return mapped.replace(Regex("""\s+"""), " ").trim()
    }

    private fun stripLeadingArticle(normalized: String): String {
        return normalized
            .removePrefix("the ")
            .removePrefix("a ")
            .removePrefix("an ")
            .trim()
    }

    private fun tokenize(normalized: String): Set<String> {
        return normalized.split(' ')
            .filter { it.isNotBlank() && it !in setOf("the", "a", "an", "ve", "and") }
            .toSet()
    }
}
