package com.example.falcontv.ui.screens

import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Window-Attached Sniffer WebView.
 * Being attached to the active Compose View hierarchy prevents Android OS
 * from throttling JavaScript, DOM timers, and AJAX requests.
 */
@Composable
fun AttachedSnifferWebView(
    pageUrl: String,
    onStreamDetected: (String, String?) -> Unit
) {
    Box(
        modifier = Modifier
            .size(1.dp)
            .alpha(0.01f)
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(1, 1)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                    }

                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url?.toString() ?: return super.shouldInterceptRequest(view, request)

                            val lower = url.lowercase()
                            if (isVideoStream(lower)) {
                                val cookies = cookieManager.getCookie(url) ?: cookieManager.getCookie(pageUrl)
                                onStreamDetected(url, cookies)
                            }
                            return super.shouldInterceptRequest(view, request)
                        }
                    }

                    loadUrl(pageUrl)
                }
            },
            update = { webView ->
                webView.loadUrl(pageUrl)
            }
        )
    }
}

private fun isVideoStream(url: String): Boolean {
    if (url.endsWith(".jpg") || url.endsWith(".png") || url.endsWith(".gif") ||
        url.endsWith(".js") || url.endsWith(".css") || url.endsWith(".ico") || url.endsWith(".woff")) {
        return false
    }
    return url.contains(".m3u8") ||
            (url.contains(".mp4") && !url.contains("favicon")) ||
            url.contains("video.sibnet.ru/v/") ||
            (url.contains("vidmoly") && url.contains(".m3u8")) ||
            (url.contains("ok.ru") && (url.contains("video") || url.contains("m3u8")))
}
