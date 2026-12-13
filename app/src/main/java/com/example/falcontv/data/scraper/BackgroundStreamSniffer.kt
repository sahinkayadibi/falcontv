package com.example.falcontv.data.scraper

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.falcontv.data.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume

data class StreamResult(
    val url: String,
    val cookie: String? = null,
    val referer: String? = null,
    val origin: String? = null,
    val userAgent: String? = null,
    val subtitles: List<SubtitleTrack> = emptyList()
)

data class SilentPageResult(
    val html: String,
    val cookie: String,
    val userAgent: String,
    val finalUrl: String
)

/**
 * Distinguishes real site pages from Cloudflare / DDoS-Guard interstitial challenge pages.
 * Deliberately avoids matching generic "cloudflare" substrings because real pages commonly
 * include harmless scripts such as `/cdn-cgi/scripts/.../cloudflare-static/email-decode.min.js`.
 */
object CloudflarePageInspector {

    private val CHALLENGE_TITLE_MARKERS = listOf(
        "just a moment",
        "bir dakika",
        "attention required",
        "checking your browser",
        "ddos-guard",
        "security check",
        "güvenlik doğrulaması",
        "erişim yok",
        "erisim yok"
    )

    private val CHALLENGE_BODY_MARKERS = listOf(
        "verify you are human",
        "gerçek kişi olduğunuzu doğrulayın",
        "insan olduğunuzu doğrulayın",
        "checking if the site connection is secure",
        "enable javascript and cookies to continue",
        "please wait while your request is being verified",
        "performing security verification",
        "bu isteğe izin veremiyoruz",
        "siteye tarayıcınızdan girin",
        "bir uygulama ya da araç üzerinden"
    )

    private val CHALLENGE_HTML_MARKERS = listOf(
        "window._cf_chl_opt",
        "/cdn-cgi/challenge-platform/h/",
        "/cdn-cgi/challenge-platform/scripts/precursor/",
        "challenges.cloudflare.com/turnstile",
        "id=\"challenge-running\"",
        "id=\"challenge-form\"",
        "class=\"cf-turnstile\""
    )

    private val REAL_CONTENT_HTML_MARKERS = listOf(
        "alternative-links",
        "seasons-tab-content",
        "post-info-content",
        "video-container",
        "season-episode",
        "video-area",
        "card-video",
        "search-result",
        "section-title",
        "film-list",
        "after-player",
        "item-relative",
        "ozet-ic",
        "izle-titles"
    )

    fun isChallengePage(title: String, bodyText: String, html: String): Boolean {
        val lowerTitle = title.lowercase()
        if (CHALLENGE_TITLE_MARKERS.any { lowerTitle.contains(it) }) return true

        val lowerBody = bodyText.lowercase()
        if (CHALLENGE_BODY_MARKERS.any { lowerBody.contains(it) }) return true

        val lowerHtml = html.lowercase()
        val hasRealContent = REAL_CONTENT_HTML_MARKERS.any { lowerHtml.contains(it) } ||
            (html.length > 15_000 && lowerHtml.contains("<h1") && !lowerHtml.contains("window._cf_chl_opt"))
        if (hasRealContent) return false

        return CHALLENGE_HTML_MARKERS.any { lowerHtml.contains(it) }
    }

    fun isReadyRealPage(title: String, bodyText: String, html: String): Boolean {
        if (html.length < 1_500) return false
        if (isChallengePage(title, bodyText, html)) return false
        val lowerHtml = html.lowercase()
        return REAL_CONTENT_HTML_MARKERS.any { lowerHtml.contains(it) } ||
            (title.isNotBlank() && html.length > 4_000)
    }
}

/**
 * Invisible WebView helper for:
 * 1) Silently resolving Cloudflare JS challenges and fetching rendered page HTML without showing any website UI.
 * 2) Executing embed players (Close / Rapidrame / JWPlayer) in the background to extract the real HLS/MP4 stream URL.
 */
