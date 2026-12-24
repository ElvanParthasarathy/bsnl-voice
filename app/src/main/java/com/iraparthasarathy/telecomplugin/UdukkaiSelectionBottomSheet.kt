package com.iraparthasarathy.telecomplugin

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewParent
import android.view.Window
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.elvan.navil.ElvanSelectionItem
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.elvan.navil.ShellDefaults
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Mirrors Udukkai's `dialogBlurAvailable()` — enables frosted-glass sheet background
 * on Android 12+ when system cross-window blur is enabled.
 */
fun dialogBlurAvailable(context: Context): Boolean = try {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled
} catch (_: Exception) {
    false
}

/**
 * Mirrors Udukkai's `ConfigureDialogWindow` for edge-to-edge bottom sheets:
 * frosted blur behind (where supported), transparent system bars, display cutout coverage,
 * and cleared platform dim so Compose owns the animated 0.5f scrim.
 */
@Composable
fun ConfigureUdukkaiDialogWindow(
    isDark: Boolean,
    clearDim: Boolean = true
) {
    val view = LocalView.current

    fun findDialogWindow(): Window? {
        var current: ViewParent? = view.parent
        while (current != null) {
            if (current is DialogWindowProvider) return current.window
            current = current.parent
        }
        var ctx = view.context
        while (ctx is ContextWrapper) {
            if (ctx is Dialog) return ctx.window
            ctx = ctx.baseContext
        }
        return null
    }

    fun findActivity(): ComponentActivity? {
        var ctx = view.context
        while (ctx is ContextWrapper) {
            if (ctx is ComponentActivity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }

    @Suppress("DEPRECATION")
    fun applySystemBars(window: Window) {
        val decorView = window.decorView
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        decorView.setPadding(0, 0, 0, 0)
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && window.windowManager.isCrossWindowBlurEnabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = 48 }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
        if (clearDim) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        val insetsController = WindowCompat.getInsetsController(window, decorView)
        insetsController.isAppearanceLightNavigationBars = !isDark
        insetsController.isAppearanceLightStatusBars = !isDark
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.let { controller ->
                val appearance = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                if (!isDark) {
                    controller.setSystemBarsAppearance(appearance, appearance)
                } else {
                    controller.setSystemBarsAppearance(0, appearance)
                }
            }
        }
        var flags = decorView.systemUiVisibility
        flags = if (!isDark) {
            flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else {
            flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv() and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        }
        decorView.systemUiVisibility = flags
    }

    SideEffect {
        findDialogWindow()?.let { applySystemBars(it) }
    }

    DisposableEffect(isDark) {
        findDialogWindow()?.let { applySystemBars(it) }
        view.post { findDialogWindow()?.let { applySystemBars(it) } }
        val activity = findActivity()
        onDispose {
            activity?.let { act ->
                act.enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                )
            }
        }
    }
}

/**
 * Exact 1:1 port of Udukkai's `ElvanBottomSheetFrame.kt` — used by `WhatsNewSheet` and
 * reusable for any modal sheet content. Uses `colors.surface` (#111111 dark / #FFFFFF light)
 * with frosted-glass alpha (`0.88f` blur / `0.95f` solid), rounded `28.dp` top corners,
 * landscape `340.dp` side sheet, downward-only drag handle, and `460.dp` max body height.
 */
