package com.example.falcontv.data.voice

import android.util.Log
import com.example.falcontv.data.model.BottomNavTab
import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.DiscoveryCatalogs
import com.example.falcontv.data.model.KidsContentFilter
import com.example.falcontv.data.model.LiveTvChannel
import com.example.falcontv.data.model.MyListSection
import com.example.falcontv.data.parser.ChannelEpgInfo
import com.example.falcontv.data.parser.LiveTvEpgManager
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Katman 2: Opsiyonel Gemini Akıllı Yedek servisi.
 *
 * Yalnızca `voiceGeminiFallbackEnabled == true` VE `AiSettingsRepository` API anahtarı boş değilse
 * VE Katman 1 (`VoiceCommandRouter`) `NoMatch` döndüğünde çağrılır.
 * API anahtarı HTTP başlığında (`x-goog-api-key`) gönderilir ve ASLA loglanmaz.
 */
class VoiceGeminiFallbackService(
    private val gson: Gson = Gson()
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .build()

    private data class GeminiIntentPayload(
        val action: String = "NONE",
        val channel: String = "",
        val query: String = "",
        val folder: String = "",
        val tab: String = "",
        val titles: List<String> = emptyList(),
        val reply: String = ""
    )

    suspend fun analyzeAndVerify(
        transcript: String,
        apiKey: String,
        liveTvChannels: List<LiveTvChannel>,
        liveTvCategories: List<String>,
        folderRenameMap: Map<String, String>,
        epgMap: Map<String, ChannelEpgInfo>,
        isKidsMode: Boolean,
        searchVod: suspend (String) -> List<ContentItem>
    ): VoiceCommandResult = withContext(Dispatchers.IO) {
        val cleanTranscript = transcript.trim()
        val trimmedKey = apiKey.trim()
        if (cleanTranscript.isBlank()) {
            return@withContext VoiceCommandResult.NoMatch("", "Sesli komut boş.")
        }
        if (trimmedKey.isBlank()) {
            return@withContext VoiceCommandResult.Error(
                "Gemini API anahtarı kayıtlı değil. Ayarlar > Sesli Asistan bölümünden ekleyin."
            )
        }

        val promptText = buildPrompt(
            transcript = cleanTranscript,
            liveTvChannels = liveTvChannels,
            liveTvCategories = liveTvCategories,
            folderRenameMap = folderRenameMap,
            epgMap = epgMap,
            isKidsMode = isKidsMode
        )

        val rawResponseJson = try {
            withTimeout(REQUEST_TIMEOUT_MS) {
                executeGeminiRequest(apiKey = trimmedKey, promptText = promptText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            return@withContext VoiceCommandResult.Error(
                "Gemini yanıt zaman aşımına uğradı (8 sn). Lütfen tekrar deneyin."
            )
        } catch (_: SocketTimeoutException) {
            return@withContext VoiceCommandResult.Error(
                "Gemini sunucusu zaman aşımına uğradı. İnternet bağlantınızı kontrol edin."
            )
        } catch (_: UnknownHostException) {
            return@withContext VoiceCommandResult.Error(
                "İnternet bağlantısı yok veya Gemini sunucusuna ulaşılamadı."
            )
        } catch (e: GeminiHttpException) {
            val userMsg = when (e.statusCode) {
                400 -> "Gemini isteği geçersiz (HTTP 400). Model veya anahtar ayarını kontrol edin."
                401, 403 -> "Gemini API anahtarı geçersiz veya yetkisiz (HTTP ${e.statusCode})."
                404 -> "Gemini modeli ($DEFAULT_VOICE_GEMINI_MODEL) şu an bu hesapta kullanılamıyor (HTTP 404)."
                429 -> "Gemini API kullanım limiti/kotası doldu (HTTP 429). Kısa süre sonra tekrar deneyin."
                in 500..599 -> "Gemini servisi geçici olarak yanıt vermiyor (HTTP ${e.statusCode})."
                else -> "Gemini isteği başarısız oldu (HTTP ${e.statusCode})."
            }
            return@withContext VoiceCommandResult.Error(userMsg)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini fallback request failed: ${e.javaClass.simpleName}")
            return@withContext VoiceCommandResult.Error(
                "Gemini bağlantısında hata oluştu. Lütfen tekrar deneyin."
            )
        }

        val parsed = parseGeminiIntent(rawResponseJson)
            ?: return@withContext VoiceCommandResult.Error(
                "Gemini yanıtı çözümlenemedi. Lütfen komutu farklı şekilde söyleyin."
            )

        verifyAndBuildResult(
            intent = parsed,
            transcript = cleanTranscript,
            liveTvChannels = liveTvChannels,
            liveTvCategories = liveTvCategories,
            folderRenameMap = folderRenameMap,
            epgMap = epgMap,
            isKidsMode = isKidsMode,
            searchVod = searchVod
        )
    }

    private fun buildPrompt(
        transcript: String,
        liveTvChannels: List<LiveTvChannel>,
        liveTvCategories: List<String>,
        folderRenameMap: Map<String, String>,
        epgMap: Map<String, ChannelEpgInfo>,
        isKidsMode: Boolean
    ): String {
        val channelSample = liveTvChannels
            .map { it.name.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(60)
            .joinToString(", ")

        val folderSample = liveTvCategories
            .filter { it != "Tümü" }
            .map { raw -> VoiceCommandRouter.resolveFolderDisplayName(raw, folderRenameMap) }
            .distinct()
            .take(25)
            .joinToString(", ")

        val includeEpg = VoiceCommandRouter.isEpgRelevantQuery(transcript)
        val epgSummary = if (includeEpg && epgMap.isNotEmpty()) {
            buildCompactEpgSummary(liveTvChannels, epgMap, maxEntries = MAX_EPG_SUMMARY_CHANNELS)
        } else {
            ""
        }

        return buildString {
            appendLine("Sen FalconTV Türkçe sesli asistan yönlendiricisisin.")
            appendLine("SADECE geçerli bir JSON nesnesi döndür; başka hiçbir açıklama veya markdown ekleme.")
            appendLine("Şema:")
            appendLine("""{"action":"OPEN_CHANNEL|OPEN_TITLE|OPEN_FOLDER|NAVIGATE|RECOMMEND|EPG_QUERY|NONE","channel":"","query":"","folder":"","tab":"","titles":[],"reply":""}""")
            appendLine("Kurallar:")
            appendLine("- tab yalnızca: HOME, DISCOVER, LIVE_TV, MY_LIST, FAVORITES, SETTINGS veya boş olabilir.")
            appendLine("- OPEN_CHANNEL için channel alanına mevcut listedeki en yakın kanal adını yaz.")
            appendLine("- OPEN_FOLDER için folder alanına mevcut klasör adını yaz.")
            appendLine("- OPEN_TITLE için query alanına temiz film/dizi adını yaz.")
            appendLine("- RECOMMEND için titles dizisine en fazla 5 gerçek film/dizi adı yaz, reply alanına kısa Türkçe açıklama yaz.")
            appendLine("- EPG_QUERY için sadece verilen EPG özetine dayanarak reply yaz ve ilgili kanal/program varsa channel veya titles doldur.")
            if (isKidsMode) {
                appendLine("- ÇOCUK PROFİLİ AKTİF: Yalnızca çocuklara ve 13 yaş altına uygun aile/animasyon içerikleri öner; yetişkin, korku, şiddet veya 13+ içerik ASLA önerme.")
            }
            if (channelSample.isNotBlank()) {
                appendLine("Mevcut Kanallar (örnek): $channelSample")
            }
            if (folderSample.isNotBlank()) {
                appendLine("Mevcut Klasörler: $folderSample")
            }
            if (epgSummary.isNotBlank()) {
                appendLine("Aktif EPG Özeti:")
                appendLine(epgSummary)
            }
            appendLine("Kullanıcı komutu: \"$transcript\"")
        }
    }

    private fun buildCompactEpgSummary(
        channels: List<LiveTvChannel>,
        epgMap: Map<String, ChannelEpgInfo>,
        maxEntries: Int
    ): String {
        val nowMs = System.currentTimeMillis()
        val lines = ArrayList<String>(maxEntries)
        for (ch in channels) {
            if (lines.size >= maxEntries) break
            val info = lookupEpgInfo(ch, epgMap) ?: continue
            val current = info.activeAt(nowMs)
            val next = info.upcomingAfter(nowMs)
            if (current == null && next == null) continue
            val line = buildString {
                append(ch.name.take(28))
                append(": ")
                if (current != null) {
                    append(current.title.take(42))
                    append(" (").append(current.timeRangeLabel()).append(")")
                }
                if (next != null) {
                    if (current != null) append(" | Sonraki: ")
                    append(next.title.take(36))
                }
            }
            lines.add(line)
        }
        return lines.joinToString("\n")
    }

    private fun lookupEpgInfo(
        channel: LiveTvChannel,
        epgMap: Map<String, ChannelEpgInfo>
    ): ChannelEpgInfo? {
        if (epgMap.isEmpty()) return null
        val stableKey = DiscoveryCatalogs.liveTvChannelStableKey(channel)
        epgMap[stableKey]?.let { return it }
        epgMap[channel.id]?.let { return it }
        val normName = LiveTvEpgManager.normalizeChannelName(channel.name)
        if (normName.isNotBlank()) {
            epgMap[normName]?.let { return it }
        }
        return null
    }

    private suspend fun executeGeminiRequest(
        apiKey: String,
        promptText: String
    ): String {
        val payload = JsonObject().apply {
            add("contents", com.google.gson.JsonArray().apply {
                add(JsonObject().apply {
                    add("parts", com.google.gson.JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("text", promptText)
                        })
                    })
                })
            })
            add("generationConfig", JsonObject().apply {
                addProperty("responseMimeType", "application/json")
                addProperty("temperature", 0.2)
                addProperty("maxOutputTokens", 384)
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$DEFAULT_VOICE_GEMINI_MODEL:generateContent"
        val request = Request.Builder()
            .url(url)
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json; charset=utf-8")
            .post(gson.toJson(payload).toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        return suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation {
                runCatching { call.cancel() }
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        val bodyStr = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                        if (!resp.isSuccessful) {
                            if (cont.isActive) {
                                cont.resumeWithException(GeminiHttpException(resp.code))
                            }
                            return
                        }
                        if (cont.isActive) {
                            cont.resume(bodyStr)
                        }
                    }
                }
            })
        }
    }

    private fun parseGeminiIntent(rawResponseJson: String): GeminiIntentPayload? {
        if (rawResponseJson.isBlank()) return null
        return runCatching {
            val root = JsonParser.parseString(rawResponseJson).asJsonObject
            val candidateText = root.getAsJsonArray("candidates")
                ?.firstOrNull()?.asJsonObject
                ?.getAsJsonObject("content")
                ?.getAsJsonArray("parts")
                ?.firstOrNull()?.asJsonObject
                ?.get("text")?.asString
                ?.trim()
                .orEmpty()

            if (candidateText.isBlank()) return@runCatching null

            val cleanedJson = extractJsonObject(candidateText) ?: return@runCatching null
            val obj = JsonParser.parseString(cleanedJson).asJsonObject

            fun str(name: String): String =
                obj.get(name)?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()

            val titles = obj.get("titles")
                ?.takeIf { it.isJsonArray }
                ?.asJsonArray
                ?.mapNotNull { el -> el?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotBlank() } }
                ?.distinct()
                ?.take(6)
                .orEmpty()

            GeminiIntentPayload(
                action = str("action").uppercase(Locale.ROOT).ifBlank { "NONE" },
                channel = str("channel"),
                query = str("query"),
                folder = str("folder"),
                tab = str("tab").uppercase(Locale.ROOT),
                titles = titles,
                reply = str("reply")
            )
        }.getOrNull()
    }

    private fun extractJsonObject(text: String): String? {
        val trimmed = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return trimmed.substring(start, end + 1)
    }

    /**
     * Gemini çıktısını ASLA körlemesine çalıştırmaz: her kanal, klasör ve VOD başlığını
     * gerçek yerel veriler ve Çocuk Profili 13+ filtresi üzerinden doğrular.
     */
    private suspend fun verifyAndBuildResult(
        intent: GeminiIntentPayload,
        transcript: String,
        liveTvChannels: List<LiveTvChannel>,
        liveTvCategories: List<String>,
        folderRenameMap: Map<String, String>,
        epgMap: Map<String, ChannelEpgInfo>,
        isKidsMode: Boolean,
        searchVod: suspend (String) -> List<ContentItem>
    ): VoiceCommandResult {
        return when (intent.action) {
            "OPEN_CHANNEL" -> {
                val targetName = intent.channel.ifBlank { intent.query }
                val matched = VoiceCommandRouter.findBestLiveTvChannel(targetName, liveTvChannels)
                if (matched != null) {
                    VoiceCommandResult.OpenChannel(
                        channel = matched,
                        displayMessage = intent.reply.ifBlank { "${matched.name} açılıyor..." }
                    )
                } else {
                    VoiceCommandResult.NoMatch(
                        transcript = transcript,
                        reason = intent.reply.ifBlank { "\"$targetName\" adlı kanal listenizde bulunamadı." }
                    )
                }
            }

            "OPEN_FOLDER" -> {
                val targetFolder = intent.folder.ifBlank { intent.query }
                val matched = VoiceCommandRouter.findBestLiveTvFolder(targetFolder, liveTvCategories, folderRenameMap)
                if (matched != null) {
                    VoiceCommandResult.OpenFolder(
                        rawFolderName = matched.first,
                        displayName = matched.second,
                        displayMessage = intent.reply.ifBlank { "${matched.second} klasörü açılıyor..." }
                    )
                } else {
                    VoiceCommandResult.NoMatch(
                        transcript = transcript,
                        reason = intent.reply.ifBlank { "\"$targetFolder\" klasörü bulunamadı." }
                    )
                }
            }

            "NAVIGATE" -> {
                when (intent.tab) {
                    "HOME" -> VoiceCommandResult.NavigateTab(BottomNavTab.HOME, null, intent.reply.ifBlank { "Ana Sayfa açılıyor..." })
                    "DISCOVER" -> VoiceCommandResult.NavigateTab(BottomNavTab.DISCOVER, null, intent.reply.ifBlank { "Keşfet açılıyor..." })
                    "LIVE_TV" -> VoiceCommandResult.NavigateTab(BottomNavTab.LIVE_TV, null, intent.reply.ifBlank { "Canlı TV açılıyor..." })
                    "FAVORITES" -> VoiceCommandResult.NavigateTab(BottomNavTab.MY_LIST, MyListSection.FAVORITES, intent.reply.ifBlank { "Favoriler açılıyor..." })
                    "MY_LIST" -> VoiceCommandResult.NavigateTab(BottomNavTab.MY_LIST, MyListSection.SAVED, intent.reply.ifBlank { "Listem açılıyor..." })
                    "SETTINGS" -> VoiceCommandResult.NavigateTab(BottomNavTab.SETTINGS, null, intent.reply.ifBlank { "Ayarlar açılıyor..." })
                    else -> VoiceCommandResult.NoMatch(transcript, intent.reply.ifBlank { "Hedef sekme belirlenemedi." })
                }
            }

            "OPEN_TITLE" -> {
                val query = intent.query.ifBlank { intent.titles.firstOrNull().orEmpty() }.trim()
                if (query.length < 2) {
                    return VoiceCommandResult.NoMatch(transcript, intent.reply.ifBlank { "Başlık bulunamadı." })
                }
                val verifiedResults = runCatching { searchVod(query) }.getOrDefault(emptyList())
                    .let { KidsContentFilter.filterItems(it, isKidsMode) }
                    .let { ProviderContentMatcher.filterAndSortByRelevance(it, query).ifEmpty { it } }

                if (verifiedResults.isEmpty()) {
                    return VoiceCommandResult.NoMatch(
                        transcript = transcript,
                        reason = if (isKidsMode) {
                            "\"$query\" için Çocuk Profili (13+) kurallarına uygun sonuç bulunamadı."
                        } else {
                            "\"$query\" için katalogda doğrulanmış sonuç bulunamadı."
                        }
                    )
                }

                val top = verifiedResults.first()
                val topScore = ProviderContentMatcher.scoreSearchRelevance(top, query)
                val secondScore = verifiedResults.getOrNull(1)?.let {
                    ProviderContentMatcher.scoreSearchRelevance(it, query)
                } ?: 0
                val strongSingle = verifiedResults.size == 1 || (topScore >= 90 && (topScore - secondScore) >= 15)

                VoiceCommandResult.OpenVod(
                    query = query,
                    directItem = if (strongSingle) top else null,
                    results = verifiedResults,
                    displayMessage = intent.reply.ifBlank {
                        if (strongSingle) "${top.title} açılıyor..." else "\"$query\" için sonuçlar gösteriliyor..."
                    }
                )
            }

            "EPG_QUERY" -> {
                val cards = mutableListOf<VoiceRecommendationCard>()
                val nowMs = System.currentTimeMillis()
                val mentionedNames = buildList {
                    if (intent.channel.isNotBlank()) add(intent.channel)
                    addAll(intent.titles)
                }.distinct()

                for (name in mentionedNames) {
                    val ch = VoiceCommandRouter.findBestLiveTvChannel(name, liveTvChannels) ?: continue
                    if (cards.any { it.channel?.id == ch.id }) continue
                    val info = lookupEpgInfo(ch, epgMap)
                    val activeProg = info?.activeAt(nowMs)
                    val nextProg = info?.upcomingAfter(nowMs)
                    val subtitle = when {
                        activeProg != null -> "${activeProg.title} (${activeProg.timeRangeLabel()})"
                        nextProg != null -> "Sonraki: ${nextProg.title} (${nextProg.timeRangeLabel()})"
                        else -> ch.category
                    }
                    cards.add(
                        VoiceRecommendationCard(
                            id = "epg_${ch.id}",
                            title = ch.name,
                            subtitle = subtitle,
                            badge = "CANLI",
                            channel = ch
                        )
                    )
                    if (cards.size >= 5) break
                }

                val reply = intent.reply.ifBlank {
                    if (cards.isNotEmpty()) "Yayın rehberinde şu kanallar bulundu:"
                    else "Şu anki yayın rehberinde eşleşen bir program bulunamadı."
                }
                VoiceCommandResult.Recommendations(
                    title = "Yayın Rehberi (EPG)",
                    reply = reply,
                    cards = cards
                )
            }

            "RECOMMEND" -> {
                val candidateTitles = buildList {
                    addAll(intent.titles)
                    if (isEmpty() && intent.query.isNotBlank()) add(intent.query)
                }.distinct().take(5)

                val cards = mutableListOf<VoiceRecommendationCard>()
                for (title in candidateTitles) {
                    val matched = runCatching { searchVod(title) }.getOrDefault(emptyList())
                        .let { KidsContentFilter.filterItems(it, isKidsMode) }
                        .let { ProviderContentMatcher.filterAndSortByRelevance(it, title).ifEmpty { it } }
                        .firstOrNull()

                    if (matched != null && cards.none { it.contentItem?.detailUrl == matched.detailUrl }) {
                        val subtitle = buildList {
                            if (matched.year.isNotBlank()) add(matched.year)
                            if (matched.category.isNotBlank()) add(matched.category)
                            matched.rating.takeIf { it.isNotBlank() }?.let { add("★ $it") }
                        }.joinToString(" • ")
                        cards.add(
                            VoiceRecommendationCard(
                                id = "rec_${matched.id}_${cards.size}",
                                title = matched.title,
                                subtitle = subtitle.ifBlank { "Detayı aç" },
                                badge = if (ProviderContentMatcher.isSeriesContent(matched)) "DİZİ" else "FİLM",
                                contentItem = matched
                            )
                        )
                    }
                }

                if (cards.isEmpty() && intent.reply.isBlank()) {
                    VoiceCommandResult.NoMatch(
                        transcript = transcript,
                        reason = if (isKidsMode) {
                            "Çocuk Profili (13+) için doğrulanmış öneri bulunamadı."
                        } else {
                            "Önerilen içerikler katalogda doğrulanamadı."
                        }
                    )
                } else {
                    VoiceCommandResult.Recommendations(
                        title = "Gemini Önerileri",
                        reply = intent.reply.ifBlank { "İşte katalogda bulunan öneriler:" },
                        cards = cards
                    )
                }
            }

            else -> {
                if (intent.reply.isNotBlank()) {
                    VoiceCommandResult.Recommendations(
                        title = "Sesli Asistan",
                        reply = intent.reply,
                        cards = emptyList()
                    )
                } else {
                    VoiceCommandResult.NoMatch(
                        transcript = transcript,
                        reason = "\"$transcript\" için uygulanabilir bir komut bulunamadı."
                    )
                }
            }
        }
    }

    private class GeminiHttpException(val statusCode: Int) : IOException("HTTP $statusCode")

    companion object {
        const val DEFAULT_VOICE_GEMINI_MODEL = "gemini-3.5-flash-lite"
        private const val TAG = "VoiceGeminiFallback"
        private const val REQUEST_TIMEOUT_MS = 8_000L
        private const val MAX_EPG_SUMMARY_CHANNELS = 45
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
