package com.example.falcontv.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareBypassDialog(
    pageUrl: String,
    onStreamFound: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val cancelFocusRequester = remember { FocusRequester() }
    var statusText by remember { mutableStateOf("Güvenlik kontrolü doğrulanıyor...") }

    LaunchedEffect(isTv) {
        if (isTv) {
            delay(100)
            cancelFocusRequester.safeRequestFocus()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Video Bağlantısı Doğrulanıyor",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            try {
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        mediaPlaybackRequiresUserGesture = false
                                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                        userAgentString = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                                    }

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
                                            if (lower.contains(".m3u8") || lower.contains(".mp4") || lower.contains("video.sibnet.ru/v/")) {
                                                val cookies = runCatching { cookieManager?.getCookie(url) }.getOrNull()
                                                onStreamFound(url, cookies)
                                            }
                                            return super.shouldInterceptRequest(view, request)
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            statusText = "Sayfa bağlandı, video bekleniyor..."
                                        }
                                    }

                                    loadUrl(pageUrl)
                                }
                            } catch (_: Throwable) {
                                statusText = "Sistem WebView bileşeni başlatılamadı."
                                FrameLayout(ctx)
                            }
                        },
                        onRelease = { view ->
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
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .focusRequester(cancelFocusRequester)
                    .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
            ) {
                Text("İptal")
            }
        },
        shape = RoundedCornerShape(16.dp)
    )
}
