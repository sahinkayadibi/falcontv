package com.example.falcontv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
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
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
 * Kumanda (D-Pad) odağı geldiğinde net çerçeve, mor ambient gölge/parıltı ve
 * ölçeklendirme (scale) geri bildirimi verir.
 */
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(14.dp),
    borderColor: Color = Color.White,
    borderWidth: Dp = 2.5.dp,
    scaleOnFocus: Float = 1.05f,
    focusedBackgroundColor: Color = Color.Transparent,
    glowColor: Color = Color(0xFF8B5CF6)
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "tv_focus_scale"
    )
    this
        .onFocusChanged { isFocused = it.hasFocus }
        .scale(scale)
        .then(
            if (isFocused) {
                Modifier.shadow(
                    elevation = 12.dp,
                    shape = shape,
                    ambientColor = glowColor,
                    spotColor = glowColor
                )
            } else Modifier
        )
        .clip(shape)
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
 * Ana sayfa ve raflar yüklenirken kullanılan koyu gri iskelet (shimmer) efekti.
 */
@Composable
fun Modifier.shimmerEffect(
    shape: Shape = RoundedCornerShape(12.dp)
): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    this
        .clip(shape)
        .background(Color(0xFF282838).copy(alpha = alpha), shape)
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
 * Telefon/tablette standart OutlinedTextField, Android TV ve Fire TV Stick'te ise
 * D-Pad odaklaması esnasında sanal klavyeyi otomatik açmayan, OK / DPAD_CENTER basıldığında
 * klavyeyi açan ve yön tuşlarında (Yukarı / Aşağı / BACK) klavyeyi kapatıp odağı sorunsuzca
 * hareket ettiren TV uyumlu Arama Kutusu.
 */
@Composable
fun TvFriendlySearchTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholderText: String = "Bölümlerde ara...",
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    containerFocusRequester: FocusRequester = remember { FocusRequester() },
    onMoveDown: (() -> Boolean)? = null,
    onMoveUp: (() -> Boolean)? = null,
    onSearchSubmit: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isTv = remember(context) { isTelevisionDevice(context) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var isEditingOnTv by remember { mutableStateOf(false) }
    var isContainerFocused by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }

    fun exitTvEditing(moveDirection: FocusDirection? = null, customMove: (() -> Boolean)? = null) {
        isEditingOnTv = false
        runCatching { keyboardController?.hide() }
        hideSoftKeyboardForcefully(context, view)
        scope.launch {
            delay(50L)
            if (customMove?.invoke() == true) {
                // Handled by custom move lambda
            } else if (moveDirection != null) {
                focusManager.moveFocus(moveDirection)
            } else {
                containerFocusRequester.safeRequestFocus()
            }
        }
    }

    LaunchedEffect(isEditingOnTv) {
        if (isTv && isEditingOnTv) {
            delay(70L)
            if (inputFocusRequester.safeRequestFocus()) {
                runCatching { keyboardController?.show() }
            }
        }
    }

    if (isTv) {
        ForceHideImeOnPauseEffect(
            onPauseOrStop = {
                if (isEditingOnTv) {
                    isEditingOnTv = false
                }
            }
        )
        BackHandler(enabled = isEditingOnTv) {
            exitTvEditing(moveDirection = null)
        }
    }

    if (isTv && !isEditingOnTv) {
        Surface(
            shape = shape,
            color = if (isContainerFocused) Color(0xFF14141E) else Color(0xFF14141E),
            border = BorderStroke(
                width = if (isContainerFocused) 2.5.dp else 1.dp,
                color = if (isContainerFocused) Color.White else Color(0xFF2E2E3E)
            ),
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .scale(if (isContainerFocused) 1.02f else 1f)
                .clip(shape)
                .focusRequester(containerFocusRequester)
                .onFocusChanged { isContainerFocused = it.hasFocus }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.DirectionDown -> {
                                if (onMoveDown?.invoke() == true) {
                                    true
                                } else {
                                    focusManager.moveFocus(FocusDirection.Down)
                                    true
                                }
                            }
                            Key.DirectionUp -> {
                                if (onMoveUp?.invoke() == true) {
                                    true
                                } else {
                                    focusManager.moveFocus(FocusDirection.Up)
                                    true
                                }
                            }
                            Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                                isEditingOnTv = true
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .clickable { isEditingOnTv = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Arama İkonu",
                    tint = if (isContainerFocused) Color(0xFF8B5CF6) else Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = value.ifEmpty { placeholderText },
                    color = if (value.isEmpty()) Color.Gray else Color.White,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isContainerFocused && value.isEmpty()) {
                    Text(
                        text = "OK • Ara",
                        color = Color(0xFF8B5CF6),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                if (value.isNotEmpty()) {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Temizle",
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    } else {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholderText, fontSize = 12.sp, color = Color.Gray) },
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isEditingOnTv) Color(0xFF8B5CF6) else Color.Gray,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = if (value.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Temizle",
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else null,
            singleLine = true,
            shape = shape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    onSearchSubmit?.invoke()
                    if (isTv) exitTvEditing(moveDirection = FocusDirection.Down, customMove = onMoveDown)
                    else keyboardController?.hide()
                },
                onDone = {
                    onSearchSubmit?.invoke()
                    if (isTv) exitTvEditing(moveDirection = FocusDirection.Down, customMove = onMoveDown)
                    else keyboardController?.hide()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF8B5CF6),
                unfocusedBorderColor = Color(0xFF2E2E3E),
                focusedContainerColor = Color(0xFF14141E),
                unfocusedContainerColor = Color(0xFF14141E),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .focusRequester(inputFocusRequester)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        when (keyEvent.key) {
                            Key.Back, Key.Escape -> {
                                if (isTv) {
                                    exitTvEditing(moveDirection = null)
                                    true
                                } else false
                            }
                            Key.DirectionDown -> {
                                if (isTv) {
                                    exitTvEditing(moveDirection = FocusDirection.Down, customMove = onMoveDown)
                                    true
                                } else false
                            }
                            Key.DirectionUp -> {
                                if (isTv) {
                                    exitTvEditing(moveDirection = FocusDirection.Up, customMove = onMoveUp)
                                    true
                                } else false
                            }
                            Key.Enter, Key.NumPadEnter -> {
                                if (isTv) {
                                    onSearchSubmit?.invoke()
                                    exitTvEditing(moveDirection = FocusDirection.Down, customMove = onMoveDown)
                                    true
                                } else false
                            }
                            else -> false
                        }
                    } else false
                }
        )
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

