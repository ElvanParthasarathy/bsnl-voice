package com.iraparthasarathy.telecomplugin

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.materialsymbols.MaterialSymbols as ComposeSymbols
import com.composables.icons.materialsymbols.rounded.Fast_forward
import com.composables.icons.materialsymbols.rounded.Fast_rewind
import com.composables.icons.materialsymbols.roundedfilled.Pause
import com.composables.icons.materialsymbols.roundedfilled.Play_arrow
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanCheckMark
import com.elvan.navil.ElvanConfirmSheet
import com.elvan.navil.ElvanFloatingAction
import com.elvan.navil.ElvanFloatingActionBar
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanPopupMenu
import com.elvan.navil.ElvanPopupMenuItem
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.elvan.navil.cssShadow
import com.elvan.navil.frostedGlass
import com.elvan.navil.navigationBarsPaddingIfMobile
import com.iraparthasarathy.sip.IraCallRecorder
import com.iraparthasarathy.sip.IraRecordingInfo
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal data class ParsedRecordingMeta(
    val title: String,
    val dateLabel: String,
    val sizeLabel: String,
    val formatLabel: String
)

internal fun parseRecordingMeta(info: IraRecordingInfo, fallbackFmt: SimpleDateFormat): ParsedRecordingMeta {
    val raw = info.displayName
    val format = when {
        raw.endsWith(".m4a", ignoreCase = true) -> "M4A"
        raw.endsWith(".wav", ignoreCase = true) -> "WAV"
        else -> raw.substringAfterLast('.', "").uppercase(Locale.US)
    }
    val base = raw.substringBeforeLast('.').removePrefix("Call recording ").trim()
    val stampRegex = Regex("""^(.*?)_(\d{6})_(\d{6})$""")
    val match = stampRegex.matchEntire(base)
    val cleanTitle = match?.groupValues?.get(1)?.trim()?.ifBlank { "Unknown" } ?: base.ifBlank { "Unknown" }
    val dateLabel = if (match != null) {
        try {
            val parsed = SimpleDateFormat("yyMMdd_HHmmss", Locale.US)
                .parse("${match.groupValues[2]}_${match.groupValues[3]}")
            if (parsed != null) fallbackFmt.format(parsed) else ""
        } catch (_: Exception) {
            ""
        }
    } else if (info.addedEpochSec > 0L) {
        fallbackFmt.format(Date(info.addedEpochSec * 1000L))
    } else ""
    val kb = (info.sizeBytes / 1024L).coerceAtLeast(1L)
    val sizeLabel = if (kb >= 1024L) {
        String.format(Locale.US, "%.1f MB", info.sizeBytes / (1024.0 * 1024.0))
    } else {
        "$kb KB"
    }
    return ParsedRecordingMeta(cleanTitle, dateLabel, sizeLabel, format)
}

internal fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", totalSec / 60L, totalSec % 60L)
}

/**
 * Dedicated Recorded Calls Library page (exact Udukkai patterns):
 * - Top Search bar opening the clean search overlay (bottom area reserved for the player).
 * - Long-press + slide drag-to-select (ported from Udukkai `DragSelect.kt`) with Select All / Deselect All
 *   and Udukkai `ElvanFloatingActionBar` (Share / Delete).
 * - Udukkai `ElvanPopupMenu` 3-dot dropdown menu on every card (`Play/Pause`, `Share`, `Delete`).
 * - YouTube-style swipe-down-to-close floating Audio Player (Media3 ExoPlayer) with larger Play/Pause button
 *   and no `×` button.
 */
class RecordingsLibraryActivity : BaseElvanSubActivity() {

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val ff = LocalAppFontFamily.current
        val player = rememberRecordingPlayerController(ctx)
        val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

        var recordings by remember { mutableStateOf(emptyList<IraRecordingInfo>()) }
        val selectedIds = remember { mutableStateListOf<String>() }
        val selectionMode = selectedIds.isNotEmpty()

        var searchOpen by remember { mutableStateOf(false) }
        var searchActive by remember { mutableStateOf(false) }
        var confirmDeleteTargets by remember { mutableStateOf<List<IraRecordingInfo>?>(null) }

        fun refresh() {
            recordings = IraCallRecorder.listRecordings(ctx)
            val live = recordings.map { it.id }.toSet()
            selectedIds.removeAll { it !in live }
        }

        fun shareOne(item: IraRecordingInfo) {
            try {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = item.mimeType
                    putExtra(Intent.EXTRA_STREAM, item.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(share, K.share.trStatic()))
            } catch (_: Exception) {
                ElvanSnackbar.show(K.noAudioPlayer.trStatic())
            }
        }

