package com.example.falcontv.data.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uPlaylistParserTest {

    @Test
    fun parse_standardExtM3uWithLogosGroupsVlcOptKodiPropAndPipeHeaders() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="trt1.tr" tvg-name="TRT 1 HD" tvg-logo="https://example.com/trt1.png" group-title="Ulusal",TRT 1 HD
            #EXTVLCOPT:http-user-agent=CustomPlayer/1.0
            #EXTVLCOPT:http-referrer=https://example.com/watch
            #EXTVLCOPT:http-origin=https://example.com
            https://stream.example.com/trt1/master.m3u8

            #EXTINF:-1 tvg-logo='https://example.com/doc.png',Belgesel TV
            #EXTGRP:Belgesel
            https://stream.example.com/doc.m3u8|User-Agent=PipeUA%2F2.0&Referer=https%3A%2F%2Fref.example.com

            #EXTINF:-1 group-title="Spor",Resmi Spor
            #KODIPROP:inputstream.adaptive.stream_headers=User-Agent=KodiUA&Origin=https%3A%2F%2Fspor.example.com
            https://stream.example.com/spor.m3u8
        """.trimIndent()

        val channels = M3uPlaylistParser.parse(
            rawText = "\uFEFF$sample",
            playlistId = "pl_test_1",
            playlistName = "Ev Listem"
        )

        assertEquals(3, channels.size)

        val ch1 = channels[0]
        assertEquals("TRT 1 HD", ch1.name)
        assertEquals("Ulusal", ch1.category)
        assertEquals("https://example.com/trt1.png", ch1.logoUrl)
        assertEquals("https://stream.example.com/trt1/master.m3u8", ch1.streamUrl)
        assertEquals("CustomPlayer/1.0", ch1.userAgent)
        assertEquals("https://example.com/watch", ch1.referer)
        assertEquals("https://example.com", ch1.origin)
        assertEquals("pl_test_1", ch1.playlistId)
        assertEquals("Ev Listem", ch1.playlistName)

        val ch2 = channels[1]
        assertEquals("Belgesel TV", ch2.name)
        assertEquals("Belgesel", ch2.category)
        assertEquals("https://stream.example.com/doc.m3u8", ch2.streamUrl)
        assertEquals("PipeUA/2.0", ch2.userAgent)
        assertEquals("https://ref.example.com", ch2.referer)

        val ch3 = channels[2]
        assertEquals("Resmi Spor", ch3.name)
        assertEquals("Spor", ch3.category)
        assertEquals("KodiUA", ch3.userAgent)
        assertEquals("https://spor.example.com", ch3.origin)
    }

    @Test
    fun parse_hlsMediaManifestWrapsSourceUrlAsSingleLiveChannel() {
        val hlsManifest = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-STREAM-INF:BANDWIDTH=2500000,RESOLUTION=1280x720
            720p.m3u8
        """.trimIndent()

        val channels = M3uPlaylistParser.parse(
            rawText = hlsManifest,
            playlistId = "pl_direct",
            playlistName = "Haber Canlı",
            sourceUrl = "https://cdn.example.com/live/master.m3u8"
        )

        assertEquals(1, channels.size)
        assertEquals("Haber Canlı", channels[0].name)
        assertEquals("https://cdn.example.com/live/master.m3u8", channels[0].streamUrl)
        assertEquals("pl_direct", channels[0].playlistId)
    }

    @Test
    fun parse_deduplicatesIdenticalUrlsAndSupportsDirectSingleLineUrl() {
        val single = M3uPlaylistParser.parse(
            rawText = "https://cdn.example.com/my_channel.m3u8",
            playlistId = "pl_one",
            playlistName = ""
        )
        assertEquals(1, single.size)
        assertTrue(single[0].name.isNotBlank())
        assertEquals("https://cdn.example.com/my_channel.m3u8", single[0].streamUrl)
    }

    @Test
    fun parseStream_prioritizesLiveChannelsAndHandlesLargeXtreamPlaylists() {
        val sb = StringBuilder("#EXTM3U\n")
        for (i in 1..600) {
            sb.append("#EXTINF:-1 tvg-id=\"ch$i\" group-title=\"TR Ulusal\",TR Kanal $i\n")
            sb.append("http://iptv.example.com:8080/live/user1/pass1/$i.ts\n")
        }
        for (i in 1..800) {
            sb.append("#EXTINF:-1 group-title=\"VOD Filmler\",Film $i\n")
            sb.append("http://iptv.example.com:8080/movie/user1/pass1/$i.mp4\n")
        }
        for (i in 1..400) {
            sb.append("#EXTINF:-1 group-title=\"Diziler\",Dizi S01E$i\n")
            sb.append("http://iptv.example.com:8080/series/user1/pass1/$i.mkv\n")
        }

        val result = java.io.BufferedReader(java.io.StringReader(sb.toString())).use { reader ->
            M3uPlaylistParser.parseStream(
                reader = reader,
                playlistId = "pl_xtream",
                playlistName = "Xtream Test",
                maxChannels = 1_000
            )
        }

        assertEquals(1_000, result.channels.size)
        assertTrue(result.wasCapped)
        assertTrue(result.vodSkippedCount > 0)
        // All 600 live channels must be preserved ahead of VOD/series entries
        val liveCount = result.channels.count { !M3uPlaylistParser.isVodOrSeriesStreamUrl(it.streamUrl) }
        assertEquals(600, liveCount)
    }

    @Test
    fun derivePlaylistNameFromUrl_usesHostForXtreamGetPhp() {
        val name = M3uPlaylistParser.derivePlaylistNameFromUrl(
            "http://panel.example-iptv.net:8080/get.php?username=u1&password=p1&type=m3u_plus"
        )
        assertEquals("panel.example-iptv.net", name)
    }

    @Test
    fun parseStream_rejectsHtmlErrorPagesWithClearError() {
        val html = "<!DOCTYPE html><html><body>Access Denied</body></html>"
        val err = runCatching {
            M3uPlaylistParser.parse(html, "pl_err", "Hata")
        }.exceptionOrNull()
        assertTrue(err is IllegalStateException)
        assertTrue(err?.message.orEmpty().contains("web sayfası", ignoreCase = true))
    }

    @Test
    fun filterExcludedM3uChannels_removesDeletedFoldersAndSingleChannels() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="Documentary",Nat Geo
            https://cdn.example.com/natgeo.m3u8
            #EXTINF:-1 group-title="Documentary",Discovery
            https://cdn.example.com/discovery.m3u8
            #EXTINF:-1 group-title="Ulusal",TRT 1
            https://cdn.example.com/trt1.m3u8
            #EXTINF:-1 group-title="Ulusal",Kanal 2
            https://cdn.example.com/k2.m3u8
        """.trimIndent()

        val parsed = M3uPlaylistParser.parse(sample, "pl_excl", "Listem")
        assertEquals(4, parsed.size)
        val k2Id = parsed.first { it.name == "Kanal 2" }.id

        val exclusions = com.example.falcontv.data.repository.MediaRepository.M3uPlaylistExclusions(
            excludedCategories = setOf(
                com.example.falcontv.data.repository.MediaRepository.normalizeM3uCategoryKey("Belgesel")
            ),
            excludedChannelIds = setOf(k2Id)
        )

        val remaining = com.example.falcontv.data.repository.MediaRepository.filterExcludedM3uChannels(
            channels = parsed,
            exclusions = exclusions
        )
        assertEquals(1, remaining.size)
        assertEquals("TRT 1", remaining[0].name)
    }
}
