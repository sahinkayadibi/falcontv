package com.example.falcontv.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.data.scraper.CloudflarePageInspector
import com.example.falcontv.data.scraper.SiteDomainHelper
import org.json.JSONObject
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareDialog(
    url: String,
    onResolved: (cookie: String, userAgent: String, html: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val handler = remember { Handler(Looper.getMainLooper()) }
    val hostLabel = remember(url) { SiteDomainHelper.extractHostDisplay(url) }

    DisposableEffect(Unit) {
        onDispose {
            handler.removeCallbacksAndMessages(null)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1117))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161B22))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Güvenlik Doğrulaması",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$hostLabel — Doğrulama tamamlanınca otomatik kapanır",
                        color = Color(0xFF9AA4B2),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color.White
                    )
                }
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { context ->
                WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        // Keep native WebView User-Agent so Client Hints match Cloudflare verification
                    }
                    val nativeUa = settings.userAgentString
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    var resolved = false
                    var currentLoadedUrl = url

                    lateinit var pollForResolution: Runnable
                    pollForResolution = Runnable {
                        if (resolved || !isAttachedToWindow) return@Runnable

                        val cookieHeader = listOfNotNull(
                            cookieManager.getCookie(currentLoadedUrl),
                            cookieManager.getCookie(url)
                        ).firstOrNull { it.isNotBlank() }

                        evaluateJavascript(
                            "(function(){return JSON.stringify({title:document.title||'',text:document.body?document.body.innerText:'',html:document.documentElement?document.documentElement.outerHTML:''});})()"
                        ) { value ->
                            if (resolved || value == null || value == "null") {
                                if (!resolved && isAttachedToWindow) {
                                    handler.postDelayed(pollForResolution, 500L)
                                }
                                return@evaluateJavascript
                            }
                            try {
                                val jsonText = JSONTokener(value).nextValue() as? String ?: return@evaluateJavascript
                                val page = JSONObject(jsonText)
                                val title = page.optString("title")
                                val body = page.optString("text")
                                val html = page.optString("html")
                                val challengeVisible = CloudflarePageInspector.isChallengePage(title, body, html)
                                val readyRealPage = CloudflarePageInspector.isReadyRealPage(title, body, html)
                                val hasClearanceCookie = cookieHeader
                                    ?.split(";")
                                    ?.any { it.trim().startsWith("cf_clearance=") } == true

                                if (!challengeVisible && (readyRealPage || hasClearanceCookie)) {
                                    resolved = true
                                    handler.removeCallbacks(pollForResolution)
                                    cookieManager.flush()
                                    onResolved(cookieHeader.orEmpty(), nativeUa, html)
                                } else {
                                    handler.postDelayed(pollForResolution, 500L)
                                }
                            } catch (_: Exception) {
                                handler.postDelayed(pollForResolution, 500L)
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                            super.onPageFinished(view, loadedUrl)
                            if (!loadedUrl.isNullOrBlank()) {
                                currentLoadedUrl = loadedUrl
                            }
                            handler.removeCallbacks(pollForResolution)
                            handler.postDelayed(pollForResolution, 200L)
                        }
                    }
                    loadUrl(url)
                }
            },
                onRelease = { webView ->
                    handler.removeCallbacksAndMessages(null)
                    webView.stopLoading()
                    webView.destroy()
                }
            )
        }
    }
}
