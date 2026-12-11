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

data class CloudflareResult(
    val cookie: String,
    val userAgent: String,
    val html: String? = null
)

class CloudflareBypasser(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())

    suspend fun bypass(url: String, timeoutMs: Long = 20000): Result<CloudflareResult> = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            var isResumed = false
            var webView: WebView? = null
            val userAgent = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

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
                        continuation.resume(Result.failure(Exception("Cloudflare bypass zaman aşımı (20 sn).")))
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
                        userAgentString = userAgent
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            view?.evaluateJavascript(
                                "(function() { return document.title; })();"
                            ) { title ->
                                val cleanTitle = title?.replace("\"", "") ?: ""
                                // Eğer sayfa başlığı "Just a moment..." değilse Cloudflare aşılmış demektir.
                                if (!cleanTitle.contains("Just a moment", ignoreCase = true) &&
                                    !cleanTitle.contains("Cloudflare", ignoreCase = true)) {

                                    if (!isResumed) {
                                        view.evaluateJavascript("(function() { return document.documentElement.outerHTML; })();") { htmlString ->
                                            val html = htmlString?.replace("\\u003C", "<")
                                                ?.replace("\\\"", "\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("^\"|\"$".toRegex(), "")
                                                
                                            val cookieHeader = cookieManager.getCookie(url) ?: cookieManager.getCookie(loadedUrl)
                                            if (cookieHeader != null) {
                                                isResumed = true
                                                mainHandler.removeCallbacks(timeoutRunnable)
                                                cleanup()
                                                if (continuation.isActive) {
                                                    continuation.resume(Result.success(CloudflareResult(cookieHeader, userAgent, html)))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    loadUrl(url)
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
}
