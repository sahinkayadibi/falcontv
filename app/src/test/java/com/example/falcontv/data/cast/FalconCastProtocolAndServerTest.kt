package com.example.falcontv.data.cast

import android.provider.Settings
import com.example.falcontv.data.model.SubtitleTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class FalconCastProtocolAndServerTest {

    @Test
    fun payloadJsonRoundtripAndMediaItemMapping_preservesContentEpisodeAndPosition() {
        val original = CastPlaybackPayload(
            contentId = "tmdb-tv-1399-s1e3",
            title = "Game of Thrones",
            streamUrl = "https://cdn.example.com/hls/master.m3u8",
            episodeLabel = "S01E03 • Lord Snow",
            episodeUrl = "tmdb://tv/1399/s/1/e/3",
            contentDetailUrl = "tmdb://tv/1399",
            posterUrl = "https://image.tmdb.org/t/p/w500/poster.jpg",
            category = "HDFilmCehennemi",
            positionMs = 1_245_000L,
            durationMs = 3_480_000L,
            isSeries = true,
            isLiveTv = false,
            headers = mapOf("Referer" to "https://player.example.com/", "Origin" to "https://player.example.com"),
            userAgent = "Mozilla/5.0 TestAgent",
            referer = "https://player.example.com/",
            origin = "https://player.example.com",
            subtitles = listOf(
                SubtitleTrack(
                    url = "https://cdn.example.com/subs/tr.vtt",
                    label = "Türkçe",
                    language = "tr"
                )
            ),
            senderDeviceName = "Pixel 9"
        )

        val json = FalconCastProtocol.toJson(original)
        val parsed = FalconCastProtocol.parsePayload(json)
        assertNotNull(parsed)
        parsed!!

        assertEquals(original.contentId, parsed.contentId)
        assertEquals(original.title, parsed.title)
        assertEquals(original.streamUrl, parsed.streamUrl)
        assertEquals(original.episodeLabel, parsed.episodeLabel)
        assertEquals(original.positionMs, parsed.positionMs)
        assertEquals(original.headers, parsed.headers)
        assertEquals(1, parsed.subtitles.size)
        assertEquals("Türkçe", parsed.subtitles.first().label)

        val mediaItem = FalconCastProtocol.toMediaItem(parsed)
        assertEquals("tmdb-tv-1399-s1e3", mediaItem.id)
        assertEquals("Game of Thrones - S01E03 • Lord Snow", mediaItem.title)
        assertEquals("https://cdn.example.com/hls/master.m3u8", mediaItem.streamUrl)
        assertEquals(1_245_000L, mediaItem.startPositionMs)
        assertEquals("https://player.example.com/", mediaItem.referer)
        assertEquals("Mozilla/5.0 TestAgent", mediaItem.userAgent)
        assertEquals(1, mediaItem.subtitles.size)
    }

    @Test
    fun parsePayload_rejectsInvalidUrlsAndClampsNegativePosition() {
        assertNull(FalconCastProtocol.parsePayload(""))
        assertNull(FalconCastProtocol.parsePayload("""{"title":"Test","streamUrl":""}"""))
        assertNull(FalconCastProtocol.parsePayload("""{"title":"Test","streamUrl":"file:///etc/passwd"}"""))

        val clamped = FalconCastProtocol.parsePayload(
            """{"contentId":"1","title":"Film","streamUrl":"https://example.com/video.mp4","positionMs":-5000}"""
        )
        assertNotNull(clamped)
        assertEquals(0L, clamped!!.positionMs)
    }

    @Test
    fun toMediaItem_forLiveTvResetsStartPositionToZero() {
        val livePayload = CastPlaybackPayload(
            contentId = "trt-1",
            title = "TRT 1",
            streamUrl = "https://tv.example.com/trt1.m3u8",
            positionMs = 95_000L,
            isLiveTv = true
        )

        val mediaItem = FalconCastProtocol.toMediaItem(livePayload)
        assertEquals(0L, mediaItem.startPositionMs)
        assertEquals("Canlı TV", mediaItem.category)
    }

    @Test
    fun serviceTypeMatchingAndSanitization_handlesDotAndUtf8Limit() {
        assertTrue(FalconCastProtocol.matchesServiceType("_falcontv._tcp."))
        assertTrue(FalconCastProtocol.matchesServiceType("_falcontv._tcp"))
        assertTrue(FalconCastProtocol.matchesServiceType("_FALCONTV._TCP."))
        assertFalse(FalconCastProtocol.matchesServiceType("_googlecast._tcp."))
        assertFalse(FalconCastProtocol.matchesServiceType(null))

        val longTurkishName = "FALCON TV (Çok Uzun Salon Televizyonu Şeker Ğüzel İçerik Cihazı Model 2026)"
        val sanitized = FalconCastProtocol.sanitizeServiceName(longTurkishName)
        assertTrue(
            sanitized.toByteArray(StandardCharsets.UTF_8).size <= FalconCastProtocol.MAX_SERVICE_NAME_BYTES
        )
        assertTrue(sanitized.startsWith("FALCON TV"))
    }

    @Test
    fun formatPosition_formatsMinutesAndHoursCorrectly() {
        assertEquals("00:00", FalconCastProtocol.formatPosition(0L))
        assertEquals("02:05", FalconCastProtocol.formatPosition(125_000L))
        assertEquals("1:05:09", FalconCastProtocol.formatPosition(3_909_000L))
    }

    @Test
    fun localHttpServerAndClient_roundtripPingAndPlayCommand() {
        val latch = CountDownLatch(1)
        val received = AtomicReference<CastPlaybackPayload?>(null)
        val server = FalconCastServer(
            deviceNameProvider = { "FALCON TV (Salon)" },
            onCastPlaybackReceived = { payload ->
                received.set(payload)
                latch.countDown()
            },
            preferredPort = 0
        )

        val port = server.start()
        assertTrue("Server should bind to an available port", port > 0)
        assertTrue(server.isRunning)

        try {
            val pingResult = FalconCastClient.pingHost("127.0.0.1", port)
            assertTrue(pingResult.isSuccess)
            assertEquals("FALCON TV (Salon)", pingResult.getOrNull()?.deviceName)

            val payload = CastPlaybackPayload(
                contentId = "movie-42",
                title = "Inception",
                streamUrl = "https://cdn.example.com/inception/1080p.m3u8",
                episodeLabel = "",
                positionMs = 2_715_000L,
                durationMs = 8_880_000L,
                headers = mapOf("Referer" to "https://cdn.example.com/")
            )

            val sendResult = FalconCastClient.sendPlaybackToHost("127.0.0.1", port, payload)
            assertTrue("Expected cast POST to succeed", sendResult.isSuccess)
            assertTrue(latch.await(3, TimeUnit.SECONDS))

            val captured = received.get()
            assertNotNull(captured)
            assertEquals("movie-42", captured!!.contentId)
            assertEquals("Inception", captured.title)
            assertEquals("https://cdn.example.com/inception/1080p.m3u8", captured.streamUrl)
            assertEquals(2_715_000L, captured.positionMs)
            assertEquals("https://cdn.example.com/", captured.headers["Referer"])

            val invalidResult = FalconCastClient.sendPlaybackToHost(
                "127.0.0.1",
                port,
                CastPlaybackPayload(title = "Empty", streamUrl = "")
            )
            assertTrue("Expected empty streamUrl to be rejected with HTTP 400", invalidResult.isFailure)
        } finally {
            server.stop()
            assertFalse(server.isRunning)
        }
    }

    @Test
    fun systemCastFallback_prioritizesActionCastSettings() {
        assertEquals(Settings.ACTION_CAST_SETTINGS, SystemCastFallback.fallbackActions.first())
        assertTrue(SystemCastFallback.fallbackActions.contains(Settings.ACTION_DISPLAY_SETTINGS))
        assertTrue(SystemCastFallback.fallbackActions.contains(Settings.ACTION_SETTINGS))
    }
}
