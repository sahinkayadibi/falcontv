package com.example.falcontv.ui.player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.falcontv.data.model.AppOrientationMode
import com.example.falcontv.data.scraper.StreamPlaybackUtils
import com.example.falcontv.ui.screens.isTelevisionDevice
import com.example.falcontv.ui.screens.safeRequestFocus
import com.example.falcontv.ui.screens.tvFocusHighlight
import com.example.falcontv.ui.screens.tvSafeOverscanPadding
import kotlinx.coroutines.delay

internal tailrec fun Context.findPlayerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPlayerActivity()
    else -> null
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebPlayerScreen(
    title: String,
    webUrl: String,
    appOrientationMode: AppOrientationMode = AppOrientationMode.AUTO,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val activity = remember(context) { context.findPlayerActivity() }
    val latestAppOrientationMode by rememberUpdatedState(appOrientationMode)
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLandscape by remember(webUrl) { mutableStateOf(true) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var webViewInitError by remember { mutableStateOf<String?>(null) }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val backButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(webUrl) {
        isLandscape = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    LaunchedEffect(isTv, webViewInitError) {
        if (isTv) {
            delay(120)
            backButtonFocusRequester.safeRequestFocus()
        }
    }

    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = if (isTv) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                when (latestAppOrientationMode) {
                    AppOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    AppOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    AppOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, activity) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    webViewRef?.keepScreenOn = false
                    runCatching { webViewRef?.onPause() }
                    runCatching { webViewRef?.pauseTimers() }
                }
                Lifecycle.Event.ON_STOP -> {
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    webViewRef?.keepScreenOn = false
                    // Pause active HTML5 media playback when sent to background
                    runCatching {
                        webViewRef?.evaluateJavascript(
                            "(function(){var v=document.querySelectorAll('video,audio');for(var i=0;i<v.length;i++){try{v[i].pause();}catch(e){}}})();",
                            null
                        )
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (webViewInitError == null) {
                        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        webViewRef?.keepScreenOn = true
                    }
                    runCatching { webViewRef?.resumeTimers() }
                    runCatching { webViewRef?.onResume() }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            webViewRef?.keepScreenOn = false
        }
    }

    BackHandler(enabled = true) {
        if (customView != null) {
            customViewCallback?.onCustomViewHidden()
            customView = null
            customViewCallback = null
        } else {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (webViewInitError == null) {
            // Keep the WebView mounted even while HTML5 fullscreen customView is active
            AndroidView(
                factory = { ctx ->
                    try {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            keepScreenOn = true
                            isFocusable = true
                            isFocusableInTouchMode = true
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                allowFileAccess = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                userAgentString = StreamPlaybackUtils.DEFAULT_USER_AGENT
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString()?.lowercase()
                                    if (url != null && (url.contains("ads") || url.contains("pop") || url.contains("banner"))) {
                                        return true
                                    }
                                    return false
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customView = view
                                    customViewCallback = callback
                                }

                                override fun onHideCustomView() {
                                    customViewCallback?.onCustomViewHidden()
                                    customView = null
                                    customViewCallback = null
                                }
                            }

                            tag = webUrl
                            loadUrl(webUrl, mapOf("Referer" to webUrl))
                        }.also { webViewRef = it }
                    } catch (t: Throwable) {
                        webViewInitError = "Bu cihazda sistem WebView bileşeni bulunamadı veya devre dışı (${t.localizedMessage ?: "WebView hatası"})."
                        FrameLayout(ctx)
                    }
                },
                update = { view ->
                    val webView = view as? WebView ?: return@AndroidView
                    webViewRef = webView
                    if (webView.tag != webUrl) {
                        webView.tag = webUrl
                        webView.loadUrl(webUrl, mapOf("Referer" to webUrl))
                    }
                },
                onRelease = { view ->
                    val webView = view as? WebView
                    webViewRef = null
                    if (webView != null) {
                        try {
                            webView.keepScreenOn = false
                            webView.onPause()
                            webView.stopLoading()
                            webView.webViewClient = WebViewClient()
                            webView.webChromeClient = null
                            webView.loadUrl("about:blank")
                            (webView.parent as? ViewGroup)?.removeView(webView)
                            webView.removeAllViews()
                            webView.destroy()
                        } catch (_: Throwable) {
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = webViewInitError.orEmpty(),
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onBack,
                        modifier = Modifier
                            .focusRequester(backButtonFocusRequester)
                            .tvFocusHighlight(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("Geri Dön")
                    }
                }
            }
        }

        if (customView != null) {
            // HTML5 Fullscreen Video Overlay drawn above the mounted WebView
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        keepScreenOn = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    val target = customView
                    container.removeAllViews()
                    if (target != null) {
                        (target.parent as? ViewGroup)?.removeView(target)
                        container.addView(
                            target,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                onRelease = { container ->
                    container.keepScreenOn = false
                    container.removeAllViews()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        } else {
            // Top Header Bar with Back Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .statusBarsPadding()
                    .tvSafeOverscanPadding(isTv = isTv, horizontal = 20.dp, vertical = 8.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTv) 44.dp else 40.dp)
                        .then(if (webViewInitError == null) Modifier.focusRequester(backButtonFocusRequester) else Modifier)
                        .tvFocusHighlight(shape = CircleShape)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBack
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Geri",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!isTv) {
                    IconButton(
                        onClick = {
                            isLandscape = !isLandscape
                            activity?.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ScreenRotation,
                            contentDescription = if (isLandscape) "Dikey Konuma Geç" else "Yatay Konuma Geç",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
