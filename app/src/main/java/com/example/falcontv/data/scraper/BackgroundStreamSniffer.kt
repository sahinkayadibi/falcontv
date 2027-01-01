package com.example.falcontv.data.scraper

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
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
import java.util.concurrent.TimeoutException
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
class BackgroundStreamSniffer(context: Context) {

    private val appContext: Context = context.applicationContext
    private val mainHandler by lazy(LazyThreadSafetyMode.NONE) { Handler(Looper.getMainLooper()) }

    private fun destroyWebViewSafely(target: WebView?) {
        if (target == null) return
        val destroyBlock = {
            try {
                target.onPause()
                target.stopLoading()
                target.webViewClient = WebViewClient()
                target.webChromeClient = null
                target.loadUrl("about:blank")
                (target.parent as? ViewGroup)?.removeView(target)
                target.removeAllViews()
                target.destroy()
            } catch (_: Throwable) {
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            destroyBlock()
        } else {
            mainHandler.post(destroyBlock)
        }
    }

    /**
     * Loads [pageUrl] inside an invisible off-screen WebView using the device's native WebView User-Agent
     * so Cloudflare's managed JS challenge auto-passes silently without opening a browser UI.
     */
    suspend fun fetchPageSilently(
        pageUrl: String,
        timeoutMs: Long = 8_000L,
        allowWebViewSniffing: Boolean = true
    ): Result<SilentPageResult> {
        if (!allowWebViewSniffing) {
            return Result.failure(IllegalStateException("WebView sniffing is disabled during pre-scan."))
        }
        return withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val isResumed = AtomicBoolean(false)
            val webViewRef = AtomicReference<WebView?>(null)
            val activeUrlRef = AtomicReference(pageUrl)

            var pollRunnable: Runnable? = null
            var timeoutRunnable: Runnable? = null

            val cleanup = {
                timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                pollRunnable?.let { mainHandler.removeCallbacks(it) }
                timeoutRunnable = null
                pollRunnable = null
                destroyWebViewSafely(webViewRef.getAndSet(null))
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
                val view = webViewRef.get()
                if (isResumed.get() || view == null) return@Runnable
                val nativeUa = view.settings.userAgentString
                val cookieManager = CookieManager.getInstance()

                view.evaluateJavascript(
                    "(function(){return JSON.stringify({title:document.title||'',text:document.body?document.body.innerText:'',html:document.documentElement?document.documentElement.outerHTML:''});})()"
                ) { value ->
                    if (isResumed.get() || value == null || value == "null") {
                        if (!isResumed.get()) pollRunnable?.let { mainHandler.postDelayed(it, 160L) }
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
                        pollRunnable?.let { mainHandler.postDelayed(it, 160L) }
                    }
                }
            }

            timeoutRunnable?.let { mainHandler.postDelayed(it, timeoutMs) }

            try {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)

                val createdWebView = WebView(appContext).apply {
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
                                pollRunnable?.let {
                                    mainHandler.removeCallbacks(it)
                                    mainHandler.postDelayed(it, 80L)
                                }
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
                    pollRunnable?.let { mainHandler.postDelayed(it, 350L) }
                }
                webViewRef.set(createdWebView)
            } catch (e: Exception) {
                fail(e.localizedMessage ?: "Sessiz WebView başlatılamadı.")
            }

            continuation.invokeOnCancellation {
                isResumed.set(true)
                cleanup()
            }
        }
        }
    }

    suspend fun sniffStreamUrl(
        pageUrl: String,
        timeoutMs: Long = 15_000L,
        referer: String? = null,
        allowWebViewSniffing: Boolean = true
    ): Result<StreamResult> {
        if (!allowWebViewSniffing) {
            return Result.failure(IllegalStateException("WebView sniffing is disabled during pre-scan."))
        }
        return withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val isResumed = AtomicBoolean(false)
            val isCapturingSubtitles = AtomicBoolean(false)
            val webViewRef = AtomicReference<WebView?>(null)
            val activePageUrlRef = AtomicReference(pageUrl)
            val effectiveUaRef = AtomicReference("")
            val collectedSubtitles = Collections.synchronizedList(mutableListOf<SubtitleTrack>())

            var timeoutRunnable: Runnable? = null
            var jsProbeRunnable: Runnable? = null
            var uaFallbackRunnable: Runnable? = null
            val pendingChildFallbackRef = AtomicReference<Runnable?>(null)
            data class DeferredCandidate(
                val url: String,
                val score: Int,
                val referer: String?,
                val origin: String?,
                val cookie: String?,
                val userAgent: String? = null,
                val extraSubtitles: List<SubtitleTrack> = emptyList()
            )
            val bestDeferredCandidateRef = AtomicReference<DeferredCandidate?>(null)

            fun collectCookieHeader(
                cm: CookieManager,
                streamUrl: String,
                currentActivePage: String,
                requestCookie: String? = null
            ): String? {
                runCatching { cm.flush() }
                var merged = StreamPlaybackUtils.mergeCookieHeaders(requestCookie, cm.getCookie(streamUrl))
                merged = StreamPlaybackUtils.mergeCookieHeaders(merged, cm.getCookie(currentActivePage))
                merged = StreamPlaybackUtils.mergeCookieHeaders(merged, cm.getCookie(pageUrl))
                return merged
            }

            val cleanup = {
                timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                jsProbeRunnable?.let { mainHandler.removeCallbacks(it) }
                uaFallbackRunnable?.let { mainHandler.removeCallbacks(it) }
                timeoutRunnable = null
                jsProbeRunnable = null
                uaFallbackRunnable = null
                pendingChildFallbackRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                destroyWebViewSafely(webViewRef.getAndSet(null))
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
                reqUserAgent: String? = null,
                extraSubtitles: List<SubtitleTrack> = emptyList()
            ) {
                if (!isResumed.compareAndSet(false, true)) return
                val finalSubs = mergeSubtitles(extraSubtitles)
                val currentActivePage = activePageUrlRef.get()
                val currentUa = reqUserAgent?.takeIf { it.isNotBlank() } ?: effectiveUaRef.get()
                val effectiveRef = reqReferer?.takeIf { it.isNotBlank() } ?: currentActivePage
                val effectiveOrig = reqOrigin?.takeIf { it.isNotBlank() } ?: extractOrigin(effectiveRef)
                cleanup()
                if (continuation.isActive) {
                    continuation.resume(
                        Result.success(
                            StreamResult(
                                url = foundUrl,
                                cookie = cookieHeader?.takeIf { it.isNotBlank() },
                                referer = effectiveRef,
                                origin = effectiveOrig,
                                userAgent = currentUa.ifBlank { null },
                                subtitles = finalSubs
                            )
                        )
                    )
                }
            }

            timeoutRunnable = Runnable {
                val deferred = bestDeferredCandidateRef.get()
                if (deferred != null) {
                    android.util.Log.w("FalconSniffer", "15sn zaman aşımına yaklaşıldı, ancak elimizde alternatif bir aday var. Aday döndürülüyor: ${deferred.url} (UA: ${deferred.userAgent})")
                    finishWithStream(
                        foundUrl = deferred.url,
                        reqReferer = deferred.referer,
                        reqOrigin = deferred.origin,
                        cookieHeader = deferred.cookie,
                        reqUserAgent = deferred.userAgent,
                        extraSubtitles = deferred.extraSubtitles
                    )
                    return@Runnable
                }
                if (isResumed.compareAndSet(false, true)) {
                    val currentActivePage = activePageUrlRef.get()
                    val timeoutEx = TimeoutException("Video akış adresi zaman aşımına uğradı (${timeoutMs / 1_000} sn).")
                    android.util.Log.w("FalconSniffer", "Zaman Aşımı ($timeoutMs ms) - Provider: $referer, Embed: $currentActivePage, UA: ${effectiveUaRef.get()}")
                    StreamPlaybackUtils.logSourceFailure(
                        stage = "EmbedSniffer",
                        sourceLabel = "BackgroundStreamSniffer",
                        targetUrl = currentActivePage,
                        referer = referer ?: currentActivePage,
                        error = timeoutEx
                    )
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(timeoutEx))
                    }
                }
            }

            val jsProbeScript = """
                (function() {
                  var result = { stream: '', candidates: [], tracks: [] };
                  var seenUrls = {};
                  function addCandidate(file, label) {
                    if (!file) return;
                    var u = String(file).trim();
                    if (!u || u.indexOf('blob:') === 0 || u.indexOf('data:') === 0) return;
                    var lbl = String(label || '').trim();
                    if (!seenUrls[u]) {
                      seenUrls[u] = true;
                      result.candidates.push({ file: u, label: lbl });
                    }
                  }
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
                          if (pl[0].file) addCandidate(pl[0].file, pl[0].label || '');
                          if (pl[0].sources && pl[0].sources.length > 0) {
                            for (var i = 0; i < pl[0].sources.length; i++) {
                              var srcObj = pl[0].sources[i];
                              if (srcObj && (srcObj.file || srcObj.src)) {
                                addCandidate(srcObj.file || srcObj.src, srcObj.label || srcObj.res || srcObj.size || '');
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
                      if (p && typeof p.getPlaylistItem === 'function') {
                        var item = p.getPlaylistItem();
                        if (item && item.file) addCandidate(item.file, item.label || '');
                        if (item && item.sources && item.sources.length > 0) {
                          for (var j = 0; j < item.sources.length; j++) {
                            var itemSrc = item.sources[j];
                            if (itemSrc && (itemSrc.file || itemSrc.src)) {
                              addCandidate(itemSrc.file || itemSrc.src, itemSrc.label || itemSrc.res || itemSrc.size || '');
                            }
                          }
                        }
                        if (item && item.tracks && item.tracks.length > 0) {
                          for (var t2 = 0; t2 < item.tracks.length; t2++) {
                            var tr2 = item.tracks[t2];
                            if (tr2) addTrack(tr2.file || tr2.src, tr2.label || tr2.name, tr2.kind);
                          }
                        }
                      }
                      if (result.candidates.length === 0 && p && typeof p.play === 'function') { try { p.play(true); } catch(e) {} }
                    }
                  } catch(e) {}
                  try {
                    if (typeof videojs === 'function' && typeof videojs.getAllPlayers === 'function') {
                      var vjsPlayers = videojs.getAllPlayers();
                      for (var vp = 0; vp < vjsPlayers.length; vp++) {
                        var vpl = vjsPlayers[vp];
                        if (!vpl) continue;
                        if (typeof vpl.currentSources === 'function') {
                          var vs = vpl.currentSources();
                          if (vs && vs.length) {
                            for (var vi = 0; vi < vs.length; vi++) {
                              if (vs[vi] && vs[vi].src) addCandidate(vs[vi].src, vs[vi].label || vs[vi].res || vs[vi].size || '');
                            }
                          }
                        }
                        if (typeof vpl.currentSrc === 'function') {
                          addCandidate(vpl.currentSrc(), '');
                        }
                      }
                    }
                  } catch(e) {}
                  try {
                    if (window.hls && window.hls.url) {
                      addCandidate(window.hls.url, 'master');
                    }
                  } catch(e) {}
                  try {
                    if (window.__PLAYER__ && window.__PLAYER__.stream) {
                      addCandidate(window.__PLAYER__.stream, 'master');
                    }
                  } catch(e) {}
                  try {
                    var domTracks = document.querySelectorAll('track[src]');
                    for (var d = 0; d < domTracks.length; d++) {
                      addTrack(domTracks[d].getAttribute('src'), domTracks[d].getAttribute('label') || domTracks[d].getAttribute('srclang'), domTracks[d].getAttribute('kind'));
                    }
                  } catch(e) {}
                  try {
                    var sourceNodes = document.querySelectorAll('video source[src], video source[data-src]');
                    for (var sn = 0; sn < sourceNodes.length; sn++) {
                      var node = sourceNodes[sn];
                      var sUrl = node.getAttribute('src') || node.getAttribute('data-src') || node.src;
                      var sLbl = node.getAttribute('label') || node.getAttribute('size') || node.getAttribute('res') || node.getAttribute('data-res') || node.getAttribute('title') || '';
                      addCandidate(sUrl, sLbl);
                    }
                    var videos = document.querySelectorAll('video');
                    for (var vn = 0; vn < videos.length; vn++) {
                      var v = videos[vn];
                      if (v.currentSrc) addCandidate(v.currentSrc, '');
                      if (v.src) addCandidate(v.src, '');
                    }
                    if (result.candidates.length === 0 && videos.length > 0) {
                      try { videos[0].muted = true; videos[0].play(); } catch(e) {}
                    }
                  } catch(e) {}
                  if (result.candidates.length > 0) {
                    result.stream = result.candidates[0].file;
                  } else {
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
                cookieHeader: String?,
                reqUserAgent: String? = null,
                extraSubtitles: List<SubtitleTrack> = emptyList()
            ) {
                if (isResumed.get() || !isCapturingSubtitles.compareAndSet(false, true)) return
                pendingChildFallbackRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                mainHandler.post {
                    val view = webViewRef.get()
                    if (isResumed.get() || view == null) {
                        finishWithStream(foundUrl, reqReferer, reqOrigin, cookieHeader, reqUserAgent, extraSubtitles)
                        return@post
                    }
                    val fallbackTimer = Runnable {
                        finishWithStream(foundUrl, reqReferer, reqOrigin, cookieHeader, reqUserAgent, extraSubtitles)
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
                        finishWithStream(
                            foundUrl = foundUrl,
                            reqReferer = reqReferer,
                            reqOrigin = reqOrigin,
                            cookieHeader = cookieHeader,
                            reqUserAgent = reqUserAgent,
                            extraSubtitles = extraSubtitles + extraSubs
                        )
                    }
                }
            }

            fun queueDeferredCandidate(candidate: DeferredCandidate, holdMs: Long = 1_300L) {
                if (isResumed.get() || isCapturingSubtitles.get()) return
                while (true) {
                    val existing = bestDeferredCandidateRef.get()
                    if (existing != null && existing.score >= candidate.score) break
                    if (bestDeferredCandidateRef.compareAndSet(existing, candidate)) break
                }
                val fallbackTask = Runnable {
                    val best = bestDeferredCandidateRef.get() ?: return@Runnable
                    resolveStreamWithSubtitles(
                        foundUrl = best.url,
                        reqReferer = best.referer,
                        reqOrigin = best.origin,
                        cookieHeader = best.cookie,
                        reqUserAgent = best.userAgent,
                        extraSubtitles = best.extraSubtitles
                    )
                }
                if (pendingChildFallbackRef.compareAndSet(null, fallbackTask)) {
                    mainHandler.postDelayed(fallbackTask, holdMs.coerceIn(800L, 1_500L))
                }
            }

            jsProbeRunnable = Runnable {
                val view = webViewRef.get()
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
                            val currentActivePage = activePageUrlRef.get()
                            val parsedCandidates = mutableListOf<Pair<String, String>>()
                            val candArr = obj.optJSONArray("candidates")
                            if (candArr != null) {
                                for (i in 0 until candArr.length()) {
                                    val cObj = candArr.optJSONObject(i) ?: continue
                                    val rawFile = cObj.optString("file").trim()
                                    if (rawFile.isBlank()) continue
                                    val abs = resolveAbsoluteUrl(currentActivePage, rawFile) ?: continue
                                    if (isVideoStreamUrl(abs)) {
                                        parsedCandidates.add(abs to cObj.optString("label").trim())
                                    }
                                }
                            }
                            if (parsedCandidates.isEmpty()) {
                                val rawUrl = obj.optString("stream").trim()
                                if (rawUrl.isNotBlank()) {
                                    val absUrl = resolveAbsoluteUrl(currentActivePage, rawUrl)
                                    if (absUrl != null && isVideoStreamUrl(absUrl)) {
                                        parsedCandidates.add(absUrl to "")
                                    }
                                }
                            }
                            val bestMatch = parsedCandidates.maxByOrNull { (u, lbl) ->
                                scoreStreamCandidateUrl(u, lbl)
                            }
                            if (bestMatch != null) {
                                val (bestUrl, bestLabel) = bestMatch
                                val cookieHeader = collectCookieHeader(cookieManager, bestUrl, currentActivePage)
                                if (isLikelyLowOrChildStream(bestUrl, bestLabel)) {
                                    queueDeferredCandidate(
                                        DeferredCandidate(
                                            url = bestUrl,
                                            score = scoreStreamCandidateUrl(bestUrl, bestLabel),
                                            referer = currentActivePage,
                                            origin = extractOrigin(currentActivePage),
                                            cookie = cookieHeader,
                                            userAgent = effectiveUaRef.get().ifBlank { null },
                                            extraSubtitles = jsSubs
                                        )
                                    )
                                } else {
                                    finishWithStream(
                                        foundUrl = bestUrl,
                                        reqReferer = currentActivePage,
                                        reqOrigin = extractOrigin(currentActivePage),
                                        cookieHeader = cookieHeader,
                                        reqUserAgent = effectiveUaRef.get().ifBlank { null },
                                        extraSubtitles = jsSubs
                                    )
                                    return@evaluateJavascript
                                }
                            }
                        }
                    } catch (_: Exception) {
                    }
                    if (!isResumed.get() && !isCapturingSubtitles.get()) {
                        jsProbeRunnable?.let { mainHandler.postDelayed(it, 200L) }
                    }
                }
            }

            timeoutRunnable?.let { mainHandler.postDelayed(it, timeoutMs) }

            try {
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)

                val createdWebView = WebView(appContext).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        val nativeUa = userAgentString
                        // Use desktop Chrome User-Agent for embed sniffing so servers don't cap at mobile 720p,
                        // unless this exact embed host already holds a WebView-bound cf_clearance cookie.
                        val pageCookie = runCatching { cookieManager.getCookie(pageUrl) }.getOrNull().orEmpty()
                        if (!pageCookie.contains("cf_clearance=", ignoreCase = true)) {
                            userAgentString = StreamPlaybackUtils.DEFAULT_USER_AGENT
                        }
                        effectiveUaRef.set(userAgentString)
                        
                        if (timeoutMs >= 15_000L) {
                            uaFallbackRunnable = Runnable {
                                if (!isResumed.get()) {
                                    android.util.Log.w("FalconSniffer", "6.5sn içerisinde video akışı yakalanamadı. Native Mobil UA'ya dönüp sayfa yenileniyor: $pageUrl")
                                    userAgentString = nativeUa
                                    effectiveUaRef.set(nativeUa)
                                    webViewRef.get()?.reload()
                                }
                            }
                            mainHandler.postDelayed(uaFallbackRunnable!!, 6500L)
                        }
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
                                jsProbeRunnable?.let { mainHandler.removeCallbacks(it) }
                                jsProbeRunnable?.let { mainHandler.postDelayed(it, 120L) }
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
                                val reqHeadersMap = request.requestHeaders.orEmpty()
                                fun headerCI(name: String): String? =
                                    reqHeadersMap.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }
                                        ?.value?.trim()?.takeIf { it.isNotBlank() }

                                val reqReferer = headerCI("Referer") ?: currentActivePage
                                val reqOrigin = headerCI("Origin") ?: extractOrigin(reqReferer)
                                val reqUa = headerCI("User-Agent") ?: effectiveUaRef.get().ifBlank { null }
                                val cookieHeader = collectCookieHeader(
                                    cm = cookieManager,
                                    streamUrl = url,
                                    currentActivePage = currentActivePage,
                                    requestCookie = headerCI("Cookie")
                                )
                                if (isLikelyLowOrChildStream(url)) {
                                    // Hold child / low-res variants briefly so master.m3u8 / 1080p (with all audio tracks & resolutions) wins
                                    queueDeferredCandidate(
                                        DeferredCandidate(
                                            url = url,
                                            score = scoreStreamCandidateUrl(url),
                                            referer = reqReferer,
                                            origin = reqOrigin,
                                            cookie = cookieHeader,
                                            userAgent = reqUa
                                        )
                                    )
                                } else {
                                    resolveStreamWithSubtitles(
                                        foundUrl = url,
                                        reqReferer = reqReferer,
                                        reqOrigin = reqOrigin,
                                        cookieHeader = cookieHeader,
                                        reqUserAgent = reqUa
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
                    jsProbeRunnable?.let { mainHandler.postDelayed(it, 400L) }
                }
                webViewRef.set(createdWebView)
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
        val query = lower.substringAfter('?', "").substringBefore('#')
        val decodedLower = lower.replace("%2f", "/").replace("%5c", "/")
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
        // Reject audio-only HLS child playlists (both in path and query params like p=stream_a0%2Findex.m3u8)
        if (AUDIO_ONLY_PLAYLIST_REGEX.containsMatchIn(decodedLower)) {
            return false
        }
        // Recognize proxy HLS master endpoints like /api/stream.php?v=...&token=... (excluding raw segments/keys)
        if (path.endsWith("/api/stream.php") &&
            !decodedLower.contains(".ts") &&
            !decodedLower.contains(".m4s") &&
            !decodedLower.contains(".key") &&
            !query.contains(".txt")
        ) {
            return true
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
            """(?i)(?:/audio[_/-]|/aud[_/-]|[/_-]audio(?:[._/-]|$)|[/_-]a\d+\.(?:m3u8|txt)(?:[?&#]|$)|index-a\d+|audio\.(?:m3u8|txt)(?:[?&#]|$)|(?:^|[?&=/])stream_a\d+(?:[/_.-]|$))"""
        )
        val CHILD_HLS_PLAYLIST_REGEX = Regex(
            """(?i)(?:index-v\d|chunklist|seglist|prog_index|media_\d+|level_\d+|(?:^|[?&=/])stream_v\d+(?:[/_.-]|$)|/\d{3,4}p?[/.]|[/_-](?:144|240|360|480|720|1080|1440|2160)p(?:\.(?:m3u8|txt)|[/_-])|(?:^|[/_-])(?:sd|low|lq|mobile)\.(?:m3u8|txt)$|video\d*\.(?:m3u8|txt)$|[/_-]v\d+(?:-a\d+)?\.(?:m3u8|txt)$)"""
        )
        private val CHILD_HLS_QUERY_RES_REGEX = Regex(
            """(?i)(?:^|[?&])(?:q|quality|res|resolution|height|label)=(?:144|240|360|480|720|sd|low|lq)p?(?:&|$)"""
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
            val lower = url.lowercase()
            val path = lower.substringBefore('?').substringBefore('#')
            val query = lower.substringAfter('?', "").substringBefore('#')
            val decodedQuery = query.replace("%2f", "/").replace("%5c", "/")
            if (path.endsWith("/api/stream.php")) {
                // Master Pilavyer stream.php has no `p=` sub-playlist param; sub-playlists use `p=stream_v720/index.m3u8`
                return decodedQuery.contains("p=") &&
                    (CHILD_HLS_PLAYLIST_REGEX.containsMatchIn(decodedQuery) ||
                        AUDIO_ONLY_PLAYLIST_REGEX.containsMatchIn(decodedQuery) ||
                        decodedQuery.contains("index.m3u8"))
            }
            if (path.contains("master.m3u8") || path.contains("master.txt") ||
                path.contains("junior.txt") || path.contains("playlist.m3u8") ||
                path.contains("manifest.m3u8") || path.contains("/master/")
            ) {
                return false
            }
            if (decodedQuery.isNotEmpty() &&
                (CHILD_HLS_QUERY_RES_REGEX.containsMatchIn("?$decodedQuery") ||
                    CHILD_HLS_PLAYLIST_REGEX.containsMatchIn(decodedQuery))
            ) {
                return true
            }
            return CHILD_HLS_PLAYLIST_REGEX.containsMatchIn(path)
        }

        fun extractResolutionScoreHint(url: String, labelHint: String = ""): Int {
            // Strip scheme + host so domains like "hdfilmcehennemi" or "fullhdfilmizlesene" never skew resolution scoring
            val pathAndQuery = url.lowercase().replaceFirst(Regex("""^https?://[^/]+"""), "")
            val sample = "${labelHint.lowercase()} $pathAndQuery"
            return when {
                Regex("""(?<![a-z0-9])(2160p?|4k|uhd)(?![a-z0-9])""").containsMatchIn(sample) -> 4_000
                Regex("""(?<![a-z0-9])(1440p?|2k|qhd)(?![a-z0-9])""").containsMatchIn(sample) -> 3_000
                Regex("""(?<![a-z0-9])(1080p?|fhd|full\s*hd|full)(?![a-z0-9])""").containsMatchIn(sample) -> 2_200
                Regex("""(?<![a-z0-9])(720p?|hd)(?![a-z0-9])""").containsMatchIn(sample) -> 1_200
                Regex("""(?<![a-z0-9])(480p?|sd)(?![a-z0-9])""").containsMatchIn(sample) -> 500
                Regex("""(?<![a-z0-9])(360p?|low|lq)(?![a-z0-9])""").containsMatchIn(sample) -> 300
                Regex("""(?<![a-z0-9])(240p?|144p?|mobile)(?![a-z0-9])""").containsMatchIn(sample) -> 150
                else -> 0
            }
        }

        fun isLikelyLowOrChildStream(url: String, labelHint: String = ""): Boolean {
            val lower = url.lowercase()
            val path = lower.substringBefore('?').substringBefore('#')
            val query = lower.substringAfter('?', "").substringBefore('#')
            val isExplicitMaster = (path.endsWith("/api/stream.php") && !query.contains("p=")) ||
                path.contains("master.m3u8") || path.contains("master.txt") ||
                path.contains("junior.txt") || path.contains("playlist.m3u8") ||
                path.contains("manifest.m3u8") || path.contains("/master/")
            if (isExplicitMaster) return false
            if (isLikelyChildHlsPlaylist(url)) return true
            val resScore = extractResolutionScoreHint(url, labelHint)
            return resScore in 1..1_200
        }

        /**
         * Scores candidate stream URLs so adaptive HLS master playlists (which expose all resolutions &
         * audio tracks to ExoPlayer) win over single-resolution variants, and among single-resolution
         * sources higher resolutions (2160p > 1440p > 1080p > 720p > 480p > 360p) always win.
         */
        fun scoreStreamCandidateUrl(url: String, labelHint: String = ""): Int {
            val lower = url.lowercase()
            val path = lower.substringBefore('?').substringBefore('#')
            val query = lower.substringAfter('?', "").substringBefore('#')
            val isStreamPhpMaster = path.endsWith("/api/stream.php") && !query.contains("p=")
            val isExplicitMaster = isStreamPhpMaster ||
                path.contains("master.m3u8") || path.contains("master.txt") ||
                path.contains("junior.txt") || path.contains("playlist.m3u8") ||
                path.contains("manifest.m3u8") || path.contains("/master/") ||
                labelHint.equals("master", ignoreCase = true)
            val isHls = isStreamPhpMaster || path.endsWith(".m3u8") || lower.contains(".m3u8") ||
                path.endsWith("master.txt") || path.endsWith("junior.txt") ||
                lower.contains("/hls/") || lower.contains("/hls2/") || lower.contains("/m8/")
            val isChild = isLikelyChildHlsPlaylist(url)
            val resScore = extractResolutionScoreHint(url, labelHint)

            return when {
                isExplicitMaster -> 10_000 + resScore
                isHls && !isChild && resScore == 0 -> 6_500
                isHls && !isChild -> 5_000 + resScore
                isHls && isChild -> 1_000 + resScore
                else -> 1_000 + resScore
            }
        }
    }
}
