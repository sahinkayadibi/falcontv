package com.example.falcontv.ui.screens

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.falcontv.data.scraper.CloudflarePageInspector
import com.example.falcontv.data.scraper.SiteDomainHelper
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudflareDialog(
    url: String,
    onResolved: (cookie: String, userAgent: String, html: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val handler = remember { Handler(Looper.getMainLooper()) }
    val hostLabel = remember(url) { SiteDomainHelper.extractHostDisplay(url) }
    val closeFocusRequester = remember { FocusRequester() }
    var webViewMissingError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isTv) {
        if (isTv) {
            delay(100)
            closeFocusRequester.safeRequestFocus()
        }
    }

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
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 8.dp)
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
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .focusRequester(closeFocusRequester)
                        .tvFocusHighlight(shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color.White
                    )
                }
            }

            if (webViewMissingError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = webViewMissingError.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            } else {
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        try {
                            WebView(ctx).apply {
                                isFocusable = true
                                isFocusableInTouchMode = true
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                }
                                val nativeUa = settings.userAgentString
                                val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()
                                cookieManager?.setAcceptCookie(true)
                                cookieManager?.setAcceptThirdPartyCookies(this, true)

                                var resolved = false
                                var currentLoadedUrl = url

                                lateinit var pollForResolution: Runnable
                                pollForResolution = Runnable {
                                    if (resolved || !isAttachedToWindow) return@Runnable

                                    val cookieHeader = listOfNotNull(
                                        runCatching { cookieManager?.getCookie(currentLoadedUrl) }.getOrNull(),
                                        runCatching { cookieManager?.getCookie(url) }.getOrNull()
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
                                                runCatching { cookieManager?.flush() }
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
                        } catch (t: Throwable) {
                            webViewMissingError = "Bu TV cihazında WebView bileşeni başlatılamadı (${t.localizedMessage ?: "WebView eksik"})."
                            FrameLayout(ctx)
                        }
                    },
                    onRelease = { view ->
                        handler.removeCallbacksAndMessages(null)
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
    }
}
