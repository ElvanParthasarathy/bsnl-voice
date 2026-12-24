package com.iraparthasarathy.telecomplugin

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.elvan.navil.rememberHaptics
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Direct port of Udukkai's `DragSelect.kt` (Samsung My Files / Google Photos range multi-select):
 * Hold any row keyed `"rec_<id>"` and slide without lifting to select/deselect a continuous range,
 * with automatic smooth edge scrolling near the top and bottom of the list.
 */
@Composable
fun Modifier.recordingDragSelect(
    listState: LazyListState,
    isSelected: (String) -> Boolean,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit
): Modifier {
    val selected by rememberUpdatedState(isSelected)
    val add by rememberUpdatedState(onAdd)
    val remove by rememberUpdatedState(onRemove)
    val haptics = rememberHaptics()
    return pointerInput(listState) {
        val edgeLimit = 96.dp.toPx()
        val maxSpeed = 1800.dp.toPx()
        coroutineScope {
            val scope = this
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val movedOrLifted = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                        if (!change.pressed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            return@withTimeoutOrNull true
                        }
                    }
                    @Suppress("UNREACHABLE_CODE") false
                }
                if (movedOrLifted == true) return@awaitEachGesture

                val idsByIndex = HashMap<Int, String>()
                var fingerY = down.position.y

                fun noteRows() {
                    listState.layoutInfo.visibleItemsInfo.forEach { info ->
                        val k = info.key.toString()
                        if (k.startsWith("rec_")) {
                            idsByIndex[info.index] = k.removePrefix("rec_")
                        }
                    }
                }

                fun rowAtFinger(): LazyListItemInfo? {
                    val layout = listState.layoutInfo
                    val items = layout.visibleItemsInfo
                    val listY = fingerY + layout.viewportStartOffset
                    val first = items.firstOrNull() ?: return null
                    val last = items.last()
                    return items.firstOrNull { listY >= it.offset && listY < it.offset + it.size }
                        ?: if (listY < first.offset) first else if (listY >= last.offset + last.size) last else null
                }

                noteRows()
                val startRow = rowAtFinger() ?: return@awaitEachGesture
                if (!idsByIndex.containsKey(startRow.index)) return@awaitEachGesture

                var applied = emptySet<String>()
                fun pick() {
                    noteRows()
                    val row = rowAtFinger() ?: return
                    val lo = minOf(startRow.index, row.index)
                    val hi = maxOf(startRow.index, row.index)
                    val range = LinkedHashSet<String>()
                    for (idx in lo..hi) {
                        idsByIndex[idx]?.let { range.add(it) }
                    }
                    if (range == applied) return
                    if (applied.isNotEmpty()) haptics.tick()
                    (range - applied).forEach { add(it) }
                    (applied - range).filter(selected).forEach { remove(it) }
                    applied = range
                }

                pick()
                val autoScroll = scope.launch {
                    var previousFrame = withFrameNanos { it }
                    while (true) {
                        val frame = withFrameNanos { it }
                        val seconds = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.032f)
                        previousFrame = frame
                        val info = listState.layoutInfo
                        val top = 0f
                        val bottom = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                        val edge = minOf(edgeLimit, (bottom - top) / 3f).coerceAtLeast(1f)
                        val proximity = when {
                            fingerY < top + edge -> -((top + edge - fingerY) / edge).coerceIn(0f, 1f)
                            fingerY > bottom - edge -> ((fingerY - bottom + edge) / edge).coerceIn(0f, 1f)
                            else -> 0f
                        }
                        val step = proximity * kotlin.math.abs(proximity) * maxSpeed * seconds
                        if (step != 0f) {
                            listState.scrollBy(step)
                            pick()
                        }
                    }
                }
                try {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial)
                            .changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                        fingerY = change.position.y
                        pick()
                    }
                } finally {
                    autoScroll.cancel()
                }
            }
        }
    }
}
