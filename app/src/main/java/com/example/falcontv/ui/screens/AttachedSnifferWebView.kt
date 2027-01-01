package com.example.falcontv.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.falcontv.data.scraper.BackgroundStreamSniffer
import com.example.falcontv.data.scraper.StreamPlaybackUtils
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Window-Attached Sniffer WebView.
 * Being attached to the active Compose View hierarchy prevents Android OS
 * from throttling JavaScript, DOM timers, and AJAX requests.
 * Focusability is disabled so the invisible 1x1 WebView never steals TV D-Pad focus.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AttachedSnifferWebView(
    pageUrl: String,
    onStreamDetected: (String, String?) -> Unit
) {
    val latestOnStreamDetected = rememberUpdatedState(onStreamDetected)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val detectedOnce = remember(pageUrl) { AtomicBoolean(false) }
    val bestLowResRef = remember(pageUrl) { AtomicReference<Triple<String, String?, Int>?>(null) }
    val lowResTimerRef = remember(pageUrl) { AtomicReference<Runnable?>(null) }
    val fallbackTimerRef = remember(pageUrl) { AtomicReference<Runnable?>(null) }

    DisposableEffect(pageUrl) {
        onDispose {
            lowResTimerRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
            fallbackTimerRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
        }
    }

    Box(
        modifier = Modifier
            .size(1.dp)
            .alpha(0.01f)
    ) {
        AndroidView(
            factory = { ctx ->
                try {
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(1, 1)
                        isFocusable = false
                        isFocusableInTouchMode = false
                        
                        val nativeUa = settings.userAgentString
                        
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                            userAgentString = StreamPlaybackUtils.DEFAULT_USER_AGENT
                        }
                        
                        val fallbackTimer = Runnable {
                            if (!detectedOnce.get()) {
                                android.util.Log.w("FalconSniffer", "AttachedSnifferWebView 6.5sn içinde yayın bulamadı, Mobil Native UA'ya dönülüyor: $pageUrl")
                                settings.userAgentString = nativeUa
                                reload()
                            }
                        }
                        fallbackTimerRef.set(fallbackTimer)
                        mainHandler.postDelayed(fallbackTimer, 6500L)

                        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()
                        cookieManager?.setAcceptCookie(true)
                        cookieManager?.setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)

                                val lower = url.lowercase()
                                if (isVideoStream(lower) && !BackgroundStreamSniffer.AUDIO_ONLY_PLAYLIST_REGEX.containsMatchIn(lower)) {
                                    val cookies = runCatching {
                                        cookieManager?.getCookie(url) ?: cookieManager?.getCookie(pageUrl)
                                    }.getOrNull()
                                    if (BackgroundStreamSniffer.isLikelyLowOrChildStream(url)) {
                                        val score = BackgroundStreamSniffer.scoreStreamCandidateUrl(url)
                                        val prev = bestLowResRef.get()
                                        if (prev == null || score > prev.third) {
                                            bestLowResRef.set(Triple(url, cookies, score))
                                        }
                                        val fallback = Runnable {
                                            val best = bestLowResRef.get() ?: return@Runnable
                                            if (detectedOnce.compareAndSet(false, true)) {
                                                latestOnStreamDetected.value(best.first, best.second)
                                            }
                                        }
                                        if (lowResTimerRef.compareAndSet(null, fallback)) {
                                            mainHandler.postDelayed(fallback, 1_200L)
                                        }
                                    } else if (detectedOnce.compareAndSet(false, true)) {
                                        lowResTimerRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                                        mainHandler.post {
                                            latestOnStreamDetected.value(url, cookies)
                                        }
                                    }
                                }
                                return super.shouldInterceptRequest(view, request)
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(
                                    "(function() { " +
                                    "var v = document.querySelector('video'); if (v) { v.play(); } " +
                                    "var btn = document.querySelector('.play-button, #play-button, .play-icon, .vjs-big-play-button, #player, iframe'); " +
                                    "if (btn) { btn.click(); } " +
                                    "})();", null
                                )
                            }
                        }

                        tag = pageUrl
                        loadUrl(pageUrl)
                    }
                } catch (_: Throwable) {
                    FrameLayout(ctx).apply {
                        isFocusable = false
                        isFocusableInTouchMode = false
                    }
                }
            },
            update = { view ->
                val webView = view as? WebView ?: return@AndroidView
                if (webView.tag != pageUrl) {
                    webView.tag = pageUrl
                    webView.loadUrl(pageUrl)
                }
            },
            onRelease = { view ->
                lowResTimerRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                fallbackTimerRef.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
                val webView = view as? WebView ?: return@AndroidView
                try {
                    webView.onPause()
                    webView.stopLoading()
                    webView.webViewClient = WebViewClient()
                    webView.loadUrl("about:blank")
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    webView.removeAllViews()
                    webView.destroy()
                } catch (_: Throwable) {
                }
            }
        )
    }
}

private fun isVideoStream(url: String): Boolean {
    if (url.endsWith(".jpg") || url.endsWith(".png") || url.endsWith(".gif") ||
        url.endsWith(".js") || url.endsWith(".css") || url.endsWith(".ico") || url.endsWith(".woff") || url.endsWith(".svg")) {
        return false
    }
    return url.contains(".m3u8") ||
            (url.contains(".mp4") && !url.contains("favicon") && !url.contains("logo")) ||
            url.contains("video.sibnet.ru/v/") ||
            url.contains("vidmoly") ||
            (url.contains("ok.ru") && (url.contains("video") || url.contains("m3u8"))) ||
            url.contains("googlevideo.com/videoplayback") ||
            url.contains("rapidrame.com")
}
