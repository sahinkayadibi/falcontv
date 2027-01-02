package com.example.falcontv.data.voice

import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.scraper.ProviderContentMatcher
import java.text.Normalizer
import java.util.Locale

/**
 * Katman 1: Yerel, API anahtarsız (~0 ms) Türkçe sesli komut motoru.
 *
 * Eşleşme önceliği:
 * 1. Sabit uygulama / oynatıcı komutları
 * 2. Canlı TV kanal eşleşmesi (aktif `liveTvChannels` + `NOW ↔ FOX` alias)
 * 3. Canlı TV klasör eşleşmesi (`resolveFolderDisplayName` + ham `groupTitle`)
 * 4. VOD film / dizi niyeti (`ProviderContentMatcher` alaka skoru ile)
 */
object VoiceCommandRouter {

    private val COMBINING_MARKS_REGEX = Regex("""\p{InCombiningDiacriticalMarks}+""")
    private val APOSTROPHE_SUFFIX_REGEX = Regex("""['’`](?:yi|yı|yu|yü|ni|nı|nu|nü|i|ı|u|ü|ye|ya|e|a|de|da|te|ta|den|dan|ten|tan)\b""", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_REGEX = Regex("""[^a-z0-9\s]+""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    private val NUMBER_WORD_MAP = mapOf(
        "sifir" to "0",
        "bir" to "1",
        "iki" to "2",
        "uc" to "3",
        "dort" to "4",
        "bes" to "5",
        "alti" to "6",
        "yedi" to "7",
        "sekiz" to "8",
        "dokuz" to "9",
        "on" to "10"
    )

    private val FILLER_WORDS = setOf(
        "bana", "lutfen", "simdi", "hemen", "haydi", "hadi", "bi", "biraz",
        "ac", "acar", "misin", "musun", "acabilir", "izlet", "izletir",
        "izlemek", "istiyorum", "oynat", "oynatir", "goster", "gosterir",
        "git", "gec", "getir", "bul", "ara", "bak", "bakalim",
        "kanali", "kanalini", "kanal", "kanallar", "kanallari", "kanallarini",
        "filmi", "filmini", "film", "filmler", "filmleri",
        "dizisi", "dizisini", "dizi", "diziler", "dizileri",
        "klasoru", "klasorunu", "klasor", "kategorisi", "kategorisini", "kategori",
        "yayini", "yayinini", "canli", "televizyon", "tvde", "tv"
    )

    private val VOD_ACTION_WORDS = setOf(
        "ac", "izlet", "oynat", "ara", "bul", "goster", "film", "filmi", "filmini",
        "dizi", "dizisi", "dizisini", "izle", "izlemek"
    )

    private val FOLDER_HINT_WORDS = setOf(
        "kanallari", "kanallarini", "kanallar", "klasoru", "klasorunu", "klasor",
        "kategorisi", "kategorisini", "kategori", "grubu", "grubunu"
    )

    private val QUESTION_OR_RECOMMEND_PHRASES = listOf(
        "ne var", "ne izlesem", "ne onerirsin", "oner", "oneri", "tavsiye",
        "hangi mac", "mac var mi", "hangi film", "bu aksam", "su an",
        "simdi ne", "yayinda ne", "tvde ne", "tv de ne", "guzel bir", "iyi bir"
    )

    /**
     * Türkçe karakter duyarsız, apostrof/ek ve temel sayı eşlemesi uygulanmış normalizasyon.
     */
    fun normalizeTurkish(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutApostropheSuffix = APOSTROPHE_SUFFIX_REGEX.replace(raw.trim(), "")
        var s = withoutApostropheSuffix
            .replace('İ', 'i')
            .replace('I', 'i')
            .replace('ı', 'i')
            .replace('Ş', 's')
            .replace('ş', 's')
            .replace('Ğ', 'g')
            .replace('ğ', 'g')
            .replace('Ü', 'u')
            .replace('ü', 'u')
            .replace('Ö', 'o')
            .replace('ö', 'o')
            .replace('Ç', 'c')
            .replace('ç', 'c')
            .lowercase(Locale.ROOT)
        s = Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS_REGEX, "")
        s = NON_ALNUM_REGEX.replace(s, " ")
        s = MULTI_SPACE_REGEX.replace(s, " ").trim()
        return s
    }

    /**
     * "trt bir" -> "trt 1", "kanal iki" -> "kanal 2" gibi temel Türkçe sayı eşlemesi.
     */
    fun applyTurkishNumberMapping(normalizedText: String): String {
        if (normalizedText.isBlank()) return ""
        val tokens = normalizedText.split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ""
        return tokens.mapIndexed { idx, tok ->
            // "bir film öner" gibi cümle başı belgisiz sıfatı bozmamak için "bir" yalnızca kanal/sayı bağlamında dönüştürülür
            if (tok == "bir") {
                val prev = tokens.getOrNull(idx - 1)
                val next = tokens.getOrNull(idx + 1)
                val isChannelNumberContext = prev != null && (
                    prev in setOf("trt", "atv", "kanal", "tv", "spor", "sports", "bein", "ssport", "tivibu", "exxen", "bolum", "sezon") ||
                        next == null || next in setOf("ac", "izlet", "oynat", "kanali", "kanalini")
                    )
                if (isChannelNumberContext) "1" else tok
            } else {
                NUMBER_WORD_MAP[tok] ?: tok
            }
        }.joinToString(" ")
    }

    /**
     * Komut dolgu kelimelerini temizleyerek hedef varlığı (kanal/klasör/film adı) çıkarır.
     */
    fun extractCleanEntity(rawTranscript: String, keepTvWord: Boolean = false): String {
        val mapped = applyTurkishNumberMapping(normalizeTurkish(rawTranscript))
        if (mapped.isBlank()) return ""
        val tokens = mapped.split(' ').filter { it.isNotBlank() }
        val filtered = tokens.filter { token ->
            if (keepTvWord && token == "tv") return@filter true
            token !in FILLER_WORDS
        }
        return filtered.joinToString(" ").trim()
    }

    fun isQuestionOrRecommendationQuery(rawTranscript: String): Boolean {
        val norm = normalizeTurkish(rawTranscript)
        if (norm.isBlank()) return false
        return QUESTION_OR_RECOMMEND_PHRASES.any { norm.contains(it) }
    }

    fun isEpgRelevantQuery(rawTranscript: String): Boolean {
        val norm = normalizeTurkish(rawTranscript)
        if (norm.isBlank()) return false
        return norm.contains("su an") ||
            norm.contains("bu aksam") ||
            norm.contains("mac") ||
            norm.contains("tvde") ||
            norm.contains("tv de") ||
            norm.contains("yayin") ||
            norm.contains("kanal") ||
            norm.contains("program") ||
            norm.contains("haber") ||
            (norm.contains("film") && (norm.contains("hangi") || norm.contains("ne var") || norm.contains("tv")))
    }

    /**
     * Canlı TV klasör görünen adını `LiveTvTvGuide.resolveFolderDisplayName` ile uyumlu çözer.
     */
    fun resolveFolderDisplayName(
        rawGroupTitle: String,
        folderRenameMap: Map<String, String>
    ): String {
        if (DiscoveryCatalogs.isSystemLiveTvCategory(rawGroupTitle)) {
            return when (rawGroupTitle) {
                DiscoveryCatalogs.LIVE_TV_M3U_CATEGORY -> "M3U Listem"
                "Favoriler" -> "Favoriler"
                else -> rawGroupTitle
            }
        }
        val direct = folderRenameMap[rawGroupTitle]?.trim()
        if (!direct.isNullOrBlank()) return direct
        val normTarget = DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(rawGroupTitle)
        val fuzzy = folderRenameMap.entries.firstOrNull { (k, _) ->
            DiscoveryCatalogs.normalizeLiveTvOrderCategoryKey(k) == normTarget
        }?.value?.trim()
        if (!fuzzy.isNullOrBlank()) return fuzzy
        return rawGroupTitle
            .replace(Regex("""^(TR|UK|US|DE|FR|NL|EU)\s*[:|\-_/]\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { rawGroupTitle }
    }

    suspend fun route(
        transcript: String,
        liveTvChannels: List<LiveTvChannel>,
        liveTvCategories: List<String>,
        folderRenameMap: Map<String, String>,
        isPlayerCurrentlyActive: Boolean,
        searchVod: suspend (String) -> List<ContentItem>
    ): VoiceCommandResult {
        val trimmed = transcript.trim()
        if (trimmed.isBlank()) {
            return VoiceCommandResult.NoMatch("", "Sesli komut algılanamadı.")
        }

        val norm = normalizeTurkish(trimmed)
        if (norm.isBlank()) {
            return VoiceCommandResult.NoMatch(trimmed, "Sesli komut anlaşılamadı.")
        }

        // 1) Sabit uygulama ve oynatıcı komutları (en yüksek öncelik)
        matchFixedAppOrPlayerCommand(norm, isPlayerCurrentlyActive)?.let { return it }

        // Soru / EPG / öneri ifadelerini yerel eşleşmeye zorlamadan Katman 2'ye bırak
        val isOpenEndedQuestion = isQuestionOrRecommendationQuery(trimmed)

        // 2) Canlı TV kanal eşleşmesi (aktif liveTvChannels + NOW <-> FOX alias)
        val hasFolderHint = norm.split(' ').any { it in FOLDER_HINT_WORDS }
        if (!isOpenEndedQuestion && !hasFolderHint) {
            findBestLiveTvChannel(trimmed, liveTvChannels)?.let { channel ->
                return VoiceCommandResult.OpenChannel(
                    channel = channel,
                    displayMessage = "${channel.name} açılıyor..."
                )
            }
        }

        // 3) Canlı TV klasör eşleşmesi (resolveFolderDisplayName + ham groupTitle)
        if (!isOpenEndedQuestion) {
            findBestLiveTvFolder(trimmed, liveTvCategories, folderRenameMap)?.let { (rawFolder, displayName) ->
                return VoiceCommandResult.OpenFolder(
                    rawFolderName = rawFolder,
                    displayName = displayName,
                    displayMessage = "$displayName klasörü açılıyor..."
                )
            }
        }

        // Klasör ipucu olsa bile klasör eşleşmediyse son kez kanalları kontrol et
        if (!isOpenEndedQuestion && hasFolderHint) {
            findBestLiveTvChannel(trimmed, liveTvChannels)?.let { channel ->
                return VoiceCommandResult.OpenChannel(
                    channel = channel,
                    displayMessage = "${channel.name} açılıyor..."
                )
            }
        }

        // 4) VOD film / dizi niyeti ("aç / izlet / oynat / ara / film / dizi")
        if (!isOpenEndedQuestion) {
            val tokens = norm.split(' ').filter { it.isNotBlank() }
            val hasVodAction = tokens.any { it in VOD_ACTION_WORDS }
            val vodQuery = extractCleanEntity(trimmed, keepTvWord = false)
            if (vodQuery.length >= 2 && (hasVodAction || tokens.size in 1..5)) {
                val results = runCatching { searchVod(vodQuery) }.getOrDefault(emptyList())
                if (results.isNotEmpty()) {
                    val sorted = ProviderContentMatcher.filterAndSortByRelevance(results, vodQuery)
                        .ifEmpty { results }
                    val top = sorted.first()
                    val topScore = ProviderContentMatcher.scoreSearchRelevance(top, vodQuery)
                    val secondScore = sorted.getOrNull(1)?.let {
                        ProviderContentMatcher.scoreSearchRelevance(it, vodQuery)
                    } ?: 0
                    val exactTitleMatch = normalizeTurkish(top.title) == normalizeTurkish(vodQuery) ||
                        (!top.originalTitle.isNullOrBlank() && normalizeTurkish(top.originalTitle) == normalizeTurkish(vodQuery))

                    val isStrongSingleMatch = sorted.size == 1 ||
                        exactTitleMatch ||
                        (topScore >= 90 && (topScore - secondScore) >= 15)

                    return if (isStrongSingleMatch) {
                        VoiceCommandResult.OpenVod(
                            query = vodQuery,
                            directItem = top,
                            results = sorted,
                            displayMessage = "${top.title} açılıyor..."
                        )
                    } else {
                        VoiceCommandResult.OpenVod(
                            query = vodQuery,
                            directItem = null,
                            results = sorted,
                            displayMessage = "\"$vodQuery\" için ${sorted.size} sonuç bulundu."
                        )
                    }
                }
            }
        }

        return VoiceCommandResult.NoMatch(
            transcript = trimmed,
            reason = "\"$trimmed\" için yerel eşleşme bulunamadı."
        )
    }

    private fun matchFixedAppOrPlayerCommand(
        norm: String,
        isPlayerCurrentlyActive: Boolean
    ): VoiceCommandResult? {
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        val compact = norm.replace(" ", "")

        // Oynatıcı kontrolleri
        if (norm.contains("sonraki kanal") || norm.contains("kanal ileri") || norm.contains("bir sonraki kanal") || norm == "sonraki") {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.NEXT_CHANNEL, "Sonraki kanala geçiliyor...")
        }
        if (norm.contains("onceki kanal") || norm.contains("kanal geri") || norm.contains("bir onceki kanal") || norm == "onceki") {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.PREVIOUS_CHANNEL, "Önceki kanala geçiliyor...")
        }
        if (norm == "sessiz" || norm.contains("sessize al") || norm.contains("sesi kapat") || norm.contains("ses kapat") || norm == "sustur") {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.MUTE, "Ses kapatılıyor...")
        }
        if (norm.contains("sesi ac") || norm.contains("ses ac") || norm.contains("sessizden cik")) {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.UNMUTE, "Ses açılıyor...")
        }
        if (norm == "duraklat" || norm == "durdur" || norm.contains("videoyu durdur") || norm.contains("yayini durdur") || norm.contains("duraklat")) {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.PAUSE, "Oynatma duraklatılıyor...")
        }
        if (norm.contains("kaldigim yerden") || norm.contains("izlemeye devam")) {
            return VoiceCommandResult.PlayerAction(VoicePlayerAction.CONTINUE_WATCHING, "Kaldığınız yerden devam ediliyor...")
        }
        if (norm == "devam" || norm == "devam et" || norm == "oynat" || norm.contains("oynatmaya devam")) {
            return if (isPlayerCurrentlyActive) {
                VoiceCommandResult.PlayerAction(VoicePlayerAction.RESUME, "Oynatma devam ediyor...")
            } else {
                VoiceCommandResult.PlayerAction(VoicePlayerAction.CONTINUE_WATCHING, "Kaldığınız yerden devam ediliyor...")
            }
        }

        // Uygulama sekme / liste navigasyonu (yalnızca kısa ve doğrudan niyetlerde)
        if (tokens.size <= 4) {
            when {
                norm == "favoriler" || norm == "favorilerim" || norm.startsWith("favoriler") ||
                    norm == "favorileri ac" || norm == "favorilere git" || norm == "favorileri goster" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.MY_LIST,
                        myListSection = MyListSection.FAVORITES,
                        displayMessage = "Favoriler açılıyor..."
                    )

                norm == "listem" || norm == "listemi ac" || norm == "listeye git" || norm == "listemi goster" ||
                    norm.startsWith("kaydettiklerim") || norm.startsWith("izleme listem") ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.MY_LIST,
                        myListSection = MyListSection.SAVED,
                        displayMessage = "Listem açılıyor..."
                    )

                norm == "indirilenler" || norm == "indirdiklerim" || norm == "indirilenleri ac" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.MY_LIST,
                        myListSection = MyListSection.DOWNLOADS,
                        displayMessage = "İndirilenler açılıyor..."
                    )

                norm == "canli tv" || norm == "canli tv ac" || norm == "canli tvye git" ||
                    norm == "canli tvyi ac" || norm == "televizyon" || norm == "televizyonu ac" ||
                    compact == "canlitv" || compact == "canlitvac" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.LIVE_TV,
                        displayMessage = "Canlı TV açılıyor..."
                    )

                norm == "ayarlar" || norm == "ayarlari ac" || norm == "ayarlara git" || norm == "ayarlari goster" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.SETTINGS,
                        displayMessage = "Ayarlar açılıyor..."
                    )

                norm == "ana sayfa" || norm == "anasayfa" || norm == "ana sayfaya git" ||
                    norm == "anasayfaya git" || norm == "ana sayfayi ac" || norm == "anasayfayi ac" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.HOME,
                        displayMessage = "Ana Sayfa açılıyor..."
                    )

                norm == "kesfet" || norm == "kesfeti ac" || norm == "kesfete git" || norm == "kesfet ac" ->
                    return VoiceCommandResult.NavigateTab(
                        tab = BottomNavTab.DISCOVER,
                        displayMessage = "Keşfet açılıyor..."
                    )
            }
        }

        return null
    }

    /**
     * Aktif `liveTvChannels` listesinde Türkçe normalizasyon, temel sayı eşlemesi ve
     * `LiveTvEpgManager.normalizeChannelName` (`NOW ↔ FOX`) ile en güçlü kanalı bulur.
     */
    fun findBestLiveTvChannel(
        rawQuery: String,
        channels: List<LiveTvChannel>
    ): LiveTvChannel? {
        if (rawQuery.isBlank() || channels.isEmpty()) return null

        val entityKeepTv = extractCleanEntity(rawQuery, keepTvWord = true)
        val entityNoTv = extractCleanEntity(rawQuery, keepTvWord = false)
        val rawMapped = applyTurkishNumberMapping(normalizeTurkish(rawQuery))

        val candidateQueries = linkedSetOf<String>()
        fun addVariants(s: String) {
            if (s.isBlank()) return
            candidateQueries.add(s)
            val epgNorm = LiveTvEpgManager.normalizeChannelName(s)
            if (epgNorm.isNotBlank()) candidateQueries.add(epgNorm)
            // Son harf Türkçe belirtme eki düşürme (ör. "atvyi" -> "atv", "ntvyi" -> "ntv", "showu" -> "show", "stari" -> "star")
            val strippedSuffix = stripAccusativeSuffix(s)
            if (strippedSuffix.length >= 2 && strippedSuffix != s) {
                candidateQueries.add(strippedSuffix)
                val epgStripped = LiveTvEpgManager.normalizeChannelName(strippedSuffix)
                if (epgStripped.isNotBlank()) candidateQueries.add(epgStripped)
            }
        }

        addVariants(entityKeepTv)
        addVariants(entityNoTv)
        if (rawMapped.split(' ').size <= 3) {
            addVariants(rawMapped)
        }

        val validQueries = candidateQueries.filter { it.length >= 2 }
        if (validQueries.isEmpty()) return null

        var bestChannel: LiveTvChannel? = null
        var bestScore = 0

        for (channel in channels) {
            val chNorm = LiveTvEpgManager.normalizeChannelName(channel.name)
            val chRawNorm = applyTurkishNumberMapping(normalizeTurkish(channel.name))
            val chCompact = chNorm.replace(" ", "")
            val chRawCompact = chRawNorm.replace(" ", "")
            val chTokens = chNorm.split(' ').filter { it.isNotBlank() }

            var channelBest = 0
            for (q in validQueries) {
                val qNorm = LiveTvEpgManager.normalizeChannelName(q).ifBlank { q }
                val qCompact = qNorm.replace(" ", "")
                val qTokens = qNorm.split(' ').filter { it.isNotBlank() }

                val score = when {
                    qNorm == chNorm || qNorm == chRawNorm -> 120
                    qCompact.length >= 3 && (qCompact == chCompact || qCompact == chRawCompact) -> 115
                    // "now" -> "fox" alias (LiveTvEpgManager her ikisini "fox" yapar)
                    qCompact.length >= 2 && chCompact == qCompact -> 112
                    qTokens.isNotEmpty() && chTokens.isNotEmpty() && qTokens == chTokens -> 110
                    qCompact.length >= 4 && chCompact.startsWith(qCompact) && (chCompact.length - qCompact.length) <= 4 -> 92
                    qTokens.size >= 2 && qTokens.all { it in chTokens } -> {
                        val extra = (chTokens.size - qTokens.size).coerceAtLeast(0)
                        (96 - extra * 8).coerceAtLeast(70)
                    }
                    qNorm.length >= 4 && chNorm.contains(qNorm) && (chTokens.size <= qTokens.size + 1) -> 84
                    else -> 0
                }
                if (score > channelBest) channelBest = score
            }

            if (channelBest > bestScore) {
                bestScore = channelBest
                bestChannel = channel
            }
        }

        return if (bestScore >= 82) bestChannel else null
    }

    /**
     * Aktif Canlı TV klasörlerinde (`resolveFolderDisplayName` ve ham `groupTitle`) eşleşme arar.
     */
    fun findBestLiveTvFolder(
        rawQuery: String,
        categories: List<String>,
        folderRenameMap: Map<String, String>
    ): Pair<String, String>? {
        if (rawQuery.isBlank() || categories.isEmpty()) return null
        val cleanEntity = extractCleanEntity(rawQuery, keepTvWord = false)
        val normFull = normalizeTurkish(rawQuery)
        val queries = linkedSetOf<String>().apply {
            if (cleanEntity.length >= 2) {
                add(cleanEntity)
                val stripped = stripAccusativeSuffix(cleanEntity)
                if (stripped.length >= 2) add(stripped)
            }
            if (normFull.length >= 2 && normFull.split(' ').size <= 3) {
                add(normFull)
            }
        }
        if (queries.isEmpty()) return null

        val hasFolderHint = normFull.split(' ').any { it in FOLDER_HINT_WORDS }
        var bestMatch: Pair<String, String>? = null
        var bestScore = 0

        for (rawCat in categories) {
            if (rawCat == "Tümü") continue
            val displayName = resolveFolderDisplayName(rawCat, folderRenameMap)
            val candidates = linkedSetOf(
                normalizeTurkish(displayName),
                normalizeTurkish(rawCat)
            ).filter { it.isNotBlank() }

            var catBest = 0
            for (q in queries) {
                val qCompact = q.replace(" ", "")
                val qTokens = q.split(' ').filter { it.isNotBlank() }
                for (c in candidates) {
                    val cCompact = c.replace(" ", "")
                    val cTokens = c.split(' ').filter { it.isNotBlank() }
                    val score = when {
                        q == c -> 115
                        qCompact.length >= 3 && qCompact == cCompact -> 110
                        hasFolderHint && qTokens.isNotEmpty() && qTokens.all { qt ->
                            cTokens.any { ct -> ct == qt || (qt.length >= 4 && ct.startsWith(qt)) }
                        } -> 95
                        hasFolderHint && qCompact.length >= 4 && cCompact.contains(qCompact) -> 88
                        !hasFolderHint && qTokens.size == 1 && q.length >= 4 && cTokens.any { it == q } -> 102
                        else -> 0
                    }
                    if (score > catBest) catBest = score
                }
            }

            if (catBest > bestScore) {
                bestScore = catBest
                bestMatch = rawCat to displayName
            }
        }

        val threshold = if (hasFolderHint) 85 else 100
        return if (bestScore >= threshold) bestMatch else null
    }

    private fun stripAccusativeSuffix(word: String): String {
        if (word.length < 4) return word
        val suffixes = listOf("ini", "unu", "yi", "yu", "ni", "nu", "si", "su", "i", "u")
        for (suffix in suffixes) {
            if (word.endsWith(suffix) && word.length - suffix.length >= 3) {
                return word.removeSuffix(suffix)
            }
        }
        return word
    }
}