@Composable
fun ElvanBottomSheetFrame(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ShellColors,
    content: @Composable ColumnScope.(maxBodyHeight: Dp) -> Unit
) {
    val isDark = colors.isDark
    val context = LocalContext.current
    val glass = remember(context) { dialogBlurAvailable(context) }
    val sheetBg = colors.surface.copy(alpha = if (glass) 0.88f else 0.95f)

    val coroutineScope = rememberCoroutineScope()
    val offscreenPx = with(LocalDensity.current) { 1000.dp.toPx() }
    val sheetOffsetY = remember { Animatable(offscreenPx) }
    var isClosing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        sheetOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = tween(300, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f))
        )
    }

    fun dismissSheet() {
        if (isClosing) return
        isClosing = true
        coroutineScope.launch {
            sheetOffsetY.snapTo(sheetOffsetY.value + dragOffsetY)
            dragOffsetY = 0f
            sheetOffsetY.animateTo(
                targetValue = offscreenPx,
                animationSpec = tween(240, easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f))
            )
            onDismissRequest()
        }
    }

    val draggableState = rememberDraggableState { delta ->
        dragOffsetY = (dragOffsetY + delta).coerceAtLeast(0f)
    }

    fun snapBack() {
        if (dragOffsetY <= 0f) return
        coroutineScope.launch {
            Animatable(dragOffsetY).animateTo(
                targetValue = 0f,
                animationSpec = tween(160, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
            ) { dragOffsetY = value }
        }
    }

    Dialog(
        onDismissRequest = { dismissSheet() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureUdukkaiDialogWindow(isDark = isDark, clearDim = true)

        val scrimAlpha by animateFloatAsState(
            targetValue = if (!isClosing) 0.5f else 0f,
            animationSpec = tween(durationMillis = if (!isClosing) 300 else 240),
            label = "sheetFrameScrim"
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { dismissSheet() }
        ) {
            val maxBodyHeight = (maxHeight - 48.dp - 24.dp).coerceIn(120.dp, 460.dp)
            val side = maxWidth > maxHeight

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = if (side) Alignment.CenterEnd else Alignment.BottomCenter
            ) {
                Surface(
                    shape = if (side) RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                    else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = sheetBg,
                    contentColor = colors.textPrimary,
                    shadowElevation = 16.dp,
                    modifier = (if (side) {
                        modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .offset { IntOffset((sheetOffsetY.value + dragOffsetY).roundToInt(), 0) }
                    } else {
                        modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth()
                            .offset { IntOffset(0, (sheetOffsetY.value + dragOffsetY).roundToInt()) }
                    })
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (side) Modifier.fillMaxHeight().padding(top = 8.dp) else Modifier)
                            .navigationBarsPadding()
                            .padding(bottom = if (side) 8.dp else 16.dp)
                    ) {
                        if (side) {
                            Spacer(Modifier.height(16.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .draggable(
                                        state = draggableState,
                                        orientation = Orientation.Vertical,
                                        onDragStopped = { velocity ->
                                            if (dragOffsetY > 100f || velocity > 800f) {
                                                dismissSheet()
                                            } else {
                                                snapBack()
                                            }
                                        }
                                    )
                                    .padding(top = 16.dp, bottom = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (isDark) Color.White.copy(alpha = 0.25f)
                                            else Color.Black.copy(alpha = 0.2f)
                                        )
                                )
                            }
                        }
                        content(maxBodyHeight)
                    }
                }
            }
        }
    }
}

/**
 * Exact 1:1 port of Udukkai's `ElvanSelectionBottomSheet.kt`:
 * - Uses `colors.surface.copy(alpha = if (glass) 0.88f else 0.95f)` + `ConfigureUdukkaiDialogWindow`
 *   (frosted blur on Android 12+, `#111111` dark / `#FFFFFF` light surface — matches Udukkai 1:1).
 * - NO title header on mobile: just the `36.dp × 4.dp` drag handle → optional search pill → plain rows.
 * - NO pill background highlight around the selected item.
 * - Animated circular tick (`ElvanCheckMark` style: empty ring → filled `CheckCircleFill` with pop).
 * - Plain typography: `16.sp`, `FontWeight.Normal`, `colors.textPrimary.copy(alpha = 0.8f)`.
 * - Rock-solid downward-only drag-to-dismiss with zero upward bounce / zero detach.
 */
