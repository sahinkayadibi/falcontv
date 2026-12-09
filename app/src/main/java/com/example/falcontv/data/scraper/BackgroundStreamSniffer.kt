package com.example.falcontv.data.scraper

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class StreamResult(
    val url: String,
    val cookie: String? = null
)

/**
 * Background Stream Sniffer with Cloudflare Cookie support.
 */
class BackgroundStreamSniffer(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun sniffStreamUrl(pageUrl: String, timeoutMs: Long = 15000): Result<StreamResult> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            var isResumed = false
            var webView: WebView? = null

            val cleanup = {
                mainHandler.post {
                    try {
                        webView?.stopLoading()
                        webView?.destroy()
                        webView = null
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            val timeoutRunnable = Runnable {
                if (!isResumed) {
                    isResumed = true
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(Exception("Video akış adresi zaman aşımına uğradı (15 sn).")))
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
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                    }

                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)

                            if (isVideoStreamUrl(url)) {
                                if (!isResumed) {
                                    isResumed = true
                                    mainHandler.removeCallbacks(timeoutRunnable)
                                    val cookieHeader = cookieManager.getCookie(url) ?: cookieManager.getCookie(pageUrl)
                                    cleanup()
                                    if (continuation.isActive) {
                                        continuation.resume(Result.success(StreamResult(url = url, cookie = cookieHeader)))
                                    }
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    loadUrl(pageUrl)
                }
            } catch (e: Exception) {
                if (!isResumed) {
                    isResumed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    cleanup()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(e))
                    }
                }
            }

            continuation.invokeOnCancellation {
                mainHandler.removeCallbacks(timeoutRunnable)
                cleanup()
            }
        }
    }

    private fun isVideoStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (lower.endsWith(".jpg") || lower.endsWith(".png") || lower.endsWith(".gif") ||
            lower.endsWith(".js") || lower.endsWith(".css") || lower.endsWith(".ico") || lower.endsWith(".woff")) {
            return false
        }
        return lower.contains(".m3u8") ||
                (lower.contains(".mp4") && !lower.contains("favicon")) ||
                lower.contains("video.sibnet.ru/v/") ||
                (lower.contains("vidmoly") && lower.contains(".m3u8")) ||
                (lower.contains("ok.ru") && (lower.contains("video") || lower.contains("m3u8")))
    }
}
