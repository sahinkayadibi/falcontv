package com.example.falcontv.data.scraper

import com.example.falcontv.data.model.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class StreamPlaybackUtilsTest {

    @Test
    fun normalizeHeadersPreservesAllFourHeadersAndDerivesOriginFromReferer() {
        val item = MediaItem(
            title = "Tuzlu Kahve - 16. Bölüm",
            streamUrl = "https://cdn.example.com/hls/master.m3u8",
            headers = mapOf(
                "cookie" to "cf_clearance=abc123; session=xyz",
                "referer" to "https://embed.example.net/player/16",
                "X-Custom" to "1"
            ),
            userAgent = "CustomAgent/1.0"
        )

        val normalized = StreamPlaybackUtils.normalizeHeadersForMediaItem(item)

        assertEquals("CustomAgent/1.0", normalized.userAgent)
        assertEquals("https://embed.example.net/player/16", normalized.referer)
        assertEquals("https://embed.example.net", normalized.origin)
        assertEquals("cf_clearance=abc123; session=xyz", normalized.cookie)
        assertEquals("CustomAgent/1.0", normalized.requestHeaders["User-Agent"])
        assertEquals("https://embed.example.net/player/16", normalized.requestHeaders["Referer"])
        assertEquals("https://embed.example.net", normalized.requestHeaders["Origin"])
        assertEquals("cf_clearance=abc123; session=xyz", normalized.requestHeaders["Cookie"])
        assertEquals("1", normalized.requestHeaders["X-Custom"])
    }

    @Test
    fun mergeCookieHeadersDeduplicatesByNameKeepingPrimary() {
        val merged = StreamPlaybackUtils.mergeCookieHeaders(
            primary = "cf_clearance=fresh; token=1",
            secondary = "cf_clearance=stale; other=2"
        )
        assertEquals("cf_clearance=fresh; token=1; other=2", merged)
    }

    @Test
    fun detectsTimeoutAndHttpStatusAndCacheRefreshEligibility() {
        val timeoutErr = RuntimeException("wrap", SocketTimeoutException("Read timed out"))
        assertTrue(StreamPlaybackUtils.isTimeoutFailure(timeoutErr))
        assertTrue(StreamPlaybackUtils.shouldRefreshCachedStream(null, isTimeout = true))

        val http403 = Exception("Bölüm sayfası yüklenemedi: HTTP 403")
        assertEquals(403, StreamPlaybackUtils.extractHttpStatusCode(http403))
        assertTrue(StreamPlaybackUtils.shouldRefreshCachedStream(403, isTimeout = false))
        assertTrue(StreamPlaybackUtils.shouldRefreshCachedStream(410, isTimeout = false))
        assertFalse(StreamPlaybackUtils.shouldRefreshCachedStream(404, isTimeout = false))
    }

    @Test
    fun describeFailureReasonFormatsHttpStatusAndSocketTimeoutClearly() {
        val ioErr = IOException("fail", SocketTimeoutException("connect timed out"))
        val desc = StreamPlaybackUtils.describeFailureReason(ioErr)
        assertTrue(desc.startsWith("SocketTimeoutException"))
        assertEquals("HTTP 410", StreamPlaybackUtils.describeFailureReason(null, explicitHttpCode = 410))
    }
}