class BackgroundStreamSniffer(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Loads [pageUrl] inside an invisible off-screen WebView using the device's native WebView User-Agent
     * so Cloudflare's managed JS challenge auto-passes silently without opening a browser UI.
     */
    suspend fun fetchPageSilently(
        pageUrl: String,
        timeoutMs: Long = 8_000L
    ): Result<SilentPageResult> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val isResumed = AtomicBoolean(false)
            var webView: WebView? = null
            val activeUrlRef = AtomicReference(pageUrl)

            lateinit var pollRunnable: Runnable
            lateinit var timeoutRunnable: Runnable

            val cleanup = {
                mainHandler.removeCallbacks(timeoutRunnable)
                mainHandler.removeCallbacks(pollRunnable)
                mainHandler.post {
                    try {
                        webView?.stopLoading()
                        webView?.destroy()
                        webView = null
                    } catch (_: Exception) {
                    }
                }
            }

            fun fail(message: String) {
                if (isResumed.compareAndSet(false, true)) {
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception(message)))
                    }
                }
            }

            timeoutRunnable = Runnable {
                fail("Sessiz sayfa yükleme zaman aşımına uğradı (${timeoutMs / 1_000} sn).")
            }

            pollRunnable = Runnable {
                val view = webView
                if (isResumed.get() || view == null) return@Runnable
                val nativeUa = view.settings.userAgentString
                val cookieManager = CookieManager.getInstance()

                view.evaluateJavascript(
                    "(function(){return JSON.stringify({title:document.title||'',text:document.body?document.body.innerText:'',html:document.documentElement?document.documentElement.outerHTML:''});})()"
                ) { value ->
                    if (isResumed.get() || value == null || value == "null") {
                        if (!isResumed.get()) mainHandler.postDelayed(pollRunnable, 160L)
                        return@evaluateJavascript
                    }
                    try {
                        val jsonText = JSONTokener(value).nextValue() as? String
                        if (jsonText != null) {
                            val page = JSONObject(jsonText)
                            val title = page.optString("title")
                            val body = page.optString("text")
                            val html = page.optString("html")
                            if (CloudflarePageInspector.isReadyRealPage(title, body, html) &&
                                isResumed.compareAndSet(false, true)
                            ) {
                                cookieManager.flush()
                                val currentUrl = activeUrlRef.get()
                                val cookieHeader = listOfNotNull(
                                    cookieManager.getCookie(currentUrl),
                                    cookieManager.getCookie(pageUrl)
                                ).firstOrNull { it.isNotBlank() }.orEmpty()
                                cleanup()
                                if (continuation.isActive) {
                                    continuation.resume(
                                        Result.success(
                                            SilentPageResult(
                                                html = html,
                                                cookie = cookieHeader,
                                                userAgent = nativeUa,
                                                finalUrl = currentUrl
                                            )
                                        )
                                    )
                                }
                                return@evaluateJavascript
                            }
                        }
                    } catch (_: Exception) {
                    }
                    if (!isResumed.get()) {
                        mainHandler.postDelayed(pollRunnable, 160L)
                    }
                }
            }

            mainHandler.postDelayed(timeoutRunnable, timeoutMs)

            try {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)

                webView = WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Keep native WebView User-Agent so Client Hints (Sec-CH-UA) match Cloudflare checks
                    }
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            val msg = consoleMessage?.message().orEmpty()
                            val src = consoleMessage?.sourceId().orEmpty()
                            if (consoleMessage?.messageLevel() == ConsoleMessage.MessageLevel.ERROR &&
                                (src.contains("challenge-platform", ignoreCase = true) ||
                                    src.contains("turnstile", ignoreCase = true)) &&
                                msg.contains("SyntaxError", ignoreCase = true)
                            ) {
                                fail("WebView sürümü Cloudflare challenge betiğini çalıştıramadı.")
                            }
                            return super.onConsoleMessage(consoleMessage)
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            if (!url.isNullOrBlank()) activeUrlRef.set(url)
                            super.onPageStarted(view, url, favicon)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) activeUrlRef.set(url)
                            super.onPageFinished(view, url)
                            if (!isResumed.get()) {
                                mainHandler.removeCallbacks(pollRunnable)
                                mainHandler.postDelayed(pollRunnable, 80L)
                            }
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString()
                            if (!url.isNullOrBlank() && shouldBlockNonEssentialResource(url, blockStylesheets = false)) {
                                return emptyBlockedResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    loadUrl(pageUrl)
                    mainHandler.postDelayed(pollRunnable, 350L)
                }
            } catch (e: Exception) {
                fail(e.localizedMessage ?: "Sessiz WebView başlatılamadı.")
            }

            continuation.invokeOnCancellation {
                isResumed.set(true)
                cleanup()
            }
        }
    }

    suspend fun sniffStreamUrl(
        pageUrl: String,
        timeoutMs: Long = 15_000L,
        referer: String? = null
    ): Result<StreamResult> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val isResumed = AtomicBoolean(false)
            val isCapturingSubtitles = AtomicBoolean(false)
            var webView: WebView? = null
            val activePageUrlRef = AtomicReference(pageUrl)
            val effectiveUaRef = AtomicReference("")
            val collectedSubtitles = Collections.synchronizedList(mutableListOf<SubtitleTrack>())

            lateinit var timeoutRunnable: Runnable
            lateinit var jsProbeRunnable: Runnable
            val pendingChildFallbackRef = AtomicReference<Runnable?>(null)

            val cleanup = {
                mainHandler.removeCallbacks(timeoutRunnable)
                mainHandler.removeCallbacks(jsProbeRunnable)
                pendingChildFallbackRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                mainHandler.post {
                    try {
                        webView?.stopLoading()
                        webView?.destroy()
                        webView = null
                    } catch (_: Exception) {
                    }
                }
            }

            fun mergeSubtitles(extra: List<SubtitleTrack>): List<SubtitleTrack> {
                val byUrl = LinkedHashMap<String, SubtitleTrack>()
                for (sub in extra) {
                    if (sub.url.startsWith("http") && !isThumbnailVtt(sub.url, sub.label)) {
                        byUrl[sub.url] = sub
                    }
                }
                synchronized(collectedSubtitles) {
                    for (sub in collectedSubtitles) {
                        if (sub.url.startsWith("http") && !isThumbnailVtt(sub.url, sub.label)) {
                            byUrl.putIfAbsent(sub.url, sub)
                        }
                    }
                }
                return byUrl.values.toList()
            }

            fun finishWithStream(
                foundUrl: String,
                reqReferer: String?,
                reqOrigin: String?,
                cookieHeader: String?,
                extraSubtitles: List<SubtitleTrack> = emptyList()
            ) {
                if (!isResumed.compareAndSet(false, true)) return
                val finalSubs = mergeSubtitles(extraSubtitles)
                val currentActivePage = activePageUrlRef.get()
                val currentUa = effectiveUaRef.get()
                cleanup()
                if (continuation.isActive) {
                    continuation.resume(
                        Result.success(
                            StreamResult(
                                url = foundUrl,
                                cookie = cookieHeader,
                                referer = reqReferer ?: currentActivePage,
                                origin = reqOrigin ?: extractOrigin(reqReferer ?: currentActivePage),
                                userAgent = currentUa.ifBlank { null },
                                subtitles = finalSubs
                            )
                        )
                    )
                }
            }

            timeoutRunnable = Runnable {
                if (isResumed.compareAndSet(false, true)) {
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(
                            Result.failure(Exception("Video akış adresi zaman aşımına uğradı (${timeoutMs / 1_000} sn)."))
                        )
                    }
                }
            }

            val jsProbeScript = """
                (function() {
                  var result = { stream: '', tracks: [] };
                  function addTrack(file, label, kind) {
                    if (!file) return;
                    var k = (kind || '').toLowerCase();
                    if (k === 'thumbnails' || k === 'chapters' || k === 'metadata') return;
                    result.tracks.push({ file: String(file), label: String(label || ''), kind: k });
                  }
                  try {
                    if (typeof jwplayer === 'function') {
                      var p = jwplayer();
                      if (p && typeof p.getPlaylist === 'function') {
                        var pl = p.getPlaylist();
                        if (pl && pl.length > 0) {
                          if (pl[0].file) result.stream = pl[0].file;
                          if (!result.stream && pl[0].sources && pl[0].sources.length > 0) {
                            for (var i = 0; i < pl[0].sources.length; i++) {
                              if (pl[0].sources[i] && pl[0].sources[i].file) {
                                result.stream = pl[0].sources[i].file;
                                break;
                              }
                            }
                          }
                          if (pl[0].tracks && pl[0].tracks.length > 0) {
                            for (var t = 0; t < pl[0].tracks.length; t++) {
                              var tr = pl[0].tracks[t];
                              if (tr) addTrack(tr.file || tr.src, tr.label || tr.name, tr.kind);
                            }
                          }
                        }
                      }
                      if (!result.stream && p && typeof p.getPlaylistItem === 'function') {
                        var item = p.getPlaylistItem();
                        if (item && item.file) result.stream = item.file;
                        if (!result.stream && item && item.sources && item.sources.length > 0 && item.sources[0].file) {
                          result.stream = item.sources[0].file;
                        }
                        if (item && item.tracks && item.tracks.length > 0) {
                          for (var t2 = 0; t2 < item.tracks.length; t2++) {
                            var tr2 = item.tracks[t2];
                            if (tr2) addTrack(tr2.file || tr2.src, tr2.label || tr2.name, tr2.kind);
                          }
                        }
                      }
                      if (!result.stream && p && typeof p.play === 'function') { try { p.play(true); } catch(e) {} }
                    }
                  } catch(e) {}
                  try {
                    var domTracks = document.querySelectorAll('track[src]');
                    for (var d = 0; d < domTracks.length; d++) {
                      addTrack(domTracks[d].getAttribute('src'), domTracks[d].getAttribute('label') || domTracks[d].getAttribute('srclang'), domTracks[d].getAttribute('kind'));
                    }
                  } catch(e) {}
                  try {
                    var v = document.querySelector('video');
                    if (v && !result.stream) {
                      if (v.currentSrc && v.currentSrc.indexOf('blob:') !== 0) result.stream = v.currentSrc;
                      else if (v.src && v.src.indexOf('blob:') !== 0) result.stream = v.src;
                      else {
                        var s = v.querySelector('source[src]');
                        if (s && s.src && s.src.indexOf('blob:') !== 0) result.stream = s.src;
                      }
                      if (!result.stream) { try { v.muted = true; v.play(); } catch(e) {} }
                    }
                  } catch(e) {}
                  if (!result.stream) {
                    try {
                      var lazyFrames = document.querySelectorAll('iframe[data-src], iframe[data-litespeed-src]');
                      for (var lf = 0; lf < lazyFrames.length; lf++) {
                        var f = lazyFrames[lf];
                        var dsrc = f.getAttribute('data-src') || f.getAttribute('data-litespeed-src');
                        if (dsrc && (!f.getAttribute('src') || f.getAttribute('src') === 'about:blank')) {
                          f.setAttribute('src', dsrc);
                        }
                      }
                      var btn = document.querySelector('.jw-icon-display, .jw-display-icon-container, .vjs-big-play-button, .play-button, .after-player .play');
                      if (btn) btn.click();
                    } catch(e) {}
                  }
                  return JSON.stringify(result);
                })()
            """.trimIndent()

            fun parseJsTracks(tracksArr: JSONArray?): List<SubtitleTrack> {
                if (tracksArr == null) return emptyList()
                val basePageUrl = activePageUrlRef.get()
                val out = mutableListOf<SubtitleTrack>()
                for (i in 0 until tracksArr.length()) {
                    val obj = tracksArr.optJSONObject(i) ?: continue
                    val rawFile = obj.optString("file").trim()
                    if (rawFile.isBlank()) continue
                    val abs = resolveAbsoluteUrl(basePageUrl, rawFile) ?: continue
                    val rawLabel = obj.optString("label").trim()
                    if (isThumbnailVtt(abs, rawLabel)) continue
                    val (label, lang) = normalizeSubtitleLabelAndLang(rawLabel, abs)
                    out.add(SubtitleTrack(url = abs, label = label, language = lang))
                }
                return out
            }

            fun resolveStreamWithSubtitles(
                foundUrl: String,
                reqReferer: String?,
                reqOrigin: String?,
                cookieHeader: String?
            ) {
                if (isResumed.get() || !isCapturingSubtitles.compareAndSet(false, true)) return
                mainHandler.post {
                    val view = webView
                    if (isResumed.get() || view == null) {
                        finishWithStream(foundUrl, reqReferer, reqOrigin, cookieHeader)
                        return@post
                    }
                    val fallbackTimer = Runnable {
                        finishWithStream(foundUrl, reqReferer, reqOrigin, cookieHeader)
                    }
                    mainHandler.postDelayed(fallbackTimer, 150L)
                    view.evaluateJavascript(jsProbeScript) { value ->
                        mainHandler.removeCallbacks(fallbackTimer)
                        val extraSubs = try {
                            val jsonStr = JSONTokener(value ?: "null").nextValue() as? String
                            val obj = jsonStr?.let { JSONObject(it) }
                            parseJsTracks(obj?.optJSONArray("tracks"))
                        } catch (_: Exception) {
                            emptyList()
                        }
                        finishWithStream(foundUrl, reqReferer, reqOrigin, cookieHeader, extraSubs)
                    }
                }
            }

            jsProbeRunnable = Runnable {
                val view = webView
                if (isResumed.get() || isCapturingSubtitles.get() || view == null) return@Runnable
                val cookieManager = CookieManager.getInstance()
                view.evaluateJavascript(jsProbeScript) { value ->
                    if (isResumed.get() || isCapturingSubtitles.get()) return@evaluateJavascript
                    try {
                        val jsonStr = JSONTokener(value ?: "null").nextValue() as? String
                        if (!jsonStr.isNullOrBlank()) {
                            val obj = JSONObject(jsonStr)
                            val jsSubs = parseJsTracks(obj.optJSONArray("tracks"))
                            if (jsSubs.isNotEmpty()) {
                                synchronized(collectedSubtitles) {
                                    jsSubs.forEach { s ->
                                        if (collectedSubtitles.none { it.url == s.url }) {
                                            collectedSubtitles.add(s)
                                        }
                                    }
                                }
                            }
                            val rawUrl = obj.optString("stream").trim()
                            if (rawUrl.isNotBlank()) {
                                val currentActivePage = activePageUrlRef.get()
                                val absUrl = resolveAbsoluteUrl(currentActivePage, rawUrl)
                                if (absUrl != null && isVideoStreamUrl(absUrl)) {
                                    val cookieHeader = cookieManager.getCookie(absUrl)
                                        ?: cookieManager.getCookie(currentActivePage)
                                        ?: cookieManager.getCookie(pageUrl)
                                    finishWithStream(
                                        foundUrl = absUrl,
                                        reqReferer = currentActivePage,
                                        reqOrigin = extractOrigin(currentActivePage),
                                        cookieHeader = cookieHeader,
                                        extraSubtitles = jsSubs
                                    )
                                    return@evaluateJavascript
                                }
                            }
                        }
                    } catch (_: Exception) {
                    }
                    if (!isResumed.get() && !isCapturingSubtitles.get()) {
                        mainHandler.postDelayed(jsProbeRunnable, 200L)
                    }
                }
            }

            mainHandler.postDelayed(timeoutRunnable, timeoutMs)

            try {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)

                webView = WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Preserve native WebView User-Agent so Client Hints & cookies stay consistent
                        effectiveUaRef.set(userAgentString)
                    }

                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            if (!url.isNullOrBlank()) activePageUrlRef.set(url)
                            super.onPageStarted(view, url, favicon)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) activePageUrlRef.set(url)
                            super.onPageFinished(view, url)
                            if (!isResumed.get() && !isCapturingSubtitles.get()) {
                                mainHandler.removeCallbacks(jsProbeRunnable)
                                mainHandler.postDelayed(jsProbeRunnable, 120L)
                            }
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)

                            if (isSubtitleUrl(url)) {
                                val (label, lang) = normalizeSubtitleLabelAndLang("", url)
                                synchronized(collectedSubtitles) {
                                    if (collectedSubtitles.none { it.url == url }) {
                                        collectedSubtitles.add(SubtitleTrack(url = url, label = label, language = lang))
                                    }
                                }
                            } else if (isVideoStreamUrl(url)) {
                                val currentActivePage = activePageUrlRef.get()
                                val reqReferer = request.requestHeaders?.get("Referer")
                                    ?: request.requestHeaders?.get("referer")
                                    ?: currentActivePage
                                val reqOrigin = request.requestHeaders?.get("Origin")
                                    ?: request.requestHeaders?.get("origin")
                                    ?: extractOrigin(reqReferer)
                                val cookieHeader = cookieManager.getCookie(url)
                                    ?: cookieManager.getCookie(currentActivePage)
                                    ?: cookieManager.getCookie(pageUrl)
                                if (isLikelyChildHlsPlaylist(url)) {
                                    // Hold child variant playlists briefly so master.m3u8 / master.txt (with all audio tracks) wins
                                    if (!isResumed.get() && !isCapturingSubtitles.get()) {
                                        val fallbackTask = Runnable {
                                            resolveStreamWithSubtitles(
                                                foundUrl = url,
                                                reqReferer = reqReferer,
                                                reqOrigin = reqOrigin,
                                                cookieHeader = cookieHeader
                                            )
                                        }
                                        if (pendingChildFallbackRef.compareAndSet(null, fallbackTask)) {
                                            mainHandler.postDelayed(fallbackTask, 650L)
                                        }
                                    }
                                } else {
                                    resolveStreamWithSubtitles(
                                        foundUrl = url,
                                        reqReferer = reqReferer,
                                        reqOrigin = reqOrigin,
                                        cookieHeader = cookieHeader
                                    )
                                    // Stop the hidden WebView from downloading playlist/segments once ExoPlayer has the URL
                                    return emptyBlockedResponse()
                                }
                            } else if (shouldBlockNonEssentialResource(url, blockStylesheets = false)) {
                                return emptyBlockedResponse()
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    if (!referer.isNullOrBlank()) {
                        loadUrl(pageUrl, mapOf("Referer" to referer))
                    } else {
                        loadUrl(pageUrl)
                    }
                    mainHandler.postDelayed(jsProbeRunnable, 400L)
                }
            } catch (e: Exception) {
                if (isResumed.compareAndSet(false, true)) {
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(e))
                    }
                }
            }

            continuation.invokeOnCancellation {
                isResumed.set(true)
                cleanup()
            }
        }
    }

    private fun resolveAbsoluteUrl(baseUrl: String, rawUrl: String): String? {
        return try {
            when {
                rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
                rawUrl.startsWith("//") -> "https:$rawUrl"
                else -> URI(baseUrl).resolve(rawUrl).toString()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractOrigin(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            val uri = URI(url)
            val host = uri.host ?: return null
            val port = if (uri.port > 0 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
            "${uri.scheme ?: "https"}://$host$port"
        } catch (_: Exception) {
            null
        }
    }

    internal fun isVideoStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        val path = lower.substringBefore('?').substringBefore('#')
        if (path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
            path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".vtt") ||
            path.endsWith(".srt") || path.endsWith(".js") || path.endsWith(".css") ||
            path.endsWith(".ico") || path.endsWith(".woff") || path.endsWith(".woff2") ||
            path.endsWith(".ts") || path.endsWith(".m4s") || path.endsWith(".aac") ||
            path.endsWith(".mp3") || path.endsWith(".m4a") || path.endsWith(".key") ||
            lower.contains("filmakinesimp4") || lower.contains("playmix")
        ) {
            return false
        }
        // Reject audio-only HLS child playlists (e.g. audio_tr.m3u8, index-a1.m3u8, /audio/index.m3u8)
        if (AUDIO_ONLY_PLAYLIST_REGEX.containsMatchIn(path)) {
            return false
        }
        return path.endsWith(".m3u8") ||
                path.endsWith("master.txt") ||
                path.endsWith("junior.txt") ||
                lower.contains(".m3u8") ||
                lower.contains("master.txt") ||
                lower.contains("junior.txt") ||
                lower.contains("/embed/sheila/") ||
                lower.contains("/m8/") ||
                ((lower.contains("/hls/") || lower.contains("/hls2/")) && (path.endsWith(".txt") || path.endsWith(".m3u8"))) ||
                (path.endsWith(".mp4") && !lower.contains("favicon")) ||
                lower.contains("video.sibnet.ru/v/") ||
                (lower.contains("vidmoly") && lower.contains(".m3u8")) ||
                (lower.contains("ok.ru") && (lower.contains("video") || lower.contains("m3u8")))
    }

    private fun isSubtitleUrl(url: String): Boolean {
        val path = url.lowercase().substringBefore('?').substringBefore('#')
        if (!path.endsWith(".vtt") && !path.endsWith(".srt")) return false
        return !isThumbnailVtt(url, "")
    }

    private fun isThumbnailVtt(url: String, label: String): Boolean {
        val combined = "${url.lowercase()} ${label.lowercase()}"
        return combined.contains("thumb") ||
            combined.contains("sprite") ||
            combined.contains("storyboard") ||
            combined.contains("preview")
    }

    private fun normalizeSubtitleLabelAndLang(rawLabel: String, url: String): Pair<String, String> {
        val sample = "${rawLabel.lowercase()} ${url.lowercase()}"
        return when {
            sample.contains("türkçe") || sample.contains("turkce") || sample.contains("turkish") ||
                Regex("""[/_.-](?:tr|tur)(?:[/_.-]|$)""").containsMatchIn(sample) ->
                (rawLabel.ifBlank { "Türkçe" }) to "tr"
            sample.contains("ingilizce") || sample.contains("english") ||
                Regex("""[/_.-](?:en|eng)(?:[/_.-]|$)""").containsMatchIn(sample) ->
                (rawLabel.ifBlank { "İngilizce" }) to "en"
            sample.contains("almanca") || sample.contains("german") ||
                Regex("""[/_.-](?:de|ger)(?:[/_.-]|$)""").containsMatchIn(sample) ->
                (rawLabel.ifBlank { "Almanca" }) to "de"
            sample.contains("fransızca") || sample.contains("french") ||
                Regex("""[/_.-](?:fr|fre)(?:[/_.-]|$)""").containsMatchIn(sample) ->
                (rawLabel.ifBlank { "Fransızca" }) to "fr"
            sample.contains("ispanyolca") || sample.contains("spanish") ||
                Regex("""[/_.-](?:es|spa)(?:[/_.-]|$)""").containsMatchIn(sample) ->
                (rawLabel.ifBlank { "İspanyolca" }) to "es"
            else ->
                (rawLabel.ifBlank { "Altyazı" }) to "und"
        }
    }

    private fun emptyBlockedResponse(): WebResourceResponse =
        WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

    internal companion object {
        val AUDIO_ONLY_PLAYLIST_REGEX = Regex(
            """(?i)(?:/audio[_/-]|/aud[_/-]|[/_-]audio(?:[._/-]|$)|[/_-]a\d+\.(?:m3u8|txt)$|index-a\d+|audio\.(?:m3u8|txt)$)"""
        )
        val CHILD_HLS_PLAYLIST_REGEX = Regex(
            """(?i)(?:index-v\d|chunklist|seglist|prog_index|media_\d+|level_\d+|/\d{3,4}p[/.]|video\d*\.(?:m3u8|txt)$|[/_-]v\d+(?:-a\d+)?\.(?:m3u8|txt)$)"""
        )

        private val BLOCKED_AD_TRACKER_HOSTS = listOf(
            "doubleclick.net",
            "googlesyndication.com",
            "googletagmanager.com",
            "google-analytics.com",
            "pagead2.googlesyndication",
            "yandex.ru",
            "mc.yandex",
            "connect.facebook.net",
            "facebook.com/tr",
            "popads.net",
            "popcash.net",
            "exoclick.com",
            "adsterra.com",
            "propellerads.com",
            "histats.com",
            "statcounter.com",
            "hotjar.com",
            "clarity.ms",
            "jwpltx.com",
            "ping.jwplatform.com",
            "adskeeper.com",
            "mgid.com",
            "taboola.com",
            "outbrain.com",
            "disqus.com",
            "onesignal.com",
            "pushwoosh.com",
            "acscdn.com",
            "profitablegatecpm.com",
            "highperformanceformat.com"
        )

        private val BLOCKED_STATIC_EXTENSIONS = listOf(
            ".jpg", ".jpeg", ".png", ".gif", ".webp", ".svg", ".ico", ".bmp", ".avif",
            ".woff", ".woff2", ".ttf", ".otf", ".eot"
        )

        fun shouldBlockNonEssentialResource(url: String, blockStylesheets: Boolean): Boolean {
            val lower = url.lowercase()
            // Never interfere with Cloudflare challenge scripts or endpoints
            if (lower.contains("/cdn-cgi/") ||
                lower.contains("challenges.cloudflare.com") ||
                lower.contains("turnstile")
            ) {
                return false
            }
            val path = lower.substringBefore('?').substringBefore('#')
            // Never block media playlists, segments, subtitles, or encryption keys
            if (path.endsWith(".m3u8") || path.endsWith(".txt") || path.endsWith(".mp4") ||
                path.endsWith(".vtt") || path.endsWith(".srt") || path.endsWith(".ts") ||
                path.endsWith(".m4s") || path.endsWith(".key")
            ) {
                return false
            }
            if (BLOCKED_AD_TRACKER_HOSTS.any { lower.contains(it) }) {
                return true
            }
            if (BLOCKED_STATIC_EXTENSIONS.any { path.endsWith(it) }) {
                return true
            }
            if (blockStylesheets && path.endsWith(".css")) {
                return true
            }
            return false
        }

        fun isLikelyChildHlsPlaylist(url: String): Boolean {
            val path = url.lowercase().substringBefore('?').substringBefore('#')
            if (path.contains("master.m3u8") || path.contains("master.txt") ||
                path.contains("junior.txt") || path.contains("playlist.m3u8") ||
                path.contains("manifest.m3u8") || path.contains("/master/")
            ) {
                return false
            }
            return CHILD_HLS_PLAYLIST_REGEX.containsMatchIn(path)
        }
    }
}
