package com.example.falcontv.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareDialog(
    url: String,
    onResolved: (cookie: String, userAgent: String, html: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val userAgentStr = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        userAgentString = userAgentStr
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            view?.evaluateJavascript("(function() { return document.title; })();") { title ->
                                val cleanTitle = title?.replace("\"", "") ?: ""
                                if (!cleanTitle.contains("Just a moment", ignoreCase = true) &&
                                    !cleanTitle.contains("Cloudflare", ignoreCase = true)
                                ) {
                                    val cookieHeader = cookieManager.getCookie(url) ?: loadedUrl?.let { cookieManager.getCookie(it) }
                                    if (cookieHeader != null) {
                                        view.evaluateJavascript("(function() { return document.documentElement.outerHTML; })();") { htmlString ->
                                            val html = htmlString?.replace("\\u003C", "<")
                                                ?.replace("\\\"", "\"")
                                                ?.replace("\\n", "\n")
                                                ?.replace("^\"|\"$".toRegex(), "")
                                            onResolved(cookieHeader, userAgentStr, html)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    loadUrl(url)
                }
            }
        )
    }
}