        fun shareMultiple(items: List<IraRecordingInfo>) {
            if (items.isEmpty()) return
            if (items.size == 1) {
                shareOne(items.first())
                return
            }
            try {
                val uris = ArrayList(items.map { it.uri })
                val share = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "audio/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(share, K.share.trStatic()))
            } catch (_: Exception) {
                ElvanSnackbar.show(K.noAudioPlayer.trStatic())
            }
        }

        LaunchedEffect(Unit) { refresh() }
        LaunchedEffect(player.errorMessage) {
            val err = player.errorMessage ?: return@LaunchedEffect
            ElvanSnackbar.show(K.playbackError.trStatic(err))
        }

        BackHandler(enabled = searchOpen || selectionMode) {
            when {
                searchOpen -> searchOpen = false
                selectionMode -> selectedIds.clear()
            }
        }

        val parsedList = remember(recordings) {
            recordings.map { it to parseRecordingMeta(it, fmt) }
        }
        val searchEntries = remember(parsedList) {
            parsedList.map { (info, meta) ->
                val sub = listOf(meta.dateLabel, meta.sizeLabel, meta.formatLabel).filter { it.isNotBlank() }.joinToString(" • ")
                FloatingSearchEntry(
                    titleTa = meta.title,
                    titleEn = meta.title,
                    groupTa = sub,
                    groupEn = sub,
                    icon = MaterialSymbols.Rounded.Mic,
                    keywords = listOf(info.displayName.lowercase(Locale.US), meta.formatLabel.lowercase(Locale.US), meta.dateLabel.lowercase(Locale.US))
                ) {
                    player.playOrToggle(info)
                }
            }
        }
        val totalMb = remember(recordings) {
            String.format(Locale.US, "%.1f MB", recordings.sumOf { it.sizeBytes } / (1024.0 * 1024.0))
        }
        val summary = if (recordings.isEmpty()) K.recordingsCount.tr(0) else K.recordingsSizeSummary.tr(recordings.size, totalMb)
        val allSelected = recordings.isNotEmpty() && selectedIds.size == recordings.size
        val activeItem = player.currentItem

