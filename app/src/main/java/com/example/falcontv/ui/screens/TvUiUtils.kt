package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Amazon Fire OS ve Android TV'de Dialog/BottomSheet pencerelerindeki yapışkan sanal klavyeyi
 * (Ev tuşuna basıldığında veya Geri ile çıkıldığında) tüm pencere token'larından zorla kapatır.
 */
fun hideSoftKeyboardForcefully(context: Context, view: View? = null) {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
    val activity = context.findHostActivity()
    val tokens = linkedSetOf<android.os.IBinder>()
    view?.windowToken?.let { tokens.add(it) }
    view?.applicationWindowToken?.let { tokens.add(it) }
    activity?.currentFocus?.windowToken?.let { tokens.add(it) }
    activity?.window?.decorView?.windowToken?.let { tokens.add(it) }
    activity?.window?.decorView?.applicationWindowToken?.let { tokens.add(it) }
    tokens.forEach { token ->
        runCatching { imm.hideSoftInputFromWindow(token, 0) }
    }
    runCatching { view?.clearFocus() }
    runCatching { activity?.currentFocus?.clearFocus() }
}

/**
 * Uygulama arka plana alındığında (Fire TV Ev tuşu dahil) veya pencere kapandığında
 * açık olan tüm sanal klavyeleri zorla kapatır.
 */
@Composable
fun ForceHideImeOnPauseEffect(
    onPauseOrStop: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    DisposableEffect(lifecycleOwner, context, view) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onPauseOrStop()
                runCatching { keyboardController?.hide() }
                runCatching { focusManager.clearFocus(force = true) }
                hideSoftKeyboardForcefully(context, view)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { keyboardController?.hide() }
            hideSoftKeyboardForcefully(context, view)
        }
    }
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
 * Telefon/tablette standart OutlinedTextField, Android TV ve Fire TV Stick'te ise
 * tıklayarak-düzenle (Click-to-Edit) davranışı sunan güvenli metin alanı:
 * - TV'de kumanda ile alanlar arasında gezerken sanal klavye ASLA otomatik açılmaz (klavye döngüsü biter).
 * - Kullanıcı OK / Enter'a bastığında klavye açılır.
 * - Sanal klavyedeki İleri (Next) veya Tamam (Done) tuşu doğrudan bir sonraki alana veya butona geçer.
 * - Geri tuşu yalnızca aktif alanın klavyesini kapatır ve odağı aynı alana geri verir (başka alana atlayıp klavyeyi yeniden açmaz).
 * - Fire TV Ev tuşuna basıldığında sanal klavye zorla kapatılır.
 */
