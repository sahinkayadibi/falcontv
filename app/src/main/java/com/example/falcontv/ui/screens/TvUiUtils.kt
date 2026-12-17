package com.example.falcontv.ui.screens

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Android TV, Google TV, TV Box ve Amazon Fire TV Stick (Fire OS) cihazlarını güvenilir biçimde tespit eder.
 */
fun isTelevisionDevice(context: Context): Boolean {
    val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    val pm = context.packageManager
    val hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    val hasTelevisionFeature = pm.hasSystemFeature("android.hardware.type.television")
    val hasFireTvFeature = pm.hasSystemFeature("amazon.hardware.fire_tv")
    val isAmazonFireTvModel = Build.MANUFACTURER.equals("Amazon", ignoreCase = true) &&
        (Build.MODEL.startsWith("AFT", ignoreCase = true) ||
            uiMode == Configuration.UI_MODE_TYPE_TELEVISION)
    return uiMode == Configuration.UI_MODE_TYPE_TELEVISION ||
        hasLeanback ||
        hasTelevisionFeature ||
        hasFireTvFeature ||
        isAmazonFireTvModel
}

/**
 * Amazon Fire OS (GMS / Google Play Services bulunmayan cihaz) kontrolü.
 */
fun isAmazonFireOsDevice(context: Context): Boolean {
    return Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
        context.packageManager.hasSystemFeature("amazon.hardware.fire_tv")
}

/**
 * TV ekranlarında (720p, 1080p, 4K) overscan nedeniyle kenarların kesilmesini önleyen güvenli boşluk.
 * Telefon ve tabletlerde hiçbir ek boşluk eklemez.
 */
fun Modifier.tvSafeOverscanPadding(
    isTv: Boolean,
    horizontal: Dp = 18.dp,
    vertical: Dp = 8.dp
): Modifier = if (isTv) {
    this.padding(horizontal = horizontal, vertical = vertical)
} else {
    this
}

/**
 * Kumanda (D-Pad) odağı geldiğinde net çerçeve, isteğe bağlı hafif arka plan aydınlatması ve
 * ölçeklendirme (scale) geri bildirimi verir.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color = Color.White,
    borderWidth: Dp = 2.5.dp,
    scaleOnFocus: Float = 1.03f,
    focusedBackgroundColor: Color = Color.Transparent
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    this
        .onFocusChanged { isFocused = it.hasFocus }
        .scale(if (isFocused) scaleOnFocus else 1f)
        .then(
            if (isFocused && focusedBackgroundColor != Color.Transparent) {
                Modifier.background(focusedBackgroundColor, shape)
            } else {
                Modifier
            }
        )
        .then(
            if (isFocused) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else {
                Modifier
            }
        )
}

/**
 * FocusRequester çağrılarında zamanlama kaynaklı çökme riskini ortadan kaldırır.
 */
fun FocusRequester.safeRequestFocus(): Boolean {
    return runCatching {
        requestFocus()
        true
    }.getOrDefault(false)
}

/**
 * TV kumandasında TextField içindeyken Yukarı/Aşağı yön tuşlarıyla odak tuzağına (focus trap)
 * düşmeden diğer alanlara geçiş yapılmasını sağlar.
 */
fun Modifier.tvDpadTextFieldNavigation(
    focusManager: FocusManager,
    onDoneAction: (() -> Unit)? = null
): Modifier = this.onPreviewKeyEvent { keyEvent ->
    if (keyEvent.type == KeyEventType.KeyDown) {
        when (keyEvent.key) {
            Key.DirectionDown -> {
                focusManager.moveFocus(FocusDirection.Down)
                true
            }
            Key.DirectionUp -> {
                focusManager.moveFocus(FocusDirection.Up)
                true
            }
            Key.Enter, Key.NumPadEnter -> {
                if (onDoneAction != null) {
                    onDoneAction()
                    true
                } else {
                    false
                }
            }
            else -> false
        }
    } else {
        false
    }
}

/**
 * Telefon/tablette ModalBottomSheet, Android TV ve Fire TV (720p/1080p/4K) ekranlarında
 * taşma yapmayan ortalanmış pencere kapsayıcısı.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheetContainer(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    if (isTv) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .widthIn(min = 420.dp, max = 720.dp)
                    .fillMaxHeight(0.90f)
                    .padding(vertical = 10.dp)
            ) {
                Box(modifier = Modifier.padding(top = 14.dp)) {
                    content()
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            content()
        }
    }
}
