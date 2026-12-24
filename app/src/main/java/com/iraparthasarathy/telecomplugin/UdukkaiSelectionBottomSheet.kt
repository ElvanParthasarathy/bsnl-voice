package com.iraparthasarathy.telecomplugin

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
 * Exact 1:1 port of Udukkai's `ElvanSelectionBottomSheet.kt` + `ElvanSheetItem.kt`:
 * - NO title header on mobile: just the `36.dp × 4.dp` drag handle → optional search pill → plain rows.
 * - NO pill background highlight around the selected item.
 * - NO idle circle / badge — only a plain monochrome `Check` icon (`20.dp`) fading in on the selected row.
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
    val sheetBg = if (isDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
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
            val topDragReserved = 48.dp
            val searchReserved = if (showSearch) 64.dp else 0.dp
            val maxListHeight = (maxHeight - topDragReserved - searchReserved - 48.dp).coerceIn(120.dp, 460.dp)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = sheetBg,
                    contentColor = colors.textPrimary,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, (sheetOffsetY.value + dragOffsetY).roundToInt()) }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .nestedScroll(downwardScrollConnection)
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp)
                    ) {
                        // Exact Udukkai drag handle (NO title header on mobile)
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

                        // Exact Udukkai ElvanSheetItem rows (plain row + monochrome Check only)
                        if (filteredItems.size <= 7 && !showSearch) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .draggable(
                                        state = draggableState,
                                        orientation = Orientation.Vertical,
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
                                    .heightIn(max = maxListHeight)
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
        val checkAlpha by animateFloatAsState(
            targetValue = if (isSelected) 1f else 0f,
            animationSpec = tween(150),
            label = "checkAlpha"
        )
        Spacer(Modifier.width(16.dp))
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (checkAlpha > 0f) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Check,
                    contentDescription = K.navilSelected.tr(),
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .size(20.dp)
                        .alpha(checkAlpha)
                )
            }
        }
    }
}
