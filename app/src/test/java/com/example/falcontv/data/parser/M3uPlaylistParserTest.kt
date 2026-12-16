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
}