        Box(Modifier.fillMaxSize()) {
            ElvanShell(
                scrollState = scrollState,
                title = if (selectionMode) K.selectedCount.tr(selectedIds.size) else K.recordedCallsTitle.tr(),
                showNavbar = false,
                onBack = {
                    if (selectionMode) selectedIds.clear() else onBack()
                },
                hasActions = !selectionMode && recordings.isNotEmpty(),
                actions = {
                    // Exact Udukkai top-bar search icon chrome opening FloatingSearchOverlay
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { searchOpen = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Search,
                            contentDescription = K.searchRecordings.tr(),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                hasFloatingBar = selectionMode || activeItem != null,
                floatingBar = {
                    AnimatedContent(
                        targetState = selectionMode,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "rec_bottom_bar_swap"
                    ) { isSelecting ->
                        if (isSelecting) {
                            val chosen = recordings.filter { it.id in selectedIds }
                            ElvanFloatingActionBar(
                                actions = listOf(
                                    ElvanFloatingAction(
                                        label = K.share.tr(),
                                        icon = MaterialSymbols.Rounded.Share,
                                        onClick = { shareMultiple(chosen) },
                                        enabled = chosen.isNotEmpty()
                                    ),
                                    ElvanFloatingAction(
                                        label = K.delete.tr(),
                                        icon = MaterialSymbols.Rounded.Delete,
                                        onClick = { confirmDeleteTargets = chosen },
                                        enabled = chosen.isNotEmpty(),
                                        isDestructive = true
                                    )
                                ),
                                colors = colors
                            )
                        } else if (activeItem != null && !searchOpen && !searchActive) {
                            val activeMeta = remember(activeItem) { parseRecordingMeta(activeItem, fmt) }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPaddingIfMobile()
                                    .padding(horizontal = Dimens.ContentPadding, vertical = Dimens.FloatingBarBottomGap)
                            ) {
                                SwipeDismissAudioPlayerBar(
                                    title = activeMeta.title,
                                    controller = player,
                                    colors = colors
                                )
                            }
                        }
                    }
                }
            ) {
                ElvanLazyColumn(
                    state = scrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .recordingDragSelect(
                            listState = scrollState,
                            isSelected = { id -> id in selectedIds },
                            onAdd = { id -> if (id !in selectedIds) selectedIds.add(id) },
                            onRemove = { id -> selectedIds.remove(id) }
                        ),
                    contentPadding = PaddingValues(
                        start = Dimens.ContentPadding,
                        end = Dimens.ContentPadding,
                        bottom = Dimens.SubpageContentPaddingBottom + (if (activeItem != null || selectionMode) 140.dp else 24.dp)
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "shell_top_spacer") {
                        Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                    }

                    // Select All strip when selecting (search moved to top-bar icon just like Udukkai)
                    if (selectionMode) {
                        item(key = "top_controls") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surface)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = K.selectedCount.tr(selectedIds.size),
                                    style = TextStyle(fontFamily = ff, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = if (allSelected) K.deselectAll.tr() else K.selectAll.tr(),
                                        style = TextStyle(fontFamily = ff, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = colors.link,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.iconBg)
                                            .clickable {
                                                if (allSelected) {
                                                    selectedIds.clear()
                                                } else {
                                                    selectedIds.clear()
                                                    selectedIds.addAll(recordings.map { it.id })
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "rec_summary") {
                        Text(
                            text = summary,
                            style = TextStyle(fontFamily = ff, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (parsedList.isEmpty()) {
                        item(key = "empty") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = colors.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = K.noRecordings.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 13.5.sp, lineHeight = 20.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp)
                                )
                            }
                        }
                    } else {
                        items(
                            items = parsedList,
                            key = { (info, _) -> "rec_${info.id}" }
                        ) { (info, meta) ->
                            val isCurrent = activeItem?.id == info.id
                            val isItemPlaying = isCurrent && player.isPlaying
                            val isSelected = info.id in selectedIds
                            RecordingLibraryCard(
                                meta = meta,
                                isCurrent = isCurrent,
                                isPlaying = isItemPlaying,
                                selectionMode = selectionMode,
                                isSelected = isSelected,
                                colors = colors,
                                onTap = {
                                    if (selectionMode) {
                                        if (isSelected) selectedIds.remove(info.id) else selectedIds.add(info.id)
                                    } else {
                                        player.playOrToggle(info)
                                    }
                                },
                                onPlayToggle = { player.playOrToggle(info) },
                                onShare = { shareOne(info) },
                                onDelete = { confirmDeleteTargets = listOf(info) }
                            )
                        }
                    }
                }
            }

            FloatingSearchOverlay(
                open = searchOpen,
                entries = searchEntries,
                colors = colors,
                recentScope = "recordings",
                placeholder = K.searchRecordings.tr(),
                emptyHint = K.searchRecordingsHint.tr(),
                noResultsText = K.noMatchingRecordings.tr(),
                onClose = { searchOpen = false },
                onActive = { searchActive = it }
            )
        }

        val targets = confirmDeleteTargets
        ElvanConfirmSheet(
            visible = targets != null,
            title = if (targets?.size == 1) K.confirmDeleteOne.tr() else K.confirmDeleteAll.tr(targets?.size ?: 0),
            message = if (targets?.size == 1) parseRecordingMeta(targets.first(), fmt).title else K.confirmDeleteAllMsg.tr(),
            confirmLabel = K.yes.tr(),
            cancelLabel = K.cancel.tr(),
            destructive = true,
            onConfirm = {
                val list = targets.orEmpty()
                confirmDeleteTargets = null
                var count = 0
                list.forEach { item ->
                    if (player.currentItem?.id == item.id) player.stopAndClear()
                    if (IraCallRecorder.deleteRecording(ctx, item)) count++
                }
                selectedIds.clear()
                ElvanSnackbar.show(
                    if (list.size == 1) {
                        if (count > 0) K.deleted.trStatic() else K.deleteFailed.trStatic()
                    } else {
                        K.deletedCountToast.trStatic(count)
                    }
                )
                refresh()
            },
            onDismissRequest = { confirmDeleteTargets = null },
            colors = colors
        )
    }
}

@Composable
private fun RecordingLibraryCard(
    meta: ParsedRecordingMeta,
    isCurrent: Boolean,
    isPlaying: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    colors: ShellColors,
    onTap: () -> Unit,
    onPlayToggle: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val ff = LocalAppFontFamily.current
    val rippleColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val sub = listOf(meta.dateLabel, meta.sizeLabel).filter { it.isNotBlank() }.joinToString(" • ")
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isSelected) colors.accentContainer else colors.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = rippleColor, bounded = true),
                onClick = onTap
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ElvanCheckMark(
                        selected = isSelected,
                        selectedTint = colors.accent,
                        idleTint = colors.textTertiary,
                        size = 24.dp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isCurrent) colors.accent else colors.iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) ComposeSymbols.RoundedFilled.Pause else ComposeSymbols.RoundedFilled.Play_arrow,
                        contentDescription = if (isPlaying) K.pause.tr() else K.play.tr(),
                        tint = if (isCurrent) (if (colors.isDark) Color.Black else Color.White) else colors.textPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = meta.title,
                        style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = if (isCurrent && !selectionMode) colors.link else colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (meta.formatLabel.isNotBlank()) {
                        Text(
                            text = meta.formatLabel,
                            style = TextStyle(fontFamily = ff, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = colors.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.iconBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = TextStyle(fontFamily = ff, fontSize = 12.5.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!selectionMode) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.MoreVert,
                        contentDescription = K.moreOptions.tr(),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    // Exact Udukkai corner-spring dropdown menu
                    ElvanPopupMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        colors = colors,
                        items = listOf(
                            ElvanPopupMenuItem(
                                title = if (isPlaying) K.pause.tr() else K.play.tr(),
                                icon = if (isPlaying) ComposeSymbols.RoundedFilled.Pause else ComposeSymbols.RoundedFilled.Play_arrow,
                                onClick = {
                                    menuOpen = false
                                    onPlayToggle()
                                }
                            ),
                            ElvanPopupMenuItem(
                                title = K.share.tr(),
                                icon = MaterialSymbols.Rounded.Share,
                                onClick = {
                                    menuOpen = false
                                    onShare()
                                }
                            ),
                            ElvanPopupMenuItem(
                                title = K.delete.tr(),
                                icon = MaterialSymbols.Rounded.Delete,
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                },
                                isDestructive = true
                            )
                        )
                    )
                }
            }
        }
    }
}

