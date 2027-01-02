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

    private val SEARCH_STOPWORDS = setOf(
        "bir", "ve", "ile", "de", "da", "bu", "su", "o", "mi", "mu", "ne", "en", "ki", "ya",
        "the", "of", "in", "to", "a", "an", "and", "or", "for", "on", "at", "by", "from", "is", "it", "as",
        "la", "le", "el", "di"
    )

    fun normalizeForFilter(input: String): String = normalizeText(input)

    fun scoreSearchRelevance(item: ContentItem, query: String): Int {
        return scoreSearchRelevance(
            title = item.title,
            originalTitle = item.originalTitle,
            query = query
        )
    }

    fun scoreSearchRelevance(
        title: String,
        originalTitle: String?,
        query: String
    ): Int {
        val normQuery = normalizeText(stripYearAndTags(query))
        if (normQuery.isBlank()) return 0

        val allQueryTokens = normQuery.split(' ').filter { it.isNotBlank() }
        if (allQueryTokens.isEmpty()) return 0

        val meaningfulQueryTokens = allQueryTokens.filter { it.length >= 2 && it !in SEARCH_STOPWORDS }
        val queryWithoutArticle = stripLeadingArticle(normQuery)
        val compactQuery = normQuery.replace(" ", "")

        val candidateVariants = linkedSetOf<String>()
        fun addTitleVariants(raw: String?) {
            if (raw.isNullOrBlank()) return
            val fullNorm = normalizeText(stripYearAndTags(raw))
            if (fullNorm.isNotBlank()) {
                candidateVariants.add(fullNorm)
                val noArt = stripLeadingArticle(fullNorm)
                if (noArt.isNotBlank()) candidateVariants.add(noArt)
            }
            raw.split(Regex("""\s+[-/|:]\s+"""))
                .map { normalizeText(stripYearAndTags(it)) }
                .filter { it.isNotBlank() }
                .forEach { part ->
                    candidateVariants.add(part)
                    val noArt = stripLeadingArticle(part)
                    if (noArt.isNotBlank()) candidateVariants.add(noArt)
                }
        }
        addTitleVariants(title)
        addTitleVariants(originalTitle)
        if (candidateVariants.isEmpty()) return 0

        var bestScore = 0
        for (c in candidateVariants) {
            val cTokens = c.split(' ').filter { it.isNotBlank() }
            if (cTokens.isEmpty()) continue
            val cMeaningful = cTokens.filter { it.length >= 2 && it !in SEARCH_STOPWORDS }

            // (a) Exact title match
            if (c == normQuery) {
                if (1000 > bestScore) bestScore = 1000
                continue
            }
            if (queryWithoutArticle.length >= 3 && c == queryWithoutArticle) {
                if (960 > bestScore) bestScore = 960
                continue
            }

            // If query consists ONLY of stopwords/very short words, require strict whole-phrase match only
            if (meaningfulQueryTokens.isEmpty()) {
                val phraseScore = when {
                    c.startsWith("$normQuery ") -> 800
                    " $c ".contains(" $normQuery ") -> 700
                    else -> 0
                }
                if (phraseScore > bestScore) bestScore = phraseScore
                continue
            }

            // All tokens identical as a set
            if (allQueryTokens.toSet() == cTokens.toSet() && cTokens.size == allQueryTokens.size) {
                if (920 > bestScore) bestScore = 920
                continue
            }

            // (b) Exact phrase prefix or whole-word phrase containment
            var candidateScore = when {
                c.startsWith("$normQuery ") -> 860
                " $c ".contains(" $normQuery ") -> 790
                queryWithoutArticle.length >= 4 && c.startsWith("$queryWithoutArticle ") -> 820
                queryWithoutArticle.length >= 4 && " $c ".contains(" $queryWithoutArticle ") -> 750
                else -> 0
            }

            // Compact (spaceless) match for merged/split words (e.g. "spiderman" vs "spider man")
            if (candidateScore == 0 && compactQuery.length >= 5) {
                val compactCandidate = c.replace(" ", "")
                candidateScore = when {
                    compactCandidate == compactQuery -> 880
                    compactCandidate.startsWith(compactQuery) -> 680
                    abs(compactCandidate.length - compactQuery.length) <= 2 -> {
                        val maxDist = if (compactQuery.length >= 8) 2 else 1
                        val dist = boundedLevenshtein(compactQuery, compactCandidate, maxDist)
                        if (dist <= maxDist) 460 - (dist * 40) else 0
                    }
                    else -> 0
                }
            }

            // (c) & (d) Meaningful-word matching (with prefix & typo-tolerant Levenshtein)
            val tokenPool = if (cMeaningful.isNotEmpty()) cMeaningful else cTokens
            if (meaningfulQueryTokens.size == 1) {
                val qt = meaningfulQueryTokens[0]
                val singleTokenScore = when {
                    cTokens.any { it == qt } -> 660
                    c.startsWith(qt) && qt.length >= 3 -> 620
                    qt.length >= 3 && tokenPool.any { it.startsWith(qt) } -> 560
                    qt.length >= 4 && tokenPool.any { ct ->
                        val maxDist = if (qt.length >= 7) 2 else 1
                        abs(ct.length - qt.length) <= maxDist &&
                            boundedLevenshtein(qt, ct, maxDist) <= maxDist
                    } -> 420
                    qt.length >= 5 && tokenPool.any { it.contains(qt) } -> 260
                    else -> 0
                }
                if (singleTokenScore > candidateScore) candidateScore = singleTokenScore
            } else {
                var matchedCount = 0
                var exactMatchCount = 0
                var totalWeight = 0.0

                for (qt in meaningfulQueryTokens) {
                    val weight = matchSingleTokenStrength(qt, tokenPool)
                    if (weight > 0.0) {
                        matchedCount++
                        totalWeight += weight
                        if (weight >= 0.99) exactMatchCount++
                    }
                }

                val ratio = matchedCount.toDouble() / meaningfulQueryTokens.size.toDouble()
                val multiScore = when {
                    // (c) All meaningful words matched
                    matchedCount == meaningfulQueryTokens.size -> {
                        val avgWeight = totalWeight / meaningfulQueryTokens.size.toDouble()
                        val extraWords = (cMeaningful.size - matchedCount).coerceAtLeast(0)
                        val extraPenalty = (extraWords * 6).coerceAtMost(80)
                        val exactBonus = if (exactMatchCount == meaningfulQueryTokens.size) 70 else 0
                        (560 + (avgWeight * 100).toInt() + exactBonus - extraPenalty).coerceAtLeast(420)
                    }
                    // (d) High ratio (>= 65%) of meaningful words for 3+ meaningful-word queries
                    meaningfulQueryTokens.size >= 3 && ratio >= 0.65 && totalWeight / meaningfulQueryTokens.size >= 0.60 -> {
                        val extraWords = (cMeaningful.size - matchedCount).coerceAtLeast(0)
                        val extraPenalty = (extraWords * 10).coerceAtMost(100)
                        (260 + (ratio * 180).toInt() - extraPenalty).coerceAtLeast(180)
                    }
                    else -> 0
                }
                if (multiScore > candidateScore) candidateScore = multiScore
            }

            if (candidateScore > bestScore) bestScore = candidateScore
        }

        return bestScore
    }

    fun filterAndSortByRelevance(
        items: List<ContentItem>,
        query: String
    ): List<ContentItem> {
        val trimmed = query.trim()
        if (trimmed.isBlank() || items.isEmpty()) return emptyList()

        return items.mapIndexedNotNull { index, item ->
            val score = scoreSearchRelevance(item, trimmed)
            if (score > 0) Triple(item, score, index) else null
        }
            .sortedWith(
                compareByDescending<Triple<ContentItem, Int, Int>> { it.second }
                    .thenByDescending { it.first.detailUrl.startsWith("tmdb://", ignoreCase = true) }
                    .thenBy { it.third }
            )
            .map { it.first }
    }

    private fun matchSingleTokenStrength(qToken: String, candidateTokens: List<String>): Double {
        var best = 0.0
        for (ct in candidateTokens) {
            if (ct == qToken) return 1.0
            if (qToken.length >= 3 && ct.startsWith(qToken)) {
                if (0.85 > best) best = 0.85
                continue
            }
            if (ct.length >= 4 && qToken.startsWith(ct) && (qToken.length - ct.length) <= 2) {
                if (0.75 > best) best = 0.75
                continue
            }
            if (qToken.length >= 4) {
                val maxDist = if (qToken.length >= 7) 2 else 1
                if (abs(ct.length - qToken.length) <= maxDist) {
                    val dist = boundedLevenshtein(qToken, ct, maxDist)
                    if (dist <= maxDist) {
                        val s = if (dist == 1) 0.78 else 0.70
                        if (s > best) best = s
                    }
                }
            }
        }
        return best
    }

    private fun boundedLevenshtein(a: String, b: String, maxDistance: Int): Int {
        val n = a.length
        val m = b.length
        if (abs(n - m) > maxDistance) return maxDistance + 1
        if (n == 0) return m
        if (m == 0) return n

        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)
        for (i in 1..n) {
            curr[0] = i
            var rowMin = curr[0]
            val ca = a[i - 1]
            for (j in 1..m) {
                val cost = if (ca == b[j - 1]) 0 else 1
                val v = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost
                )
                curr[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[m]
    }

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
        providerItems: List<ContentItem>,
        query: String? = null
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
        return if (!query.isNullOrBlank()) {
            filterAndSortByRelevance(merged, query)
        } else {
            merged
        }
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
