package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.SiteProvider
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class InatBoxScraperTest {

    private fun buildItemDetailUrl(descriptor: InatItemDescriptor): String {
        val json = Gson().toJson(descriptor)
        val b64 = InatBoxScraper.encodeBase64(json.toByteArray(Charsets.UTF_8), urlSafe = true)
        return "${InatBoxScraper.ITEM_PREFIX}$b64"
    }

    private fun encryptDoubleLayer(plain: String, keyText: String): String {
        val iv1 = "1234567890abcdef".toByteArray(Charsets.ISO_8859_1)
        val iv2 = "fedcba0987654321".toByteArray(Charsets.ISO_8859_1)
        val layer1 = encryptLayer(plain, keyText, iv1)
        return encryptLayer(layer1, keyText, iv2)
    }

    private fun extractKeyFromFormBody(request: okhttp3.Request): String {
        val buf = Buffer()
        request.body?.writeTo(buf)
        val bodyStr = buf.readUtf8()
        return bodyStr.split('&')
            .firstOrNull { it.startsWith("1=") }
            ?.removePrefix("1=")
            .orEmpty()
    }

    private fun encryptLayer(plain: String, keyText: String, ivBytes: ByteArray): String {
        val keyBytes = (keyText + "0000000000000000").take(16).toByteArray(Charsets.ISO_8859_1)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return "${InatBoxScraper.encodeBase64(enc)}:${InatBoxScraper.encodeBase64(ivBytes)}"
    }

    @Test
    fun decodeDoubleLayer_roundTripWithTrailingHexChecksum() {
        val key = "ywevqtjrurkwtqgz"
        val iv1 = "1234567890abcdef".toByteArray(Charsets.ISO_8859_1)
        val iv2 = "fedcba0987654321".toByteArray(Charsets.ISO_8859_1)
        val originalJson = """[{"diziName":"Black Doves - (Yeni)","diziUrl":"https://diziboxen.top/CDN/001/002/dizibox/v2/nf/black-doves.php","diziType":"dizi_mode"}]"""
        val checksum = "668bc440d9909b72f59370285ba312eb35337a91eb35b4e40c46e7f1bd530c72"

        val layer1 = encryptLayer(originalJson + checksum, key, iv1)
        val layer2 = encryptLayer(layer1, key, iv2) + checksum

        val decoded = InatBoxScraper.decodeDoubleLayer(layer2, key)
        assertEquals(originalJson, decoded)
    }

    @Test
    fun decodeResolverPayload_resolvesTwoLayerM3u8Json() {
        val k1 = "e3f7c6078f55c4bf"
        val k2 = "d53d1630b440e89c"
        val iv1 = "0123456789abcdef".toByteArray(Charsets.ISO_8859_1)
        val iv2 = "abcdef0123456789".toByteArray(Charsets.ISO_8859_1)
        val checksum = "668bc440d9909b72f59370285ba312eb35337a91eb35b4e40c46e7f1bd530c72"
        val streamJson = """{"chUrl":"https://connectapi.top/img/NF/BlackDoves/master.m3u8?md5=abc"}"""

        val inner = encryptLayer(streamJson + checksum, k2, iv2)
        val outer = encryptLayer(inner, k1, iv1)

        val resolved = InatBoxScraper.decodeResolverPayload(
            raw = outer,
            reg = mapOf("Regex1" to k1, "Regex2" to k2, "Regex2p" to "26adb74b94c886fb")
        )
        assertNotNull(resolved)
        assertEquals(
            "https://connectapi.top/img/NF/BlackDoves/master.m3u8?md5=abc",
            resolved!!.get("chUrl").asString
        )
    }

    @Test
    fun parseEntriesFromJson_filtersPromoAndParsesSeriesAndVkMovies() {
        val sampleJson = """
            [
              {
                "diziName": "@inattvapk",
                "diziUrl": "https://x.com/inattvapk",
                "diziType": "link_mode"
              },
              {
                "diziName": "Black Doves - (Yeni)",
                "diziDetay": "Casus dizisi",
                "diziUrl": "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/black-doves.php",
                "diziType": "dizi_mode",
                "diziImg": "https://image.tmdb.org/t/p/w300/poster.jpg"
              },
              {
                "chName": "Birlikte Yalnız",
                "chUrl": "act=show&al=1&video=-220031389_456239259",
                "chType": "nok5_mode",
                "chReg": [{"Regex1": "hls"}],
                "chHeaders": [{"UserAgent": "Mozilla/5.0", "Referer": "https://vk.com/"}]
              }
            ]
        """.trimIndent()

        val entries = InatBoxScraper.parseEntriesFromJson(sampleJson)
        assertEquals(2, entries.size)
        assertEquals("Black Doves", entries[0].cleanTitle)
        assertTrue(entries[0].isContainer)
        assertEquals("Birlikte Yalnız", entries[1].cleanTitle)
        assertEquals("nok5_mode", entries[1].type)
        assertEquals("https://vk.com/", entries[1].headers["Referer"])
        assertEquals("hls", entries[1].reg["Regex1"])
    }

    @Test
    fun unresolvedCs3PluginFilter_hidesCs3BinariesAndKeepsRealSitesAndM3u() {
        assertTrue(
            SiteDomainHelper.isUnresolvedPluginBinaryUrl(
                "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/HDFilmizleBest.cs3"
            )
        )
        assertTrue(
            SiteDomainHelper.isUnresolvedPluginBinaryUrl(
                "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/JetFilmizle"
            )
        )
        assertFalse(
            SiteDomainHelper.isUnresolvedPluginBinaryUrl(
                "https://raw.githubusercontent.com/GitLatte/patr0n/refs/heads/site/lists/power-sinema.m3u"
            )
        )
        assertFalse(SiteDomainHelper.isUnresolvedPluginBinaryUrl("https://www.hdfilmcehennemi.nl"))
        assertFalse(SiteDomainHelper.isUnresolvedPluginBinaryUrl("https://www.dizibox.live"))
        assertFalse(SiteDomainHelper.isUnresolvedPluginBinaryUrl("https://diziboxen.top"))
    }

    @Test
    fun inatBoxDynamicDomainSwap_preservesCustomTldAndDoesNotCollideWithDizibox() {
        val scraper = SiteProviderScraper()
        val inatDefault = SiteProvider(name = "InatBox", mainUrl = "https://diziboxen.top")
        val inatCustom = SiteProvider(name = "InatBox", mainUrl = "https://diziboxen.ws")
        val inatCs3 = SiteProvider(
            name = "InatTV",
            mainUrl = "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/InatTV.cs3"
        )
        val dizibox = SiteProvider(name = "Dizibox", mainUrl = "https://www.dizibox.live")

        assertEquals("https://diziboxen.top", scraper.resolveProviderDomain(inatDefault))
        assertEquals("https://diziboxen.ws", scraper.resolveProviderDomain(inatCustom))
        assertEquals("https://diziboxen.top", scraper.resolveProviderDomain(inatCs3))
        assertEquals("https://www.dizibox.live", scraper.resolveProviderDomain(dizibox))

        assertEquals(
            "https://diziboxen.ws/CDN/001/002/dizibox/v2/nf/black-doves.php",
            InatBoxScraper.rewriteOriginIfInatHost(
                "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/black-doves.php",
                "https://diziboxen.ws"
            )
        )
    }

    @Test
    fun providerContentMatcher_matchesInatBoxItemsForSeriesAndMovies() {
        val candidates = listOf(
            ContentItem(
                title = "Black Doves",
                posterUrl = "",
                detailUrl = "inatbox://item/abc123",
                category = "Netflix",
                providerName = "InatBox"
            ),
            ContentItem(
                title = "Birlikte Yalnız",
                posterUrl = "",
                detailUrl = "inatbox://item/def456",
                category = "MUBI Filmleri",
                providerName = "InatBox"
            )
        )

        val seriesHit = ProviderContentMatcher.findBestMatch(
            candidates = candidates,
            title = "Black Doves",
            originalTitle = "Black Doves",
            year = "2024",
            expectSeries = true
        )
        assertNotNull(seriesHit)
        assertEquals("inatbox://item/abc123", seriesHit!!.detailUrl)

        val movieHit = ProviderContentMatcher.findBestMatch(
            candidates = candidates,
            title = "Birlikte Yalnız",
            originalTitle = "",
            year = "",
            expectSeries = false
        )
        assertNotNull(movieHit)
        assertEquals("inatbox://item/def456", movieHit!!.detailUrl)
    }

    @Test
    fun fetchContentDetail_retriesCloudflare520AndRecovers() = runBlocking {
        val calls = AtomicInteger(0)
        val seenNonces = mutableListOf<String>()
        val episodeJson = """
            [
              {
                "chName": "1. Sezon 1. Bölüm",
                "chUrl": "https://cdn.example.com/black-doves/s1e1.m3u8",
                "chType": "live_url_mode"
              }
            ]
        """.trimIndent()

        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val attemptNum = calls.incrementAndGet()
                req.header("x-nc")?.let { seenNonces.add(it) }
                if (attemptNum <= 2) {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(520)
                        .message("Cloudflare 520")
                        .body("error code: 520".toResponseBody("text/plain".toMediaType()))
                        .build()
                } else {
                    val key = extractKeyFromFormBody(req)
                    val encrypted = encryptDoubleLayer(episodeJson, key)
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(encrypted.toResponseBody("text/plain".toMediaType()))
                        .build()
                }
            }
            .build()

        val scraper = InatBoxScraper(
            client = mockClient,
            retryBaseDelayMs = 0L,
            requestSpacingMs = 0L
        )
        val detailUrl = buildItemDetailUrl(
            InatItemDescriptor(
                title = "Black Doves",
                url = "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/black-doves.php",
                type = "dizi_mode",
                category = "Netflix"
            )
        )

        val result = scraper.fetchContentDetail(detailUrl)
        assertTrue("Expected recovery after transient 520s, got: ${result.exceptionOrNull()}", result.isSuccess)
        val detail = result.getOrThrow()
        assertEquals("Black Doves", detail.title)
        assertEquals(1, detail.episodes.size)
        assertEquals(3, calls.get())
        assertEquals(3, seenNonces.distinct().size)
    }

    @Test
    fun fetchContentDetail_surfacesFriendlyTurkishMessageOnPersistent520() = runBlocking {
        val calls = AtomicInteger(0)
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                calls.incrementAndGet()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(520)
                    .message("Cloudflare 520")
                    .body("error code: 520".toResponseBody("text/plain".toMediaType()))
                    .build()
            }
            .build()

        val scraper = InatBoxScraper(
            client = mockClient,
            retryBaseDelayMs = 0L,
            requestSpacingMs = 0L
        )
        val detailUrl = buildItemDetailUrl(
            InatItemDescriptor(
                title = "Test Series",
                url = "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/test-series.php",
                type = "dizi_mode"
            )
        )

        val result = scraper.fetchContentDetail(detailUrl)
        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("Expected friendly 520 message, got: $message", message.contains("Cloudflare HTTP 520"))
        assertTrue("Expected retry/overload hint, got: $message", message.contains("yoğunluk"))
        assertEquals(4, calls.get())
    }

    @Test
    fun fetchContentDetail_supportsRawModeAndSezonUrlAndCachesDetail() = runBlocking {
        val calls = AtomicInteger(0)
        val methods = mutableListOf<String>()
        val rawKey = "a4osa8x1yl4w3vrk"
        val seasonsJson = """
            [
              {
                "sezonName": "1. Sezon - TR Dublaj",
                "sezonUrl": "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/raw-s1.php",
                "type": "sezonlar",
                "sezonDataType": "raw_mode"
              }
            ]
        """.trimIndent()
        val episodesJson = """
            [
              {
                "bolumName": "1. Bölüm",
                "chUrl": "https://cdn.example.com/raw/s1e1.m3u8",
                "chType": "live_url_mode"
              }
            ]
        """.trimIndent()

        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                calls.incrementAndGet()
                methods.add(req.method)
                val payload = if (req.url.encodedPath.endsWith("raw-s1.php")) {
                    encryptDoubleLayer(episodesJson, rawKey)
                } else {
                    encryptDoubleLayer(seasonsJson, rawKey)
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(payload.toResponseBody("text/plain".toMediaType()))
                    .build()
            }
            .build()

        val scraper = InatBoxScraper(
            client = mockClient,
            retryBaseDelayMs = 0L,
            requestSpacingMs = 0L
        )
        val detailUrl = buildItemDetailUrl(
            InatItemDescriptor(
                title = "Raw Mode Series",
                url = "https://diziboxen.top/CDN/001/002/dizibox/v2/nf/raw-series.php",
                type = "sezonlar",
                dataType = "raw_mode"
            )
        )

        val first = scraper.fetchContentDetail(detailUrl)
        assertTrue("First call failed: ${first.exceptionOrNull()}", first.isSuccess)
        assertEquals(1, first.getOrThrow().episodes.size)
        assertEquals("S1 B1", first.getOrThrow().episodes[0].episodeCode)
        assertEquals(listOf("GET", "GET"), methods)
        assertEquals(2, calls.get())

        val second = scraper.fetchContentDetail(detailUrl)
        assertTrue(second.isSuccess)
        assertEquals(2, calls.get())
    }

    @Test
    fun extractStream_tekliRegexModeExtractsM3u8FromHtmlWithoutSigning() = runBlocking {
        var sawSigningHeader = false
        var seenReferer: String? = null
        val dzenHtml = """
            <!DOCTYPE html>
            <html><head><title>Dzen</title></head><body>
            <script>window.__DATA__ = {"streams":[{"url":"https://vd577.okcdn.ru/video.m3u8?dzen_dash=hls&id=123"}]};</script>
            </body></html>
        """.trimIndent()

        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                if (req.header("x-sg") != null || req.header("x-ts") != null) {
                    sawSigningHeader = true
                }
                seenReferer = req.header("Referer")
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(dzenHtml.toResponseBody("text/html".toMediaType()))
                    .build()
            }
            .build()

        val scraper = InatBoxScraper(
            client = mockClient,
            retryBaseDelayMs = 0L,
            requestSpacingMs = 0L
        )
        val variant = InatStreamVariant(
            label = "Varsayılan",
            chUrl = "https://dzen.ru/embed/oEUZwwA0QAAA",
            chType = "tekli_regex_mode",
            chHeaders = mapOf(
                "UserAgent" to "Mozilla/5.0 (Linux; Android 15)",
                "Referer" to "https://dzen.ru/",
                "XRequestedWith" to "XMLHttpRequest"
            ),
            chReg = mapOf("Regex1" to """streams":\[\{"url":"(.*?)"""")
        )
        val variantJson = Gson().toJson(variant)
        val variantUrl = "${InatBoxScraper.VARIANT_PREFIX}${
            InatBoxScraper.encodeBase64(variantJson.toByteArray(Charsets.UTF_8), urlSafe = true)
        }"

        val res = scraper.extractStream(variantUrl)
        assertTrue("Expected direct m3u8 extraction, got: ${res.exceptionOrNull()}", res.isSuccess)
        val stream = res.getOrThrow()
        assertEquals("https://vd577.okcdn.ru/video.m3u8?dzen_dash=hls&id=123", stream.streamUrl)
        assertTrue(stream.isDirectStream)
        assertFalse("tekli_regex_mode must NOT send InatBox signing headers to third-party embed pages", sawSigningHeader)
        assertEquals("https://dzen.ru/", seenReferer)
    }

    @Test
    fun extractStream_tekliRegexReplaceModeAppliesReplacementAndUnescapesUrl() = runBlocking {
        val pageHtml = """<!DOCTYPE html><script>var src = "https:\/\/cdn.example.com\/old\/master.m3u8";</script>"""
        val mockClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(pageHtml.toResponseBody("text/html".toMediaType()))
                    .build()
            }
            .build()

        val scraper = InatBoxScraper(client = mockClient, retryBaseDelayMs = 0L, requestSpacingMs = 0L)
        val variant = InatStreamVariant(
            label = "TR Dublaj",
            chUrl = "https://embed.example.com/watch/1",
            chType = "tekli_regex_replace_mode",
            chReg = mapOf(
                "Regex1" to """var src = "(.*?)"""",
                "Regex2" to "/old/",
                "Regex3" to "/hd/"
            )
        )
        val variantUrl = "${InatBoxScraper.VARIANT_PREFIX}${
            InatBoxScraper.encodeBase64(Gson().toJson(variant).toByteArray(Charsets.UTF_8), urlSafe = true)
        }"

        val res = scraper.extractStream(variantUrl)
        assertTrue(res.isSuccess)
        assertEquals("https://cdn.example.com/hd/master.m3u8", res.getOrThrow().streamUrl)
        assertTrue(res.getOrThrow().isDirectStream)
    }
}
