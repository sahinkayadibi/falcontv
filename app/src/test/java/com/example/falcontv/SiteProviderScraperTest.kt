package com.example.falcontv

import com.example.falcontv.data.model.ContentItem
import com.example.falcontv.data.model.SiteProvider
import com.example.falcontv.data.scraper.BackgroundStreamSniffer
import com.example.falcontv.data.scraper.CloudflarePageInspector
import com.example.falcontv.data.scraper.ProviderContentMatcher
import com.example.falcontv.data.scraper.SiteProviderScraper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteProviderScraperTest {

    private val scraper = SiteProviderScraper()

    @Test
    fun resolveProviderDomainMapsBigBullCs3PluginsToRealSites() {
        val hdFilmCs3 = SiteProvider(
            name = "HDFilmCehennemi",
            mainUrl = "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/HDFilmCehennemi.cs3"
        )
        val diziboxCs3 = SiteProvider(
            name = "Dizibox",
            mainUrl = "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/Dizibox.cs3"
        )
        val anizmCs3 = SiteProvider(
            name = "Anizm",
            mainUrl = "https://raw.githubusercontent.com/F0Rextasy/bigbullapp-cs/builds/Anizm.cs3"
        )
        val deadHdFilm = SiteProvider(
            name = "HdFilmCehennemi",
            mainUrl = "https://www.hdfilmcehennemi.de"
        )

        assertEquals("https://www.hdfilmcehennemi.nl", scraper.resolveProviderDomain(hdFilmCs3))
        assertEquals("https://www.dizibox.live", scraper.resolveProviderDomain(diziboxCs3))
        assertEquals("https://anizm.net", scraper.resolveProviderDomain(anizmCs3))
        assertEquals("https://www.hdfilmcehennemi.nl", scraper.resolveProviderDomain(deadHdFilm))
    }

    @Test
    fun diziboxDetailParserSkipsLoginWidgetAndExtractsRealEpisodes() = runBlocking {
        val html = """
            <html>
              <head><meta property="og:title" content="Fool Night" /></head>
              <body>
                <div class="sidebar"><div class="title">ÜYE GİRİŞİ</div></div>
                <h1>Fool Night</h1>
                <select>
                  <option value="https://www.dizibox.live/diziler/fool-night/">1. Sezon</option>
                </select>
                <div class="episodes-box">
                  <a href="https://www.dizibox.live/fool-night-1-sezon-1-bolum-izle/" class="season-episode">1. Sezon 1. Bölüm</a>
                  <a href="https://www.dizibox.live/fool-night-1-sezon-2-bolum-izle/" class="season-episode">1. Sezon 2. Bölüm</a>
                </div>
              </body>
            </html>
        """.trimIndent()

        val result = scraper.fetchContentDetail(
            detailUrl = "https://www.dizibox.live/diziler/fool-night/",
            htmlFromWebView = html
        )

        assertTrue(result.isSuccess)
        val detail = result.getOrThrow()
        assertEquals("Fool Night", detail.title)
        assertEquals(2, detail.episodes.size)
        assertEquals("https://www.dizibox.live/fool-night-1-sezon-1-bolum-izle/", detail.episodes[0].url)
        assertEquals("S1 B1", detail.episodes[0].episodeCode)
        assertEquals("S1 B2", detail.episodes[1].episodeCode)
        assertFalse(detail.episodes.any { it.url.endsWith("/diziler/fool-night/") })
    }

    @Test
    fun hdFilmSearchParserParsesModernResultsAndMatchesExactTmdbMovie() {
        val json = """
            {
              "results": [
                "<a href=\"https://www.hdfilmcehennemi.nl/the-matrix-resurrections-hdf-16/\" class=\"search-result\"><img src=\"https://www.hdfilmcehennemi.nl/images/thumb/poster/the-matrix-resurrections.webp\" /><span class=\"year\">2021</span><span class=\"type\">Film</span><h4 class=\"title\">The Matrix Resurrections</h4></a>",
                "<a href=\"https://www.hdfilmcehennemi.nl/1-the-matrix-2-film-izle-hdf-hdf-8/\" class=\"search-result\"><img src=\"https://www.hdfilmcehennemi.nl/images/thumb/poster/1-the-matrix-2-film-izle.webp\" /><span class=\"year\">2003</span><span class=\"type\">Film</span><h4 class=\"title\">The Matrix 2 - The Matrix Reloaded</h4></a>",
                "<a href=\"https://www.hdfilmcehennemi.nl/hd-the-matrix-izle-hdf-hdf-8/\" class=\"search-result\"><img src=\"https://www.hdfilmcehennemi.nl/images/thumb/poster/hd-the-matrix-izle.webp\" /><span class=\"year\">1999</span><span class=\"type\">Film</span><h4 class=\"title\">The Matrix</h4></a>"
              ]
            }
        """.trimIndent()

        val items = scraper.parseHdFilmSearchResponse(
            body = json,
            domain = "https://www.hdfilmcehennemi.nl",
            providerName = "HdFilmCehennemi"
        )

        assertEquals(3, items.size)
        assertEquals("1999", items[2].year)
        assertEquals("https://www.hdfilmcehennemi.nl/images/list/poster/hd-the-matrix-izle.webp", items[2].posterUrl)

        val matched = ProviderContentMatcher.findBestMatch(
            candidates = items,
            title = "Matrix",
            originalTitle = "The Matrix",
            year = "1999",
            expectSeries = false
        )
        assertNotNull(matched)
        assertEquals("https://www.hdfilmcehennemi.nl/hd-the-matrix-izle-hdf-hdf-8/", matched?.detailUrl)
    }

    @Test
    fun providerContentMatcherHandlesTurkishCompositeTitlesAndRejectsUnrelated() {
        val candidates = listOf(
            ContentItem(
                title = "Başlangıç - Inception",
                detailUrl = "https://www.hdfilmcehennemi.nl/baslangic-inception-izle/",
                category = "Film",
                year = "2010"
            ),
            ContentItem(
                title = "Inception Mini Dizi",
                detailUrl = "https://www.hdfilmcehennemi.nl/dizi/inception-mini/",
                category = "Dizi",
                year = "2010"
            )
        )

        val matched = ProviderContentMatcher.findBestMatch(
            candidates = candidates,
            title = "Başlangıç",
            originalTitle = "Inception",
            year = "2010",
            expectSeries = false
        )
        assertEquals("https://www.hdfilmcehennemi.nl/baslangic-inception-izle/", matched?.detailUrl)

        val noMatch = ProviderContentMatcher.findBestMatch(
            candidates = candidates,
            title = "Esaretin Bedeli",
            originalTitle = "The Shawshank Redemption",
            year = "1994",
            expectSeries = false
        )
        assertNull(noMatch)
    }

    @Test
    fun hdFilmPlayerDecoderExtractsDcHelloAndSkipsTrapUrl() {
        val realUrl = "https://s100.rapidrame.com/hls2/01/00123/master.m3u8?t=abc"
        val inner = java.util.Base64.getEncoder().encodeToString("prefix|$realUrl".toByteArray())
        val outer = java.util.Base64.getEncoder().encodeToString(inner.reversed().toByteArray())
        val html = """
            <html><body>
            <script type="application/ld+json">{"contentUrl":"https://cdn.example.com/filmakinesimp4-trap.mp4/master.txt"}</script>
            <script>var stream = dc_hello("$outer");</script>
            </body></html>
        """.trimIndent()

        assertEquals(realUrl, scraper.decodeHdFilmPlayerHtml(html))
    }

    @Test
    fun cloudflarePageInspectorIgnoresHarmlessEmailDecodeScriptAndDetectsRealChallenge() {
        val realSeriesHtml = buildString {
            append("<html><head><title>Dexter Resurrection izle</title></head><body>")
            append("<h1 class=\"section-title\">Dexter Resurrection izle</h1>")
            append("<div class=\"seasons-tab-content\"><a href=\"/dizi/dexter-resurrection-69/1-sezon-1-bolum/\">1. Sezon 1. Bölüm</a></div>")
            append("<script data-cfasync=\"false\" src=\"/cdn-cgi/scripts/5c5dd728/cloudflare-static/email-decode.min.js\"></script>")
            append(" ".repeat(2000))
            append("</body></html>")
        }

        assertFalse(
            CloudflarePageInspector.isChallengePage(
                title = "Dexter Resurrection izle",
                bodyText = "Dexter Morgan, koma sonrası...",
                html = realSeriesHtml
            )
        )
        assertTrue(
            CloudflarePageInspector.isReadyRealPage(
                title = "Dexter Resurrection izle",
                bodyText = "Dexter Morgan, koma sonrası...",
                html = realSeriesHtml
            )
        )

        val challengeHtml = """
            <html><head><title>Just a moment...</title></head>
            <body><script>window._cf_chl_opt = {};</script><p>Verify you are human</p></body></html>
        """.trimIndent()
        assertTrue(
            CloudflarePageInspector.isChallengePage(
                title = "Just a moment...",
                bodyText = "Verify you are human",
                html = challengeHtml
            )
        )
        assertFalse(
            CloudflarePageInspector.isReadyRealPage(
                title = "Just a moment...",
                bodyText = "Verify you are human",
                html = challengeHtml
            )
        )
    }

    @Test
    fun hdFilmUnreleasedPekYakindaPageReturnsNoVideoAvailableImmediately() = runBlocking {
        val unreleasedHtml = """
            <html>
              <head><title>Avengers Doomsday izle</title></head>
              <body>
                <h1 class="section-title">Avengers Doomsday izle</h1>
                <div class="post-info-content">
                  <p>Kategori: Pek Yakında, Filmler</p>
                  <p>Süre: 0 dakika</p>
                  <iframe src="https://www.youtube.com/embed/trailer123"></iframe>
                </div>
              </body>
            </html>
        """.trimIndent()

        val result = scraper.extractStreamFromEpisode(
            episodeUrl = "https://www.hdfilmcehennemi.nl/avengers-doomsday-izle/",
            htmlFromWebView = unreleasedHtml
        )

        assertTrue(result.isFailure)
        val msg = result.exceptionOrNull()?.message.orEmpty()
        assertTrue("Expected NO_VIDEO_AVAILABLE error, got: $msg", msg.startsWith("NO_VIDEO_AVAILABLE:"))
    }

    @Test
    fun hdFilmAlternativeButtonsParsesDualDublajAndAltyaziliOptions() {
        val html = """
            <html><body>
              <div class="language-tab">
                <button class="language-link" data-lang="tr">Türkçe Dublaj</button>
                <button class="language-link" data-lang="en">Türkçe Altyazılı</button>
              </div>
              <div class="alternative-links" data-lang="tr">
                <button class="alternative-link" data-video="101">Close (Dual)</button>
              </div>
              <div class="alternative-links" data-lang="en">
                <button class="alternative-link" data-video="102">Rapidrame (Dual)</button>
              </div>
              <div class="alternative-links" data-lang="dual">
                <button class="alternative-link" data-video="103">Dual Player</button>
              </div>
            </body></html>
        """.trimIndent()
        val doc = org.jsoup.Jsoup.parse(html, "https://www.hdfilmcehennemi.nl/test/")
        val buttons = scraper.parseHdFilmAlternativeButtons(doc)

        assertEquals(3, buttons.size)
        assertEquals("Türkçe (Dublaj)", buttons[0].second)
        assertEquals("Orijinal (Türkçe Altyazılı)", buttons[1].second)
        assertEquals("Çift Dil (Türkçe / Orijinal)", buttons[2].second)
    }

    @Test
    fun hdFilmSubtitleDecoderExtractsVttTracksAndSkipsThumbnails() {
        val html = """
            <html><body>
              <track kind="captions" src="/subs/dexter-tr.vtt" label="Türkçe" srclang="tr" />
              <track kind="thumbnails" src="/subs/thumbs.vtt" label="Thumbnails" />
              <script>
                jwplayer("v").setup({
                  tracks: [
                    { file: "https://cdn.example.com/sub/dexter_en.vtt?v=1", label: "English", kind: "captions" },
                    { file: "https://cdn.example.com/sub/sprite_thumbs.vtt", kind: "thumbnails" }
                  ]
                });
              </script>
            </body></html>
        """.trimIndent()

        val subs = scraper.decodeHdFilmSubtitles(html, "https://www.hdfilmcehennemi.mobi/video/embed/abc/")
        assertEquals(2, subs.size)
        assertEquals("https://www.hdfilmcehennemi.mobi/subs/dexter-tr.vtt", subs[0].url)
        assertEquals("tr", subs[0].language)
        assertEquals("https://cdn.example.com/sub/dexter_en.vtt?v=1", subs[1].url)
        assertEquals("en", subs[1].language)
    }

    @Test
    fun parseHlsAudioTracksExtractsSeparateTurkishAndOriginalTracks() {
        val closeMasterTxt = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Turkish",LANGUAGE="tr",DEFAULT=YES,AUTOSELECT=YES,URI="index-a1.txt"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="English",LANGUAGE="en",DEFAULT=NO,AUTOSELECT=YES,URI="index-a2.txt"
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1920x1080,AUDIO="audio"
            index-v1.txt
        """.trimIndent()

        val tracks = scraper.parseHlsAudioTracks(closeMasterTxt)
        assertEquals(listOf("Türkçe", "Orijinal (İngilizce)"), tracks)

        val singleAudioRapidrame = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1920x1080
            index-v1-a1.m3u8
        """.trimIndent()
        assertTrue(scraper.parseHlsAudioTracks(singleAudioRapidrame).isEmpty())
    }

    @Test
    fun hdFilmPlayerDecoderRejectsTrapUrlInsteadOfReturningIt() {
        val trapOnlyHtml = """
            <html><body>
            <script>var decoy = "https://cdn.example.com/hls/filmakinesimp4-abc.mp4/master.txt";</script>
            </body></html>
        """.trimIndent()
        assertNull(scraper.decodeHdFilmPlayerHtml(trapOnlyHtml))
    }

    @Test
    fun backgroundStreamSnifferDistinguishesMasterFromChildHlsPlaylists() {
        assertFalse(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://srv1.cdnimages.cyou/hls/movie.mp4/txt/master.txt"))
        assertFalse(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://s100.rapidrame.com/hls2/01/123/master.m3u8?t=abc"))
        assertFalse(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://cdn.example.com/hls/junior.txt"))

        assertTrue(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://s100.rapidrame.com/hls2/01/123/index-v1-a1.m3u8?t=abc"))
        assertTrue(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://srv1.cdnimages.cyou/hls/movie.mp4/1080p/index.txt"))
        assertTrue(BackgroundStreamSniffer.isLikelyChildHlsPlaylist("https://cdn.example.com/hls/chunklist_b2500000.m3u8"))
    }

    @Test
    fun backgroundStreamSnifferBlocksAdsAndImagesWhileAllowingPlayerAndCloudflare() {
        val snifferCompanion = BackgroundStreamSniffer

        // Heavy assets and ads should be blocked to speed up hidden WebView loading
        assertTrue(snifferCompanion.shouldBlockNonEssentialResource("https://www.hdfilmcehennemi.nl/images/poster.webp", blockStylesheets = true))
        assertTrue(snifferCompanion.shouldBlockNonEssentialResource("https://fonts.gstatic.com/s/inter.woff2", blockStylesheets = false))
        assertTrue(snifferCompanion.shouldBlockNonEssentialResource("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", blockStylesheets = false))
        assertTrue(snifferCompanion.shouldBlockNonEssentialResource("https://cdn.example.com/player.css", blockStylesheets = true))
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://cdn.example.com/site.css", blockStylesheets = false))

        // Cloudflare challenge scripts, player JS, HLS playlists, and subtitles must never be blocked
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://challenges.cloudflare.com/turnstile/v0/api.js", blockStylesheets = true))
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://www.hdfilmcehennemi.nl/cdn-cgi/challenge-platform/h/b/orchestrate/chl_page/v1", blockStylesheets = true))
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://www.hdfilmcehennemi.mobi/assets/jwplayer.js", blockStylesheets = true))
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://srv1.cdnimages.cyou/hls/movie.mp4/txt/master.txt", blockStylesheets = true))
        assertFalse(snifferCompanion.shouldBlockNonEssentialResource("https://cdn.example.com/subs/tr.vtt", blockStylesheets = true))
    }

    @Test
    fun unpackJsHandlesBase62PackerWithoutThrowing() {
        // Real HDFilmCehennemi / Rapidrame players use radix=62 Dean Edwards P.A.C.K.E.R.
        val packed = "eval(function(p,a,c,k,e,d){return p}('0 1=\"2://3.4.5/6/7.8\";',62,9,'var|url|https|s230|rapidrame|com|hls2|master|m3u8'.split('|'),0,{}))"
        val unpacked = scraper.unpackJs(packed)
        assertTrue("Expected unpacked base-62 stream URL, got: $unpacked", unpacked.contains("https://s230.rapidrame.com/hls2/master.m3u8"))

        val html = "<html><body><script>$packed</script></body></html>"
        assertEquals("https://s230.rapidrame.com/hls2/master.m3u8", scraper.decodeHdFilmPlayerHtml(html))
    }

    @Test
    fun diziboxSourceOptionsParserExtractsAllPlayerTabsAndActiveSelection() {
        val episodeUrl = "https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/"
        val html = """
            <html><body>
              <select class="woca-linkpages-dd selectBox">
                <option value="https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/" selected="selected">DBX Pro</option>
                <option value="https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/2/">Moly+</option>
                <option value="https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/3/">Odnok</option>
                <option value="https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/4/">İngilizce</option>
              </select>
            </body></html>
        """.trimIndent()

        val doc = org.jsoup.Jsoup.parse(html, episodeUrl)
        val (options, activeId) = scraper.parseDiziboxSourceOptions(doc, episodeUrl)

        assertEquals(4, options.size)
        assertEquals(options[0].id, activeId)
        assertTrue(options.all { it.providerName == "Dizibox" && it.isEpisodePage })
        assertEquals("Türkçe Altyazılı • DBX Pro", options[0].label)
        assertEquals("Türkçe Altyazılı • Moly+", options[1].label)
        assertEquals("Türkçe Altyazılı • Odnok", options[2].label)
        assertEquals("Orijinal (İngilizce)", options[3].label)
        assertEquals("https://www.dizibox.live/dexter-resurrection-1-sezon-1-bolum-izle/4/", options[3].embedUrl)
    }

    @Test
    fun siteDomainHelperSwapsExtensionsAndNormalizesFullUrls() {
        val helper = com.example.falcontv.data.scraper.SiteDomainHelper

        assertEquals("https://www.hdfilmcehennemi.ws", helper.applyDomainOrTldUpdate("https://www.hdfilmcehennemi.nl", ".ws"))
        assertEquals("https://www.hdfilmcehennemi.pw", helper.applyDomainOrTldUpdate("https://www.hdfilmcehennemi.nl", "pw"))
        assertEquals("https://www.hdfilmcehennemi.life", helper.applyDomainOrTldUpdate("https://www.hdfilmcehennemi.nl", ".life"))
        assertEquals("https://www.hdfilmcehennemi.com.tr", helper.applyDomainOrTldUpdate("https://www.hdfilmcehennemi.nl", ".com.tr"))
        assertEquals("https://www.hdfilmcehennemi.org", helper.applyDomainOrTldUpdate("https://www.hdfilmcehennemi.com.tr", ".org"))
        assertEquals("https://www.dizibox.net", helper.applyDomainOrTldUpdate("https://www.dizibox.live", "www.dizibox.net/diziler"))
        assertEquals("https://filmmodu.nl", helper.normalizeSiteUrl("filmmodu.nl/"))
        assertEquals("Filmmodu", helper.deriveSiteName("https://www.filmmodu.nl"))
        assertNull(helper.applyDomainOrTldUpdate("https://www.dizibox.live", "   "))

        // User-updated extensions (.ws, .pw, .life) must be honored by resolveProviderDomain
        val updatedHdFilm = SiteProvider(name = "HdFilmCehennemi", mainUrl = "https://www.hdfilmcehennemi.life")
        val updatedDizibox = SiteProvider(name = "Dizibox", mainUrl = "https://www.dizibox.ws")
        assertEquals("https://www.hdfilmcehennemi.life", scraper.resolveProviderDomain(updatedHdFilm))
        assertEquals("https://www.dizibox.ws", scraper.resolveProviderDomain(updatedDizibox))
    }

    @Test
    fun siteDomainHelperDetectsSafeMirrorRedirectsOnly() {
        val helper = com.example.falcontv.data.scraper.SiteDomainHelper

        assertEquals(
            "https://www.hdfilmcehennemi.ws",
            helper.shouldAutoAdoptRedirect(
                "https://www.hdfilmcehennemi.nl/search/?q=matrix",
                "https://www.hdfilmcehennemi.ws/search/?q=matrix"
            )
        )
        assertEquals(
            "https://dizipal753.com",
            helper.shouldAutoAdoptRedirect(
                "https://dizipal752.com/?s=dexter",
                "https://dizipal753.com/?s=dexter"
            )
        )
        assertNull(
            helper.shouldAutoAdoptRedirect(
                "https://www.hdfilmcehennemi.nl/",
                "https://challenges.cloudflare.com/turnstile"
            )
        )
    }

    @Test
    fun genericSearchParserExtractsCardsYearAndCategoryFromArbitrarySite() {
        val html = """
            <html><body>
              <article class="movie-item">
                <h3><a href="https://www.orneksite.com/film/the-matrix-izle/">The Matrix</a></h3>
                <img data-src="https://www.orneksite.com/img/matrix.jpg" />
                <span class="year">1999</span>
              </article>
              <article class="series-item">
                <h3><a href="https://www.orneksite.com/dizi/dexter-resurrection/">Dexter: Resurrection</a></h3>
                <img src="https://www.orneksite.com/img/dexter.jpg" />
                <span class="meta">2025</span>
              </article>
            </body></html>
        """.trimIndent()

        val items = scraper.parseGenericSearchHtml(
            html = html,
            baseUrl = "https://www.orneksite.com/?s=matrix",
            domain = "https://www.orneksite.com",
            providerName = "Orneksite"
        )

        assertEquals(2, items.size)
        assertEquals("The Matrix", items[0].title)
        assertEquals("1999", items[0].year)
        assertEquals("Film", items[0].category)
        assertEquals("Dexter: Resurrection", items[1].title)
        assertEquals("2025", items[1].year)
        assertEquals("Dizi", items[1].category)
    }

    @Test
    fun watchProgressHelperNormalizesKeysAndComputesResumableAndCompletedStates() {
        val helper = com.example.falcontv.data.model.WatchProgressHelper

        // TMDb movie title query variation must normalize to the same key
        assertEquals(
            "tmdb://movie/693134",
            helper.normalizeEpisodeKey("tmdb://movie/693134?title=Dune: Part Two")
        )
        assertEquals(
            "tmdb://tv/249042?season=1&episode=3",
            helper.normalizeEpisodeKey("tmdb://tv/249042?season=1&episode=3")
        )
        assertEquals(
            "tmdb://tv/249042",
            helper.extractContentKey("tmdb://tv/249042?season=1&episode=3")
        )

        val inProgress = com.example.falcontv.data.model.WatchProgress(
            episodeKey = "tmdb://movie/693134",
            contentKey = "tmdb://movie/693134",
            title = "Dune",
            episodeUrl = "tmdb://movie/693134",
            contentDetailUrl = "tmdb://movie/693134",
            positionMs = 21 * 60_000L + 41_000L,
            durationMs = 136 * 60_000L
        )
        assertTrue(inProgress.isResumable)
        assertFalse(inProgress.isCompleted)
        assertEquals("21:41", helper.formatTimestamp(inProgress.positionMs))
        assertEquals("1s 54dk kaldı", helper.formatRemainingLabel(inProgress))

        val nearlyFinished = inProgress.copy(positionMs = 130 * 60_000L) // >95%
        assertTrue(nearlyFinished.isCompleted)
        assertFalse(nearlyFinished.isResumable)

        val barelyStarted = inProgress.copy(positionMs = 2_000L)
        assertFalse(barelyStarted.isResumable)
    }

    @Test
    fun hdFilmSearchParserExtractsChicagoMedSeriesFromLiveJsonFormat() {
        val json = """
            {
              "results": [
                "<a href=\"https://www.hdfilmcehennemi.nl/dizi/chicago-med-izle-7/\" class=\"search-result\"><img src=\"https://www.hdfilmcehennemi.nl/images/thumb/poster/chicago-med-izle.webp\" alt=\"Chicago Med\"><div class=\"search-result-info\"><h4 class=\"title\">Chicago Med</h4><span class=\"year\">2015</span><span class=\"type\">Dizi</span></div></a>",
                "<a href=\"https://www.hdfilmcehennemi.nl/chicago-izle/\" class=\"search-result\"><img src=\"https://www.hdfilmcehennemi.nl/images/thumb/poster/chicago-izle.webp\" alt=\"Chicago\"><div class=\"search-result-info\"><h4 class=\"title\">Chicago</h4><span class=\"year\">2002</span><span class=\"type\">Film</span></div></a>"
              ]
            }
        """.trimIndent()

        val items = scraper.parseHdFilmSearchResponse(
            body = json,
            domain = "https://www.hdfilmcehennemi.nl",
            providerName = "HdFilmCehennemi"
        )

        assertEquals(2, items.size)
        assertEquals("Chicago Med", items[0].title)
        assertEquals("Dizi", items[0].category)
        assertEquals("2015", items[0].year)
        assertEquals("https://www.hdfilmcehennemi.nl/dizi/chicago-med-izle-7/", items[0].detailUrl)
        assertEquals("https://www.hdfilmcehennemi.nl/images/list/poster/chicago-med-izle.webp", items[0].posterUrl)

        assertEquals("Chicago", items[1].title)
        assertEquals("Film", items[1].category)
        assertEquals("2002", items[1].year)
    }

    @Test
    fun mergeGlobalSearchResultsDeduplicatesMatchingSeriesAndPreservesProviderOnlyItems() {
        val tmdbItems = listOf(
            ContentItem(
                id = "tmdb_s_tv_62650",
                title = "Chicago Med",
                posterUrl = "https://image.tmdb.org/t/p/w500/chicago-med.jpg",
                detailUrl = "tmdb://tv/62650?title=Chicago+Med",
                category = "Dizi",
                providerName = "TMDb",
                year = "2015"
            ),
            ContentItem(
                id = "tmdb_s_movie_1574",
                title = "Chicago",
                posterUrl = "https://image.tmdb.org/t/p/w500/chicago.jpg",
                detailUrl = "tmdb://movie/1574?title=Chicago",
                category = "Film",
                providerName = "TMDb",
                year = "2002"
            )
        )
        val hdFilmItems = listOf(
            ContentItem(
                title = "Chicago Med",
                posterUrl = "https://www.hdfilmcehennemi.nl/images/list/poster/chicago-med-izle.webp",
                detailUrl = "https://www.hdfilmcehennemi.nl/dizi/chicago-med-izle-7/",
                category = "Dizi",
                providerName = "HdFilmCehennemi",
                year = "2015"
            ),
            ContentItem(
                title = "Chicago P.D.",
                posterUrl = "https://www.hdfilmcehennemi.nl/images/list/poster/chicago-pd-izle.webp",
                detailUrl = "https://www.hdfilmcehennemi.nl/dizi/chicago-pd-izle/",
                category = "Dizi",
                providerName = "HdFilmCehennemi",
                year = "2014"
            )
        )

        val merged = ProviderContentMatcher.mergeGlobalSearchResults(tmdbItems, hdFilmItems)
        assertEquals(3, merged.size)
        assertEquals("tmdb://tv/62650?title=Chicago+Med", merged[0].detailUrl)
        assertEquals("tmdb://movie/1574?title=Chicago", merged[1].detailUrl)
        assertEquals("https://www.hdfilmcehennemi.nl/dizi/chicago-pd-izle/", merged[2].detailUrl)
    }

    @Test
    fun normalizeForFilterHandlesTurkishIAndDiacriticsConsistently() {
        val target = ProviderContentMatcher.normalizeForFilter("Chicago Med")
        assertTrue(target.contains(ProviderContentMatcher.normalizeForFilter("CHICAGO MED")))
        assertTrue(target.contains(ProviderContentMatcher.normalizeForFilter("chıcago")))

        assertEquals(
            ProviderContentMatcher.normalizeForFilter("İSTANBUL Çığlık"),
            ProviderContentMatcher.normalizeForFilter("istanbul ciglik")
        )
    }

    @Test
    fun parseCatalogAndSearchSupportsFilmMakinesiAndFullHdFilmIzlesene() {
        val filmMakinesiHtml = """
            <html><body>
              <div class="film-list">
                <div class="item-relative">
                  <a class="item" href="/film/matrix-1999-izle/" data-title="The Matrix" data-year="1999">
                    <img data-src="https://filmmakinesi.to/uploads/matrix.webp" />
                    <span class="title">The Matrix</span>
                  </a>
                </div>
              </div>
            </body></html>
        """.trimIndent()

        val fmItems = scraper.parseGenericSearchHtml(
            html = filmMakinesiHtml,
            baseUrl = "https://filmmakinesi.to/arama/?s=matrix",
            domain = "https://filmmakinesi.to",
            providerName = "FilmMakinesi"
        )
        assertEquals(1, fmItems.size)
        assertEquals("The Matrix", fmItems[0].title)
        assertEquals("https://filmmakinesi.to/film/matrix-1999-izle/", fmItems[0].detailUrl)
        assertEquals("https://filmmakinesi.to/uploads/matrix.webp", fmItems[0].posterUrl)
        assertEquals("1999", fmItems[0].year)

        val fullHdHtml = """
            <html><body>
              <ul class="list_content">
                <li class="film">
                  <a class="tt" href="https://www.fullhdfilmizlesene.now/film/the-matrix-1/">
                    <img data-src="https://www.fullhdfilmizlesene.now/poster/matrix.webp" />
                    <span class="film-title">Matrix</span>
                    <span class="film-yil">1999</span>
                  </a>
                </li>
              </ul>
            </body></html>
        """.trimIndent()

        val fhItems = scraper.parseGenericSearchHtml(
            html = fullHdHtml,
            baseUrl = "https://www.fullhdfilmizlesene.now/arama/matrix",
            domain = "https://www.fullhdfilmizlesene.now",
            providerName = "FullHDFilmizlesene"
        )
        assertEquals(1, fhItems.size)
        assertEquals("Matrix", fhItems[0].title)
        assertEquals("https://www.fullhdfilmizlesene.now/film/the-matrix-1/", fhItems[0].detailUrl)
        assertEquals("1999", fhItems[0].year)
    }

    @Test
    fun parseJsonArraySearchResponseParsesHdFilmIzleResults() {
        val json = """
            [
              {
                "name": "The Matrix",
                "slug": "the-matrix-izle",
                "year": "1999",
                "type": "movie",
                "thumb_url": "/uploads/posters/matrix.webp"
              },
              {
                "name": "Breaking Bad",
                "slug": "breaking-bad",
                "year": "2008",
                "type": "tv",
                "thumb_url": "https://www.hdfilmizle.live/uploads/bb.webp"
              }
            ]
        """.trimIndent()

        val items = scraper.parseJsonArraySearchResponse(
            body = json,
            domain = "https://www.hdfilmizle.live",
            providerName = "HDFilmIzle"
        )
        assertEquals(2, items.size)
        assertEquals("The Matrix", items[0].title)
        assertEquals("https://www.hdfilmizle.live/the-matrix-izle/", items[0].detailUrl)
        assertEquals("Film", items[0].category)
        assertEquals("1999", items[0].year)
        assertEquals("Breaking Bad", items[1].title)
        assertEquals("https://www.hdfilmizle.live/dizi/breaking-bad/", items[1].detailUrl)
        assertEquals("Dizi", items[1].category)
    }

    @Test
    fun decodeScxEmbedUrlsAndRapidVidAvExtractDirectHls() {
        fun rot13(input: String): String = buildString(input.length) {
            for (ch in input) {
                append(
                    when (ch) {
                        in 'a'..'z' -> ('a'.code + (ch.code - 'a'.code + 13) % 26).toChar()
                        in 'A'..'Z' -> ('A'.code + (ch.code - 'A'.code + 13) % 26).toChar()
                        else -> ch
                    }
                )
            }
        }
        val b64 = java.util.Base64.getEncoder()
            .encodeToString("https://rapidvid.org/vod/v1test".toByteArray(Charsets.UTF_8))
        val scxToken = rot13(b64)
        val scxHtml = """
            <script>
              var scx = {"atom":{"sx":{"t":{"Altyazılı":["$scxToken"]}}}};
            </script>
        """.trimIndent()

        val embeds = scraper.decodeScxEmbedUrls(scxHtml)
        assertEquals(1, embeds.size)
        assertEquals("https://rapidvid.org/vod/v1test", embeds[0].second)
        assertTrue(embeds[0].first.contains("Atom"))

        // Encode a real /m8/ HLS URL with RapidVid's K9L reverse-shift cipher
        val originalHls = "https://s25.cdnimgs9377.shop/m8/matrix-4k-dual"
        val innerB64 = java.util.Base64.getEncoder().encodeToString(originalHls.toByteArray(Charsets.UTF_8))
        val key = "K9L"
        val shiftedBytes = ByteArray(innerB64.length) { i ->
            val shift = (key[i % key.length].code % 5) + 1
            ((innerB64[i].code + shift) and 0xFF).toByte()
        }
        val outerB64 = java.util.Base64.getEncoder().encodeToString(shiftedBytes)
        val avToken = outerB64.reversed()
        val rapidHtml = """<script>var src = av('$avToken');</script>"""

        assertEquals(originalHls, scraper.decodeRapidVidAv(rapidHtml))
    }

    @Test
    fun decodeVidrameXorSkipsEmptyFirstBlockAndExtractsSecondHlsBlock() {
        fun encodeXor(text: String, key: String, mult: Int, add: Int): String =
            text.indices.joinToString(",") { i ->
                (text[i].code xor key[i % key.length].code xor ((i * mult + add) and 255)).toString()
            }

        val emptyArr = encodeXor("[]", "fc61a75f05", 17, 13)
        val expectedUrl = "https://vs20.photofunny.org/v/Supergirl.2026.WEB-DL.1080p.DUAL.x264-HDM/master.m3u8"
        val urlArr = encodeXor(expectedUrl, "def1b20716", 17, 13)

        val html = """
            <script>
              var subs = JSON.parse((function(d,k){var s="";for(var i=0;i<d.length;i++){s+=String.fromCharCode(d[i]^k.charCodeAt(i%k.length)^((i*17+13)&255));}return s;})([$emptyArr],"fc61a75f05"));
              var file = (function(d,k){var s="";for(var i=0;i<d.length;i++){s+=String.fromCharCode(d[i]^k.charCodeAt(i%k.length)^((i*17+13)&255));}return s;})([$urlArr],"def1b20716");
            </script>
        """.trimIndent()

        assertEquals(expectedUrl, scraper.decodeVidrameXor(html))
    }

    @Test
    fun decodeEmbedPageHtmlIgnoresPlaymixLdJsonTrapAndDecodesCloseLoadSplitCipher() {
        val fakeTrapHtml = """
            <html>
              <head>
                <script type="application/ld+json">
                  {"@type":"VideoObject","contentUrl":"https://closeload.filmmakinesi.to/playmix/fake-404.m3u8"}
                </script>
              </head>
              <body>
                <script>
                  var realUrl = "https://cdn.example.com/hls/real-movie/master.m3u8";
                </script>
              </body>
            </html>
        """.trimIndent()

        val result = scraper.decodeEmbedPageHtml(
            embedHtml = fakeTrapHtml,
            embedUrl = "https://closeload.filmmakinesi.to/e/abc123"
        )
        assertNotNull(result)
        assertEquals("https://cdn.example.com/hls/real-movie/master.m3u8", result!!.streamUrl)
        assertEquals("https://closeload.filmmakinesi.to/", result.headers["Referer"])
    }

    @Test
    fun cloudflareInspectorDetectsFilmMakinesiTurkishWafBlockPage() {
        val wafHtml = """
            <!doctype html>
            <html lang="tr">
              <head><title>Erişim yok · FilmMakinesi</title></head>
              <body>
                <h1>Bu isteğe izin veremiyoruz</h1>
                <p>Siteye tarayıcınızdan girin. Bir uygulama ya da araç üzerinden erişim engellendi.</p>
              </body>
            </html>
        """.trimIndent()

        assertTrue(
            CloudflarePageInspector.isChallengePage(
                title = "Erişim yok · FilmMakinesi",
                bodyText = "Bu isteğe izin veremiyoruz. Siteye tarayıcınızdan girin.",
                html = wafHtml
            )
        )
    }

    @Test
    fun parseHlsMaxResolutionReturnsHighestVariantIncludingCinemascope4K() {
        val masterManifest = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1280x534
            720p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=5500000,RESOLUTION=1920x800
            1080p/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=14500000,RESOLUTION=3840x1600
            2160p/index.m3u8
        """.trimIndent()

        assertEquals(3840 to 1600, scraper.parseHlsMaxResolution(masterManifest))
    }

    @Test
    fun streamCandidateScoringPrefersMasterHlsAndHighestResolution() {
        val score480Mp4 = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/videos/movie_480p.mp4",
            "480p"
        )
        val score720Mp4 = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/videos/movie_720p.mp4",
            "720p"
        )
        val score1080Mp4 = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/videos/movie_1080p.mp4",
            "1080p"
        )
        val score480ChildHls = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/hls/480p/index.m3u8"
        )
        val scoreMasterHls = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/hls/master.m3u8"
        )

        assertTrue(score1080Mp4 > score720Mp4)
        assertTrue(score720Mp4 > score480Mp4)
        assertTrue(scoreMasterHls > score1080Mp4)
        assertTrue(scoreMasterHls > score480ChildHls)

        // Domain names containing "hd" or "fullhd" must not falsely boost a 480p stream above 1080p
        val domain480 = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://fullhdfilmizlesene.example/stream/video_480p.mp4",
            "480p"
        )
        val domain1080 = BackgroundStreamSniffer.scoreStreamCandidateUrl(
            "https://cdn.example.com/stream/video_1080p.mp4",
            "1080p"
        )
        assertTrue(domain1080 > domain480)
    }

    @Test
    fun lowAndChildStreamDetectionCatches480pVariantsButAllowsMasterAnd1080p() {
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/480p/index.m3u8"))
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/sd.m3u8"))
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/stream.m3u8?q=480"))
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/stream.m3u8?q=720p"))
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/video_480p.mp4", "480p"))
        assertTrue(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/video_720p.mp4", "720p"))
        assertFalse(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/master.m3u8"))
        assertFalse(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/hls/master.txt"))
        assertFalse(BackgroundStreamSniffer.isLikelyLowOrChildStream("https://cdn.example.com/video_1080p.mp4", "1080p"))
    }

    @Test
    fun findDirectMediaUrlSelects1080pOverFirstListed480pInMultiQualitySources() {
        val multiQualityScript = """
            <script>
              player.setup({
                sources: [
                  { file: "https://cdn.example.com/v/abc_low.mp4", label: "480p" },
                  { file: "https://cdn.example.com/v/abc_mid.mp4", label: "720p" },
                  { file: "https://cdn.example.com/v/abc_high.mp4", label: "1080p" }
                ]
              });
            </script>
        """.trimIndent()

        val chosen = scraper.findDirectMediaUrl(multiQualityScript)
        assertEquals("https://cdn.example.com/v/abc_high.mp4", chosen)
    }

    @Test
    fun findDirectMediaUrlPrefersMasterM3u8Over480pChunklist() {
        val html = """
            <script>
              var fallback = "https://cdn.example.com/hls/480p/chunklist_480p.m3u8";
              var primary = "https://cdn.example.com/hls/master.m3u8";
            </script>
        """.trimIndent()

        val chosen = scraper.findDirectMediaUrl(html)
        assertEquals("https://cdn.example.com/hls/master.m3u8", chosen)
    }

    @Test
    fun buildPrimarySearchUrlMatchesKnownCustomProviders() {
        val filmModu = SiteProvider(name = "FilmModu", mainUrl = "https://www.filmmodu.nl")
        val filmMakinesi = SiteProvider(name = "FilmMakinesi", mainUrl = "https://filmmakinesi.to")
        val hdFilm = SiteProvider(name = "HdFilmCehennemi", mainUrl = "https://www.hdfilmcehennemi.nl")

        assertEquals(
            "https://www.filmmodu.nl/ara?q=Black+Phone+2",
            scraper.buildPrimarySearchUrl(filmModu, "https://www.filmmodu.nl", "Black Phone 2")
        )
        assertEquals(
            "https://filmmakinesi.to/arama/?s=Black+Phone+2",
            scraper.buildPrimarySearchUrl(filmMakinesi, "https://filmmakinesi.to", "Black Phone 2")
        )
        assertEquals(
            "https://www.hdfilmcehennemi.nl/search/?q=Black+Phone+2",
            scraper.buildPrimarySearchUrl(hdFilm, "https://www.hdfilmcehennemi.nl", "Black Phone 2")
        )
    }

    @Test
    fun resilientDnsIdentifiesTurkishIspSinkholeAndParsesDohJson() {
        val dns = com.example.falcontv.data.scraper.ResilientDns

        assertTrue(dns.isKnownSinkholeIp("195.175.254.2"))
        assertTrue(dns.isKnownSinkholeIp("2a01:358:4014:a00::3"))
        assertTrue(dns.isKnownSinkholeIp("0.0.0.0"))
        assertTrue(dns.isKnownSinkholeIp("127.0.0.1"))
        assertFalse(dns.isKnownSinkholeIp("104.26.8.80"))
        assertFalse(dns.isKnownSinkholeIp("188.114.96.7"))

        val validDohJson = """
            {"Status":0,"Answer":[{"name":"dizipal1603.com.","type":1,"TTL":300,"data":"104.26.8.80"},{"name":"dizipal1603.com.","type":1,"TTL":300,"data":"195.175.254.2"}]}
        """.trimIndent()
        val parsed = dns.parseDohJsonAddresses(validDohJson)
        assertEquals(1, parsed.size)
        assertEquals("104.26.8.80", parsed[0].hostAddress)

        val nxDomainJson = """{"Status":3,"Question":[{"name":"dizipal1063.com.","type":1}]}"""
        assertTrue(dns.parseDohJsonAddresses(nxDomainJson).isEmpty())
    }

    @Test
    fun parseGenericSearchHtmlHandlesDizipalJsonMapPostItemAndTailwindAnchors() {
        // 1. Classic DiziPal /api/search-autocomplete JSON object map
        val dizipalJsonMap = """
            {
              "8491": {
                "title": "Gassal",
                "url": "/dizi/gassal",
                "poster": "/uploads/gassal.webp",
                "type": "series",
                "year": "2024"
              }
            }
        """.trimIndent()
        val mapItems = scraper.parseGenericSearchHtml(
            html = dizipalJsonMap,
            baseUrl = "https://dizipal1603.com/api/search-autocomplete",
            domain = "https://dizipal1603.com",
            providerName = "Dizipal1603"
        )
        assertEquals(1, mapItems.size)
        assertEquals("Gassal", mapItems[0].title)
        assertEquals("https://dizipal1603.com/dizi/gassal", mapItems[0].detailUrl)
        assertEquals("Dizi", mapItems[0].category)
        assertEquals("2024", mapItems[0].year)

        // 2. DiziPal v2 div.post-item HTML
        val v2Html = """
            <html><body>
              <div class="post-item">
                <a href="/dizi/gassal" title="Gassal">
                  <img data-src="/img/gassal.jpg" alt="Gassal" />
                  <span class="title">Gassal</span>
                </a>
              </div>
            </body></html>
        """.trimIndent()
        val v2Items = scraper.parseGenericSearchHtml(
            html = v2Html,
            baseUrl = "https://dizipal3009.com/?s=Gassal",
            domain = "https://dizipal3009.com",
            providerName = "Dizipal3009"
        )
        assertEquals(1, v2Items.size)
        assertEquals("Gassal", v2Items[0].title)
        assertEquals("https://dizipal3009.com/dizi/gassal", v2Items[0].detailUrl)
        assertEquals("Dizi", v2Items[0].category)

        // 3. Tailwind / Next.js classless anchor fallback
        val tailwindHtml = """
            <html><body>
              <main class="grid grid-cols-4 gap-4">
                <a href="/dizi/gassal" class="group block rounded">
                  <img src="/posters/gassal.webp" alt="Gassal" />
                  <h3 class="text-white font-semibold">Gassal</h3>
                </a>
              </main>
            </body></html>
        """.trimIndent()
        val twItems = scraper.parseGenericSearchHtml(
            html = tailwindHtml,
            baseUrl = "https://dizipal1603.com/?s=Gassal",
            domain = "https://dizipal1603.com",
            providerName = "Dizipal1603"
        )
        assertEquals(1, twItems.size)
        assertEquals("Gassal", twItems[0].title)
        assertEquals("https://dizipal1603.com/dizi/gassal", twItems[0].detailUrl)
        assertEquals("Dizi", twItems[0].category)
    }

    @Test
    fun extractEpisodeCodeAndGenericCollectorHandleDizipalEpisodesAndSeasons() {
        assertEquals(
            "S1 B1",
            scraper.extractEpisodeCode("1. Bölüm", "https://dizipal1603.com/dizi/gassal/sezon-1/bolum-1")
        )
        assertEquals(
            "S2 B5",
            scraper.extractEpisodeCode("Bölüm 5", "https://dizipal1603.com/dizi/gassal/sezon-2-bolum-5")
        )
        assertEquals(
            "S1 B10",
            scraper.extractEpisodeCode("10. Bölüm", "https://dizipal3009.com/gassal-10-bolum", fallbackSeason = 1)
        )

        val detailHtml = """
            <html><body>
              <div id="season-options-list">
                <a href="/dizi/gassal/sezon-1">1. Sezon</a>
                <a href="/dizi/gassal/sezon-2">2. Sezon</a>
              </div>
              <div class="episode-item">
                <a href="/dizi/gassal/sezon-1/bolum-1">
                  <div class="episode">1. Sezon 1. Bölüm</div>
                  <div class="name">Ölünce Beni Kim Yıkayacak?</div>
                </a>
              </div>
              <div class="episode-item">
                <a href="/dizi/gassal/sezon-1/bolum-2">
                  <div class="episode">1. Sezon 2. Bölüm</div>
                  <div class="name">İkinci Bölüm</div>
                </a>
              </div>
            </body></html>
        """.trimIndent()
        val doc = org.jsoup.Jsoup.parse(detailHtml, "https://dizipal3009.com/dizi/gassal")
        val episodes = mutableListOf<com.example.falcontv.data.model.Episode>()
        scraper.collectGenericEpisodes(
            doc = doc,
            pageUrl = "https://dizipal3009.com/dizi/gassal",
            detailUrl = "https://dizipal3009.com/dizi/gassal",
            out = episodes
        )
        assertEquals(2, episodes.size)
        assertEquals("S1 B1", episodes[0].episodeCode)
        assertEquals("https://dizipal3009.com/dizi/gassal/sezon-1/bolum-1", episodes[0].url)
        assertEquals("S1 B2", episodes[1].episodeCode)

        val seasonLinks = scraper.findGenericSeasonLinks(doc, "https://dizipal3009.com/dizi/gassal")
        assertTrue(seasonLinks.contains("https://dizipal3009.com/dizi/gassal/sezon-2"))
    }

    @Test
    fun decodeHdFilmSubtitlesParsesDizipalBracketSubtitleFormat() {
        val html = """
            <script>
              new Playerjs({
                id: "player",
                file: "https://cdn.example.com/hls/gassal/master.m3u8",
                subtitle: "[Türkçe]https://cdn.example.com/subs/gassal_tr.vtt,[İngilizce]https://cdn.example.com/subs/gassal_en.vtt"
              });
            </script>
        """.trimIndent()
        val subs = scraper.decodeHdFilmSubtitles(html, "https://embed.example.com/e/123")
        assertEquals(2, subs.size)
        assertEquals("https://cdn.example.com/subs/gassal_tr.vtt", subs[0].url)
        assertEquals("tr", subs[0].language)
        assertEquals("Türkçe", subs[0].label)
        assertEquals("https://cdn.example.com/subs/gassal_en.vtt", subs[1].url)
        assertEquals("en", subs[1].language)
    }

    @Test
    fun directSlugCandidatesAndMatcherSupportCustomSiteGassalLookup() {
        val slugs = scraper.buildDirectSlugCandidates(
            domain = "https://dizipal1603.com",
            title = "Gassal",
            originalTitle = "Gassal",
            expectSeries = true
        )
        assertTrue(slugs.contains("https://dizipal1603.com/dizi/gassal"))
        assertTrue(slugs.contains("https://dizipal1603.com/diziler/gassal"))

        // Neutral custom-site root slug (category = providerName) should match without -30 penalty
        val neutralCandidate = ContentItem(
            title = "Gassal Dizi İzle",
            posterUrl = "",
            detailUrl = "https://ornekdizi.com/gassal/",
            category = "OrnekDizi",
            providerName = "OrnekDizi",
            year = "2024"
        )
        val matched = ProviderContentMatcher.findBestMatch(
            candidates = listOf(neutralCandidate),
            title = "Gassal",
            originalTitle = "Gassal",
            year = "2024",
            expectSeries = true
        )
        assertNotNull(matched)
        assertEquals("https://ornekdizi.com/gassal/", matched!!.detailUrl)
    }

    @Test
    fun restApiV1SearchAndBolumlerEpisodesAndVideoPlaysTokenParseCleanly() {
        val searchJson = """
            {
              "success": true,
              "data": [
                {
                  "id": 14,
                  "title": "Gassal",
                  "slug": "gassal",
                  "year": 2024,
                  "poster_url": "https://dizipalorjinal31.com/storage/posters/300x450/gassal.webp",
                  "type": "series"
                },
                {
                  "id": 185,
                  "title": "Seni Öldürecekler",
                  "slug": "seni-oldurecekler",
                  "year": 2026,
                  "poster_url": "https://dizipalorjinal31.com/storage/posters/300x450/film.webp",
                  "type": "movie"
                }
              ]
            }
        """.trimIndent()
        val parsed = scraper.parseGenericSearchHtml(
            html = searchJson,
            baseUrl = "https://dizipalorjinal31.com/api/v1/search?q=gassal",
            domain = "https://dizipalorjinal31.com",
            providerName = "Dizipalorjinal31"
        )
        assertEquals(2, parsed.size)
        assertEquals("https://dizipalorjinal31.com/diziler/gassal", parsed[0].detailUrl)
        assertEquals("Dizi", parsed[0].category)
        assertEquals("https://dizipalorjinal31.com/storage/posters/300x450/gassal.webp", parsed[0].posterUrl)
        assertEquals("https://dizipalorjinal31.com/filmler/seni-oldurecekler", parsed[1].detailUrl)
        assertEquals("Film", parsed[1].category)

        val detailHtml = """
            <html><body>
              <nav><a href="/bolumler">Bölümler</a></nav>
              <aside><a href="/bolumler/vienna-game-s1b1">Vienna Game 1. Bölüm</a></aside>
              <main>
                <a href="/bolumler/gassal-s1b1">1. Bölüm - Ben, Gassal</a>
                <a href="/bolumler/gassal-s2b10">10. Bölüm - Sezon Finali</a>
              </main>
            </body></html>
        """.trimIndent()
        val doc = org.jsoup.Jsoup.parse(detailHtml, "https://dizipalorjinal31.com/diziler/gassal")
        val episodes = mutableListOf<com.example.falcontv.data.model.Episode>()
        scraper.collectGenericEpisodes(
            doc = doc,
            pageUrl = "https://dizipalorjinal31.com/diziler/gassal",
            detailUrl = "https://dizipalorjinal31.com/diziler/gassal",
            out = episodes
        )
        assertEquals(2, episodes.size)
        assertEquals("S1 B1", episodes[0].episodeCode)
        assertEquals("https://dizipalorjinal31.com/bolumler/gassal-s1b1", episodes[0].url)
        assertEquals("S2 B10", episodes[1].episodeCode)

        val episodeApiJson = """
            {
              "success": true,
              "data": {
                "id": 73,
                "slug": "gassal-s1b1",
                "video_sources": [
                  {
                    "id": 72,
                    "provider": "other",
                    "language_type": "dublaj",
                    "embed_url": "https://videoplays.cfd/player.html?video=37",
                    "is_active": true
                  }
                ]
              }
            }
        """.trimIndent()
        val sources = scraper.parseRestV1VideoSources(episodeApiJson)
        assertEquals(1, sources.size)
        assertEquals("https://videoplays.cfd/player.html?video=37", sources[0].first)
        assertEquals("Türkçe Dublaj", sources[0].second)

        val tokenJson = """
            {
              "video_id": 37,
              "token": "abc.def.ghi",
              "playlist_url": "https://storagedomain.cfd/37/master.m3u8?token=abc.def.ghi",
              "storage_base_url": "https://storagedomain.cfd"
            }
        """.trimIndent()
        val m3u8 = scraper.parseVideoPlaysTokenResponse(tokenJson, "https://videoplays.cfd", "37")
        assertEquals("https://storagedomain.cfd/37/master.m3u8?token=abc.def.ghi", m3u8)
    }

    @Test
    fun ddiziboxSearchJsonHtmlDiscoveryEchoDetectionAndFragmentSeasonsWorkCleanly() {
        // 1. /ara/oneri JSON API (Kız Babası) + skips people array
        val oneriJson = """
            {
              "mode": "exact",
              "primary": "series",
              "counts": {"movies": 0, "series": 1, "anime": 0, "people": 1},
              "movies": [],
              "series": [
                {
                  "id": 1978,
                  "type": "series",
                  "title": "Kız Babası",
                  "url": "https://ddizibox.icu/dizi/kiz-babasi",
                  "poster": "https://ddizibox.icu/storage/tmdb/posters/w780/poster.webp",
                  "year": 2025,
                  "badge": "Dizi"
                }
              ],
              "anime": [],
              "people": [
                {
                  "id": 99,
                  "title": "Some Actor",
                  "url": "https://ddizibox.icu/oyuncu/some-actor"
                }
              ]
            }
        """.trimIndent()
        val jsonItems = scraper.parseGenericSearchHtml(
            html = oneriJson,
            baseUrl = "https://ddizibox.icu/ara/oneri?q=K%C4%B1z%20Babas%C4%B1",
            domain = "https://ddizibox.icu",
            providerName = "Ddizibox"
        )
        assertEquals(1, jsonItems.size)
        assertEquals("Kız Babası", jsonItems[0].title)
        assertEquals("https://ddizibox.icu/dizi/kiz-babasi", jsonItems[0].detailUrl)
        assertEquals("https://ddizibox.icu/storage/tmdb/posters/w780/poster.webp", jsonItems[0].posterUrl)
        assertEquals("Dizi", jsonItems[0].category)
        assertEquals("2025", jsonItems[0].year)

        // 2. /ara?q=... HTML div.sx-item card parsing
        val araHtml = """
            <html>
              <head><title>"Kız Babası" arama sonuçları - DiziBox</title></head>
              <body>
                <section id="diziler" class="sx-sec">
                  <div class="sx-item is-exact">
                    <a href="https://ddizibox.icu/dizi/kiz-babasi" class="group block">
                      <img src="https://ddizibox.icu/storage/tmdb/posters/w342/poster.webp" alt="Kız Babası Dizi izle" />
                      <div>
                        <h3>Kız Babası</h3>
                        <p>2025</p>
                      </div>
                    </a>
                  </div>
                </section>
              </body>
            </html>
        """.trimIndent()
        val htmlItems = scraper.parseGenericSearchHtml(
            html = araHtml,
            baseUrl = "https://ddizibox.icu/ara?q=K%C4%B1z+Babas%C4%B1",
            domain = "https://ddizibox.icu",
            providerName = "Ddizibox"
        )
        assertEquals(1, htmlItems.size)
        assertEquals("Kız Babası", htmlItems[0].title)
        assertEquals("https://ddizibox.icu/dizi/kiz-babasi", htmlItems[0].detailUrl)
        assertEquals("2025", htmlItems[0].year)
        assertEquals("Dizi", htmlItems[0].category)

        // 3. Search endpoint auto-discovery from JSON-LD SearchAction and <form>
        val homepageHtml = """
            <html>
              <head>
                <title>DiziBox - Yabancı Dizi İzle</title>
                <link rel="canonical" href="https://ddizibox.icu/">
                <script type="application/ld+json">
                  {"@type":"WebSite","potentialAction":{"@type":"SearchAction","target":{"@type":"EntryPoint","urlTemplate":"https://ddizibox.icu/ara?q={search_term_string}"}}}
                </script>
              </head>
              <body>
                <form action="https://ddizibox.icu/ara" method="GET">
                  <input type="search" name="q" />
                </form>
              </body>
            </html>
        """.trimIndent()
        val discovered = scraper.discoverSearchEndpointsFromHtml(
            html = homepageHtml,
            pageUrl = "https://ddizibox.icu/?s=K%C4%B1z+Babas%C4%B1",
            query = "Kız Babası"
        )
        assertTrue(discovered.any { it.contains("/ara/oneri?q=") })
        assertTrue(discovered.any { it.contains("/ara?q=") })

        // 4. Homepage echo detection rejects unrelated /?s= homepage response, accepts real matches
        val unrelatedItems = (1..12).map { i ->
            ContentItem(title = "Random Show $i", detailUrl = "https://ddizibox.icu/dizi/show-$i")
        }
        assertTrue(
            scraper.isLikelyHomepageEcho(
                html = homepageHtml,
                requestUrl = "https://ddizibox.icu/?s=K%C4%B1z+Babas%C4%B1",
                finalUrl = "https://ddizibox.icu/?s=K%C4%B1z+Babas%C4%B1",
                domain = "https://ddizibox.icu",
                parsedItems = unrelatedItems,
                query = "Kız Babası"
            )
        )
        assertFalse(
            scraper.isLikelyHomepageEcho(
                html = araHtml,
                requestUrl = "https://ddizibox.icu/ara?q=K%C4%B1z+Babas%C4%B1",
                finalUrl = "https://ddizibox.icu/ara?q=K%C4%B1z+Babas%C4%B1",
                domain = "https://ddizibox.icu",
                parsedItems = htmlItems,
                query = "Kız Babası"
            )
        )

        // 5. Turkish diacritic loose matching & fragment season link parsing (?sezon=2#bolumler)
        assertTrue(scraper.matchesSearchQueryLoosely("Kız Babası", "kiz babasi"))
        assertTrue(scraper.matchesSearchQueryLoosely("Kız Babası", "Kız Babası"))
        assertFalse(scraper.matchesSearchQueryLoosely("Breaking Bad", "Kız Babası"))

        val detailHtml = """
            <html><body>
              <a href="https://ddizibox.icu/dizi/kiz-babasi?sezon=1#bolumler">1. Sezon</a>
              <a href="https://ddizibox.icu/dizi/kiz-babasi?sezon=2#bolumler">2. Sezon</a>
            </body></html>
        """.trimIndent()
        val detailDoc = org.jsoup.Jsoup.parse(detailHtml, "https://ddizibox.icu/dizi/kiz-babasi")
        val seasonLinks = scraper.findGenericSeasonLinks(detailDoc, "https://ddizibox.icu/dizi/kiz-babasi")
        assertTrue(seasonLinks.contains("https://ddizibox.icu/dizi/kiz-babasi?sezon=2"))
    }

    @Test
    fun pilavyerDeferredTemplateAndPlayerJsonExtractionWorksForDdizibox() {
        val episodeHtml = """
            <html><body>
              <template data-tbx-defer>
                <div data-pv="0AVLPHEpcstVVzDjpzCW4Q" class="absolute inset-0 h-full w-full"></div>
                <script src="https://play2.pilavyerplay.top/assets/js/core.js" async></script>
              </template>
            </body></html>
        """.trimIndent()

        val targets = scraper.parsePilavyerEmbedTargets(episodeHtml)
        assertEquals(1, targets.size)
        assertEquals(
            "https://play2.pilavyerplay.top/assets/js/s.php?s=0AVLPHEpcstVVzDjpzCW4Q",
            targets[0].first
        )
        assertEquals("https://play2.pilavyerplay.top", targets[0].second)

        val embedHtml = """
            <!doctype html>
            <html><body>
            <script>window.__PLAYER__ = {"v":"5c6b23df","stream":"https://play2.pilavyerplay.top/api/stream.php?v=5c6b23df\u0026token=abc123","subs":[{"lang":"tr","label":"Turkish","src":"https://play2.pilavyerplay.top/api/sub.php?v=5c6b23df\u0026sid=1\u0026token=abc123"},{"lang":"en","label":"English","src":"https://play2.pilavyerplay.top/api/sub.php?v=5c6b23df\u0026sid=2\u0026token=abc123"}],"audios":[{"name":"a0","lang":"tr","label":"Turkish","default":1}]};</script>
            </body></html>
        """.trimIndent()

        val extracted = scraper.parsePilavyerPlayerJson(
            embedHtml = embedHtml,
            playerBaseUrl = "https://play2.pilavyerplay.top",
            ua = "Mozilla/5.0"
        )
        assertNotNull(extracted)
        assertEquals(
            "https://play2.pilavyerplay.top/api/stream.php?v=5c6b23df&token=abc123",
            extracted!!.streamUrl
        )
        assertEquals("https://play2.pilavyerplay.top/", extracted.referer)
        assertEquals("https://play2.pilavyerplay.top", extracted.headers["Origin"])
        assertEquals(2, extracted.subtitles.size)
        assertEquals("Türkçe", extracted.subtitles[0].label)
        assertEquals("tr", extracted.subtitles[0].language)
        assertEquals("İngilizce", extracted.subtitles[1].label)
        assertEquals(listOf("Türkçe"), extracted.audioTrackHints)
    }

    @Test
    fun pilavyerMasterUrlIsDirectPlayableAndSnifferRejectsDemuxedAudioOrVideoSubPlaylists() {
        val masterUrl = "https://play2.pilavyerplay.top/api/stream.php?v=5c6b23df&token=abc123"
        val videoOnlyChildUrl = "https://play2.pilavyerplay.top/api/stream.php?v=5c6b23df&p=stream_v720%2Findex.m3u8&token=abc123"
        val audioOnlyChildUrl = "https://play2.pilavyerplay.top/api/stream.php?v=5c6b23df&p=stream_a0%2Findex.m3u8&token=abc123"

        assertTrue(com.example.falcontv.data.repository.MediaRepository.isDirectPlayableStreamUrl(masterUrl))
        assertFalse(com.example.falcontv.data.scraper.BackgroundStreamSniffer.isLikelyChildHlsPlaylist(masterUrl))
        assertTrue(com.example.falcontv.data.scraper.BackgroundStreamSniffer.isLikelyChildHlsPlaylist(videoOnlyChildUrl))
        assertTrue(
            com.example.falcontv.data.scraper.BackgroundStreamSniffer.AUDIO_ONLY_PLAYLIST_REGEX
                .containsMatchIn(audioOnlyChildUrl.lowercase().replace("%2f", "/"))
        )
        assertTrue(
            com.example.falcontv.data.scraper.BackgroundStreamSniffer.scoreStreamCandidateUrl(masterUrl) >
                com.example.falcontv.data.scraper.BackgroundStreamSniffer.scoreStreamCandidateUrl(videoOnlyChildUrl)
        )
    }

    @Test
    fun parseHlsMaxResolutionAndVariantAndDurationExtracts1080pAndVodLength() {
        val scraper = com.example.falcontv.data.scraper.SiteProviderScraper()
        val masterManifest = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=2400000,RESOLUTION=1280x720
            v720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=5200000,RESOLUTION=1920x800
            v1080/index.m3u8
        """.trimIndent()

        val (w, h, uri) = scraper.parseHlsMaxResolutionAndVariant(masterManifest)
        assertEquals(1920, w)
        assertEquals(800, h)
        assertEquals("v1080/index.m3u8", uri)

        val vodPlaylist = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-TARGETDURATION:10
            #EXTINF:10.0,
            seg0.ts
            #EXTINF:10.5,
            seg1.ts
            #EXTINF:9.5,
            seg2.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        assertEquals(30_000L, scraper.parseHlsPlaylistDurationMs(vodPlaylist))

        // Live playlist without ENDLIST and short duration returns 0 (uncertain)
        val livePlaylist = """
            #EXTM3U
            #EXTINF:6.0,
            live0.ts
            #EXTINF:6.0,
            live1.ts
        """.trimIndent()
        assertEquals(0L, scraper.parseHlsPlaylistDurationMs(livePlaylist))
    }
}