/**
 * YouTube-style swipe-down-to-close floating audio player (NO `×` button!):
 * - Subtle top pill drag handle signals vertical swipe-down gesture.
 * - Dragging down smoothly offsets and fades the card; releasing past threshold closes & stops playback.
 * - Large `48.dp` Play/Pause button with crisp Material vector icon.
 * - Clean Slider with NO Material 3 end-dot indicator.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeDismissAudioPlayerBar(
    title: String,
    controller: RecordingPlayerController,
    colors: ShellColors
) {
    val ff = LocalAppFontFamily.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 84.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    val dur = controller.durationMs.coerceAtLeast(1L)
    val pos = controller.positionMs.coerceIn(0L, dur)
    val speedLabel = when (controller.playbackSpeed) {
        1.5f -> "1.5x"
        2f -> "2x"
        else -> "1x"
    }

    val fadeAlpha = (1f - (offsetY.value / (dismissThresholdPx * 2.1f))).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .graphicsLayer { alpha = fadeAlpha }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (offsetY.value > dismissThresholdPx) {
                                offsetY.animateTo(dismissThresholdPx * 2.6f, tween(180))
                                controller.stopAndClear()
                                offsetY.snapTo(0f)
                            } else {
                                offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        scope.launch {
                            val next = (offsetY.value + dragAmount).coerceAtLeast(0f)
                            offsetY.snapTo(next)
                        }
                    }
                )
            }
            .cssShadow(color = Color.Black, alpha = 0.12f, blurRadius = 20.dp, offsetY = 6.dp)
            .frostedGlass(RoundedCornerShape(26.dp), colors, fallbackAlpha = 0.95f)
            .border(
                width = 0.5.dp,
                color = colors.floatingBorder.copy(alpha = if (colors.isDark) 0.16f else 0.6f),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        // Subtle YouTube-style drag pill indicator (swipe down to close)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.textSecondary.copy(alpha = 0.35f))
            )
        }

        // Row 1: Title + playback speed pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.iconBg)
                    .clickable { controller.cycleSpeed() }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = speedLabel,
                    style = TextStyle(fontFamily = ff, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Row 2: Seek slider with generous breathing room above & below (never hits Play/Pause!)
        val sliderColors = SliderDefaults.colors(
            thumbColor = colors.link,
            activeTrackColor = colors.link,
            inactiveTrackColor = colors.iconBg
        )
        Slider(
            value = pos.toFloat(),
            onValueChange = { controller.seekTo(it.toLong()) },
            valueRange = 0f..dur.toFloat(),
            colors = sliderColors,
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    colors = sliderColors,
                    drawStopIndicator = {}
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (controller.isBuffering) K.playbackLoading.tr() else formatDurationMs(pos),
                style = TextStyle(fontFamily = ff, fontSize = 11.5.sp),
                color = colors.textSecondary
            )
            Text(
                text = formatDurationMs(dur),
                style = TextStyle(fontFamily = ff, fontSize = 11.5.sp),
                color = colors.textSecondary
            )
        }

        Spacer(Modifier.height(8.dp))

        // Row 3: Centered playback controls with clean gaps (-10s, Play/Pause, +10s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.iconBg)
                    .clickable { controller.skipBy(-10_000L) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ComposeSymbols.Rounded.Fast_rewind,
                    contentDescription = K.skipBack10.tr(),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable { controller.toggleCurrent() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (controller.isPlaying) ComposeSymbols.RoundedFilled.Pause else ComposeSymbols.RoundedFilled.Play_arrow,
                    contentDescription = if (controller.isPlaying) K.pause.tr() else K.play.tr(),
                    tint = if (colors.isDark) Color.Black else Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.iconBg)
                    .clickable { controller.skipBy(10_000L) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ComposeSymbols.Rounded.Fast_forward,
                    contentDescription = K.skipForward10.tr(),
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