@Composable
fun <T> UdukkaiSelectionBottomSheet(
    visible: Boolean,
    title: String,
    items: List<ElvanSelectionItem<T>>,
    selected: T?,
    onSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    colors: ShellColors,
    showSearch: Boolean = false,
    emptyMessage: String? = null
) {
    if (!visible) return

    val isDark = colors.isDark
    val context = LocalContext.current
    val glass = remember(context) { dialogBlurAvailable(context) }
    val sheetBg = colors.surface.copy(alpha = if (glass) 0.88f else 0.95f)
    val ff = LocalAppFontFamily.current

    var searchQuery by remember { mutableStateOf("") }
    val filteredItems = remember(items, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) items else items.filter { it.label.lowercase().contains(q) }
    }

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val initialSheetOffsetPx = with(density) { 1000.dp.toPx() }
    val sheetOffsetY = remember { Animatable(initialSheetOffsetPx) }
    var isClosing by remember { mutableStateOf(false) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val isKeyboardOpen = imeBottomPx > 0

    LaunchedEffect(Unit) {
        sheetOffsetY.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = 300,
                easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
            )
        )
    }

    fun dismissSheet(afterDismiss: (() -> Unit)? = null) {
        if (isClosing) return
        keyboardController?.hide()
        focusManager.clearFocus()
        isClosing = true
        coroutineScope.launch {
            val currentTotal = sheetOffsetY.value + dragOffsetY
            sheetOffsetY.snapTo(currentTotal)
            dragOffsetY = 0f
            sheetOffsetY.animateTo(
                targetValue = initialSheetOffsetPx,
                animationSpec = tween(
                    durationMillis = 240,
                    easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
                )
            )
            afterDismiss?.invoke()
            onDismissRequest()
        }
    }

    val listState = rememberLazyListState()

    val draggableState = rememberDraggableState { delta ->
        if (delta > 5f && isKeyboardOpen) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
        dragOffsetY = (dragOffsetY + delta).coerceAtLeast(0f)
    }

    fun snapBackDrag() {
        if (dragOffsetY > 0f) {
            coroutineScope.launch {
                Animatable(dragOffsetY).animateTo(
                    targetValue = 0f,
                    animationSpec = tween(160, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
                ) { dragOffsetY = value }
            }
        }
    }

    val downwardScrollConnection = remember(isKeyboardOpen) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -10f && isKeyboardOpen) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
                if (available.y < 0f && dragOffsetY > 0f) {
                    val consumed = available.y.coerceAtLeast(-dragOffsetY)
                    dragOffsetY += consumed
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val isAtTop = !listState.canScrollBackward
                if (available.y > 0f && isAtTop && source == NestedScrollSource.UserInput) {
                    dragOffsetY += available.y * 0.7f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY > 140f || (dragOffsetY > 70f && available.y > 1000f)) {
                    dismissSheet()
                    return available
                } else if (dragOffsetY > 0f) {
                    snapBackDrag()
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Dialog(
        onDismissRequest = { dismissSheet() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureUdukkaiDialogWindow(isDark = isDark, clearDim = true)

        val scrimAlpha by animateFloatAsState(
            targetValue = if (!isClosing) 0.5f else 0f,
            animationSpec = tween(durationMillis = if (!isClosing) 300 else 240),
            label = "sheetScrimAlpha"
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { dismissSheet() }
        ) {
            val isLandscape = maxWidth > maxHeight
            val topDragReserved = 48.dp
            val searchReserved = if (showSearch) 64.dp else 0.dp
            val maxListHeight = (maxHeight - topDragReserved - searchReserved - 24.dp).coerceIn(120.dp, 460.dp)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter
            ) {
                Surface(
                    shape = if (isLandscape) RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                    else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = sheetBg,
                    contentColor = colors.textPrimary,
                    shadowElevation = 16.dp,
                    modifier = (if (isLandscape) {
                        Modifier
                            .width(340.dp)
                            .fillMaxHeight()
                            .offset { IntOffset((sheetOffsetY.value + dragOffsetY).roundToInt(), 0) }
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(0, (sheetOffsetY.value + dragOffsetY).roundToInt()) }
                    })
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.nestedScroll(downwardScrollConnection))
                            .then(if (isLandscape) Modifier.padding(bottom = 8.dp) else Modifier.navigationBarsPadding().padding(bottom = 16.dp))
                    ) {
                        // Exact Udukkai drag handle (NO title header on mobile)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .draggable(
                                    state = draggableState,
                                    orientation = Orientation.Vertical,
                                    enabled = !isLandscape,
                                    onDragStopped = { velocity ->
                                        if (dragOffsetY > 100f || velocity > 800f) {
                                            dismissSheet()
                                        } else {
                                            snapBackDrag()
                                        }
                                    }
                                )
                                .padding(top = 16.dp, bottom = if (showSearch) 18.dp else 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isDark) Color.White.copy(alpha = 0.25f)
                                        else Color.Black.copy(alpha = 0.2f)
                                    )
                            )
                        }

                        // Optional search pill (matches Udukkai ElvanSheetSearch)
                        if (showSearch) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.iconBg)
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Rounded.Search,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = K.searchWord.tr(),
                                            style = TextStyle(fontFamily = ff, fontSize = 14.sp),
                                            color = colors.textSecondary.copy(alpha = 0.65f)
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(fontFamily = ff, fontSize = 14.sp, color = colors.textPrimary),
                                        cursorBrush = SolidColor(colors.textPrimary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .clickable { searchQuery = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbols.Rounded.Close,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        } else {
                            Spacer(Modifier.height(6.dp))
                        }

                        // Plain rows + circular tick (NO pill highlight box)
                        if (filteredItems.size <= 7 && !showSearch) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (isLandscape) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier)
                                    .draggable(
                                        state = draggableState,
                                        orientation = Orientation.Vertical,
                                        enabled = !isLandscape,
                                        onDragStopped = { velocity ->
                                            if (dragOffsetY > 100f || velocity > 800f) {
                                                dismissSheet()
                                            } else {
                                                snapBackDrag()
                                            }
                                        }
                                    )
                            ) {
                                filteredItems.forEach { item ->
                                    ElvanPlainSheetItem(
                                        title = item.label,
                                        isSelected = item.value == selected,
                                        colors = colors,
                                        onTap = { dismissSheet(afterDismiss = { onSelected(item.value) }) }
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (isLandscape) Modifier.weight(1f) else Modifier.heightIn(max = maxListHeight))
                            ) {
                                if (filteredItems.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 36.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emptyMessage ?: K.noSearchResults.tr(),
                                            style = TextStyle(fontFamily = ff, fontSize = 14.sp),
                                            color = colors.textSecondary.copy(alpha = 0.6f)
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(filteredItems) { item ->
                                            ElvanPlainSheetItem(
                                                title = item.label,
                                                isSelected = item.value == selected,
                                                colors = colors,
                                                onTap = { dismissSheet(afterDismiss = { onSelected(item.value) }) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ElvanPlainSheetItem(
    title: String,
    isSelected: Boolean,
    colors: ShellColors,
    onTap: () -> Unit
) {
    val ff = LocalAppFontFamily.current
    val isDark = colors.isDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ShellDefaults.ripple(colors, bounded = true),
                onClick = onTap
            )
            .padding(horizontal = 32.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = ff,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            ),
            color = colors.textPrimary.copy(alpha = 0.8f),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(16.dp))
        SheetCircularCheckMark(
            selected = isSelected,
            selectedTint = colors.modeAccent,
            idleTint = if (isDark) Color.White.copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.32f),
            size = 22.dp
        )
    }
}

/**
 * Exact 1:1 port of `ElvanNavilUI`'s `ElvanCheckMark`:
 * smooth ring-to-filled-circle-tick transition with spring pop.
 */
@Composable
private fun SheetCircularCheckMark(
    selected: Boolean,
    selectedTint: Color,
    idleTint: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val on by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(460, easing = CubicBezierEasing(0.34f, 1.35f, 0.64f, 1f)),
        label = "sheetCheckMark"
    )
    val tint = lerp(idleTint, selectedTint, on)
    Box(modifier.size(size)) {
        Icon(
            imageVector = MaterialSymbols.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - on }
        )
        Icon(
            imageVector = MaterialSymbols.Rounded.CheckCircleFill,
            contentDescription = if (selected) K.navilSelected.tr() else null,
            tint = tint,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = on
                    val pop = 0.6f + 0.4f * on
                    scaleX = pop
                    scaleY = pop
                }
        )
    }
}