/**
 * Software-based fast StackBlur algorithm on Bitmap.
 * Fire TV Stick (Android 9/11 - API 28-30) cihazlarında Android 12+ (API 31+) gerektiren
 * RenderEffect veya Modifier.blur() yerine %100 uyumlu, yüksek performanslı yazılım tabanlı blur.
 */
fun applyFastSoftwareBlur(source: Bitmap, radius: Int = 14): Bitmap {
    if (radius < 1) return source
    val width = source.width
    val height = source.height
    if (width <= 0 || height <= 0) return source

    val bitmap = try {
        source.copy(Bitmap.Config.ARGB_8888, true)
    } catch (e: Exception) {
        null
    } ?: return source

    val pix = IntArray(width * height)
    bitmap.getPixels(pix, 0, width, 0, 0, width, height)

    val wm = width - 1
    val hm = height - 1
    val wh = width * height
    val div = radius + radius + 1

    val r = IntArray(wh)
    val g = IntArray(wh)
    val b = IntArray(wh)
    val vmin = IntArray(maxOf(width, height))

    var divsum = (div + 1) shr 1
    divsum *= divsum
    val dv = IntArray(256 * divsum)
    for (i in 0 until 256 * divsum) {
        dv[i] = i / divsum
    }

    var yw = 0
    var yi = 0

    val stack = Array(div) { IntArray(3) }
    var stackpointer: Int
    var stackstart: Int
    var rbs: Int
    val r1 = radius + 1
    var routsum: Int
    var goutsum: Int
    var boutsum: Int
    var rinsum: Int
    var ginsum: Int
    var binsum: Int
    var rsum: Int
    var gsum: Int
    var bsum: Int

    for (y in 0 until height) {
        rinsum = 0
        ginsum = 0
        binsum = 0
        routsum = 0
        goutsum = 0
        boutsum = 0
        rsum = 0
        gsum = 0
        bsum = 0
        for (i in -radius..radius) {
            val p = pix[yi + minOf(wm, maxOf(i, 0))]
            val sir = stack[i + radius]
            sir[0] = (p and 0xff0000) shr 16
            sir[1] = (p and 0x00ff00) shr 8
            sir[2] = (p and 0x0000ff)
            rbs = r1 - Math.abs(i)
            rsum += sir[0] * rbs
            gsum += sir[1] * rbs
            bsum += sir[2] * rbs
            if (i > 0) {
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
            } else {
                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]
            }
        }
        stackpointer = radius

        for (x in 0 until width) {
            r[yi] = dv[rsum]
            g[yi] = dv[gsum]
            b[yi] = dv[bsum]

            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum

            stackstart = stackpointer - radius + div
            val sir = stack[stackstart % div]

            routsum -= sir[0]
            goutsum -= sir[1]
            boutsum -= sir[2]

            if (y == 0) {
                vmin[x] = minOf(x + radius + 1, wm)
            }
            val p = pix[yw + vmin[x]]

            sir[0] = (p and 0xff0000) shr 16
            sir[1] = (p and 0x00ff00) shr 8
            sir[2] = (p and 0x0000ff)

            rinsum += sir[0]
            ginsum += sir[1]
            binsum += sir[2]

            rsum += rinsum
            gsum += ginsum
            bsum += binsum

            stackpointer = (stackpointer + 1) % div
            val sirNext = stack[stackpointer % div]

            routsum += sirNext[0]
            goutsum += sirNext[1]
            boutsum += sirNext[2]

            rinsum -= sirNext[0]
            ginsum -= sirNext[1]
            binsum -= sirNext[2]

            yi++
        }
        yw += width
    }

    for (x in 0 until width) {
        rinsum = 0
        ginsum = 0
        binsum = 0
        routsum = 0
        goutsum = 0
        boutsum = 0
        rsum = 0
        gsum = 0
        bsum = 0
        var yp = -radius * width
        for (i in -radius..radius) {
            yi = maxOf(0, yp) + x
            val sir = stack[i + radius]
            sir[0] = r[yi]
            sir[1] = g[yi]
            sir[2] = b[yi]
            rbs = r1 - Math.abs(i)
            rsum += r[yi] * rbs
            gsum += g[yi] * rbs
            bsum += b[yi] * rbs
            if (i > 0) {
                rinsum += sir[0]
                ginsum += sir[1]
                binsum += sir[2]
            } else {
                routsum += sir[0]
                goutsum += sir[1]
                boutsum += sir[2]
            }
            if (i < hm) {
                yp += width
            }
        }
        yi = x
        stackpointer = radius
        for (y in 0 until height) {
            pix[yi] = (0xff000000.toInt()) or (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]

            rsum -= routsum
            gsum -= goutsum
            bsum -= boutsum

            stackstart = stackpointer - radius + div
            val sir = stack[stackstart % div]

            routsum -= sir[0]
            goutsum -= sir[1]
            boutsum -= sir[2]

            if (x == 0) {
                vmin[y] = minOf(y + r1, hm) * width
            }
            val p = x + vmin[y]

            sir[0] = r[p]
            sir[1] = g[p]
            sir[2] = b[p]

            rinsum += sir[0]
            ginsum += sir[1]
            binsum += sir[2]

            rsum += rinsum
            gsum += ginsum
            bsum += binsum

            stackpointer = (stackpointer + 1) % div
            val sirNext = stack[stackpointer % div]

            routsum += sirNext[0]
            goutsum += sirNext[1]
            boutsum += sirNext[2]

            rinsum -= sirNext[0]
            ginsum -= sirNext[1]
            binsum -= sirNext[2]

            yi += width
        }
    }

    bitmap.setPixels(pix, 0, width, 0, 0, width, height)
    return bitmap
}