@Composable
fun TvFriendlyOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    labelText: String,
    modifier: Modifier = Modifier,
    placeholderText: String = "",
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = RoundedCornerShape(14.dp),
    containerFocusRequester: FocusRequester = remember { FocusRequester() },
    externalEditTrigger: Int = 0,
    onNextOrDone: () -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    val effectiveVisualTransformation = if (isPassword && !passwordVisible) {
        PasswordVisualTransformation()
    } else {
        VisualTransformation.None
    }

    if (!isTv) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(labelText) },
            placeholder = if (placeholderText.isNotBlank()) {
                { Text(placeholderText) }
            } else null,
            singleLine = true,
            visualTransformation = effectiveVisualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = KeyboardActions(
                onNext = { onNextOrDone() },
                onDone = {
                    keyboardController?.hide()
                    hideSoftKeyboardForcefully(context, view)
                    onNextOrDone()
                },
                onGo = {
                    keyboardController?.hide()
                    hideSoftKeyboardForcefully(context, view)
                    onNextOrDone()
                }
            ),
            trailingIcon = trailingIcon,
            shape = shape,
            modifier = modifier
                .fillMaxWidth()
                .focusRequester(containerFocusRequester)
        )
        return
    }

    var isEditing by remember { mutableStateOf(false) }
    var isBoxFocused by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }

    fun closeEditing(restoreFocusToSelf: Boolean) {
        isEditing = false
        runCatching { keyboardController?.hide() }
        hideSoftKeyboardForcefully(context, view)
        if (restoreFocusToSelf) {
            scope.launch {
                delay(60L)
                containerFocusRequester.safeRequestFocus()
            }
        }
    }

    fun finishAndAdvance() {
        isEditing = false
        runCatching { keyboardController?.hide() }
        hideSoftKeyboardForcefully(context, view)
        onNextOrDone()
    }

    // Bir önceki alanın "Next" tuşu ile doğrudan bu alanı düzenleme moduna geçir
    LaunchedEffect(externalEditTrigger) {
        if (externalEditTrigger > 0) {
            isEditing = true
        }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            delay(80L)
            if (inputFocusRequester.safeRequestFocus()) {
                runCatching { keyboardController?.show() }
            }
        }
    }

    ForceHideImeOnPauseEffect(
        onPauseOrStop = {
            if (isEditing) {
                isEditing = false
            }
        }
    )

    BackHandler(enabled = isEditing) {
        closeEditing(restoreFocusToSelf = true)
    }

    if (isEditing) {
        Column(modifier = modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(labelText) },
                placeholder = if (placeholderText.isNotBlank()) {
                    { Text(placeholderText) }
                } else null,
                singleLine = true,
                visualTransformation = effectiveVisualTransformation,
                keyboardOptions = keyboardOptions,
                keyboardActions = KeyboardActions(
                    onNext = { finishAndAdvance() },
                    onDone = { finishAndAdvance() },
                    onGo = { finishAndAdvance() },
                    onSend = { finishAndAdvance() }
                ),
                shape = shape,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(inputFocusRequester)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown) {
                            when (keyEvent.key) {
                                Key.Back, Key.Escape -> {
                                    closeEditing(restoreFocusToSelf = true)
                                    true
                                }
                                Key.Tab -> {
                                    finishAndAdvance()
                                    true
                                }
                                Key.DirectionDown -> {
                                    closeEditing(restoreFocusToSelf = false)
                                    scope.launch {
                                        delay(40L)
                                        focusManager.moveFocus(FocusDirection.Down)
                                    }
                                    true
                                }
                                Key.DirectionUp -> {
                                    closeEditing(restoreFocusToSelf = false)
                                    scope.launch {
                                        delay(40L)
                                        focusManager.moveFocus(FocusDirection.Up)
                                    }
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        .clickable { closeEditing(restoreFocusToSelf = true) }
                ) {
                    Text(
                        text = "Klavyeyi Kapat",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .tvFocusHighlight(shape = RoundedCornerShape(10.dp))
                        .clickable { finishAndAdvance() }
                ) {
                    Text(
                        text = if (keyboardOptions.imeAction == ImeAction.Next) "İleri →" else "Tamam ✓",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    } else {
        val displayText = when {
            value.isEmpty() -> placeholderText.ifBlank { "Yazmak için OK tuşuna basın" }
            isPassword && !passwordVisible -> "•".repeat(value.length.coerceAtMost(20))
            else -> value
        }
        Surface(
            shape = shape,
            color = if (isBoxFocused) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            border = BorderStroke(
                width = if (isBoxFocused) 2.5.dp else 1.dp,
                color = if (isBoxFocused) {
                    Color.White
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                }
            ),
            modifier = modifier
                .fillMaxWidth()
                .scale(if (isBoxFocused) 1.02f else 1f)
                .clip(shape)
                .focusRequester(containerFocusRequester)
                .onFocusChanged { isBoxFocused = it.hasFocus }
                .clickable { isEditing = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBoxFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (value.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isBoxFocused) {
                        Text(
                            text = "OK • Yaz",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Düzenle",
                        tint = if (isBoxFocused) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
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
    val view = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    val safeDismiss: () -> Unit = {
        hideSoftKeyboardForcefully(context, view)
        onDismiss()
    }

    if (isTv) {
        Dialog(
            onDismissRequest = safeDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            ForceHideImeOnPauseEffect()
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
            onDismissRequest = safeDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            ForceHideImeOnPauseEffect()
            content()
        }
    }
}