@Composable
fun rememberFadedPosterBitmap(
    imageUrl: String,
    context: Context = LocalContext.current
): ImageBitmap? {
    var blurredImageBitmap by remember(imageUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isBlank()) {
            blurredImageBitmap = null
            return@LaunchedEffect
        }
        withContext(Dispatchers.Default) {
            try {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .size(160, 160)
                    .allowHardware(false)
                    .build()
                val drawable = (loader.execute(request) as? SuccessResult)?.drawable
                val bitmap = (drawable as? BitmapDrawable)?.bitmap

                if (bitmap != null && !bitmap.isRecycled) {
                    val blurredBitmap = applyFastSoftwareBlur(bitmap, radius = 12)
                    blurredImageBitmap = blurredBitmap.asImageBitmap()
                } else {
                    blurredImageBitmap = null
                }
            } catch (e: Exception) {
                blurredImageBitmap = null
            }
        }
    }

    return blurredImageBitmap
}

/**
 * Fire TV Stick (Android 9/11 - API 28-30) uyumlu, Modifier.blur() veya RenderEffect KULLANMADAN
 * Coil ile küçültülmüş (downsample) Bitmap üzerinde yazılım tabanlı hafif blur ve
 * yalnızca nötr siyah/koyu füme yarı saydam dikey karartma katmanı (scrim) içeren soluk poster arka planı.
 */
@Composable
fun FadedPosterBackground(
    imageUrl: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFF0E0E10),
    content: @Composable () -> Unit = {}
) {
    val blurredImageBitmap = rememberFadedPosterBitmap(imageUrl = imageUrl)

    // Nötr siyah / koyu füme dikey karartma katmanı (renkli gradyan YOK):
    // üstte hafif şeffaf siyah (%45) -> aşağı indikçe uygulamanın orijinal koyu arka plan rengine (%100) erir
    val neutralScrimBrush = remember(backgroundColor) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Black.copy(alpha = 0.45f),
                0.40f to Color.Black.copy(alpha = 0.65f),
                0.75f to backgroundColor.copy(alpha = 0.90f),
                1.0f to backgroundColor
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        if (blurredImageBitmap != null) {
            Image(
                bitmap = blurredImageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.30f,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(neutralScrimBrush)
        )

        content()
    }
}

/**
 * Clean, lightweight high-contrast Compose badges for Smart Signs (Akıllı İşaretler).
 * Informational only, non-focusable for TV D-Pad safety.
 */
@androidx.compose.runtime.Composable
fun SmartSignBadge(
    sign: com.example.falcontv.data.model.SmartSign,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    compact: Boolean = false
) {
    val (borderColor, textColor, labelText) = when (sign) {
        com.example.falcontv.data.model.SmartSign.GENERAL -> Triple(androidx.compose.ui.graphics.Color(0xFF2ECC71), androidx.compose.ui.graphics.Color(0xFF2ECC71), "G")
        com.example.falcontv.data.model.SmartSign.AGE_6 -> Triple(androidx.compose.ui.graphics.Color(0xFF3498DB), androidx.compose.ui.graphics.Color(0xFF3498DB), "6+")
        com.example.falcontv.data.model.SmartSign.AGE_7 -> Triple(androidx.compose.ui.graphics.Color(0xFFF39C12), androidx.compose.ui.graphics.Color(0xFFF39C12), "7+")
        com.example.falcontv.data.model.SmartSign.AGE_10 -> Triple(androidx.compose.ui.graphics.Color(0xFFE67E22), androidx.compose.ui.graphics.Color(0xFFE67E22), "10+")
        com.example.falcontv.data.model.SmartSign.AGE_13 -> Triple(androidx.compose.ui.graphics.Color(0xFFE74C3C), androidx.compose.ui.graphics.Color(0xFFE74C3C), "13+")
        com.example.falcontv.data.model.SmartSign.AGE_16 -> Triple(androidx.compose.ui.graphics.Color(0xFFFF4757), androidx.compose.ui.graphics.Color(0xFFFF4757), "16+")
        com.example.falcontv.data.model.SmartSign.AGE_18 -> Triple(androidx.compose.ui.graphics.Color(0xFFC0392B), androidx.compose.ui.graphics.Color(0xFFC0392B), "18+")
        com.example.falcontv.data.model.SmartSign.VIOLENCE_FEAR -> Triple(androidx.compose.ui.graphics.Color(0xFFE74C3C), androidx.compose.ui.graphics.Color(0xFFFF6B6B), if (compact) "⚡ Şiddet" else "⚡ Şiddet / Korku")
        com.example.falcontv.data.model.SmartSign.NEGATIVE_EXAMPLE -> Triple(androidx.compose.ui.graphics.Color(0xFFF39C12), androidx.compose.ui.graphics.Color(0xFFFFC048), if (compact) "⚠️ Olumsuz" else "⚠️ Olumsuz Örnek")
        com.example.falcontv.data.model.SmartSign.SEXUAL_CONTENT -> Triple(androidx.compose.ui.graphics.Color(0xFF9B59B6), androidx.compose.ui.graphics.Color(0xFFD6A2E8), if (compact) "🔞 Cinsellik" else "🔞 Cinsellik")
    }

    Box(
        modifier = modifier
            .background(
                color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                width = 1.dp,
                color = borderColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 2.dp else 3.dp
            )
    ) {
        androidx.compose.material3.Text(
            text = labelText,
            color = textColor,
            fontSize = if (compact) 10.sp else 11.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            maxLines = 1
        )
    }
}

@androidx.compose.runtime.Composable
fun SmartSignBadgesRow(
    signs: List<com.example.falcontv.data.model.SmartSign>,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    compact: Boolean = false
) {
    if (signs.isEmpty()) return

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        signs.forEach { sign ->
            SmartSignBadge(sign = sign, compact = compact)
        }
    }
}


