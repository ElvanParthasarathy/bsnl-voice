package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.AppLang
import com.iraparthasarathy.telecomplugin.localization.AppLangStore
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanShell
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanLandscapeChromeHandled
import com.elvan.navil.LocalElvanShellController
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.LocalGlobalHeaderExpanded
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.SearchCloseCircle
import com.elvan.navil.ShellColors
import com.elvan.navil.cssShadow
import com.elvan.navil.frostedGlass
import com.elvan.navil.getImeBottomPadding
import com.elvan.navil.isDesktopWindow
import com.elvan.navil.navigationBarsPaddingIfMobile
import com.elvan.navil.rememberVoiceInput
import kotlinx.coroutines.delay

/** One searchable setting entry (exact Udukkai SettingsSearch pattern). */
data class FloatingSearchEntry(
    val titleTa: String,
    val titleEn: String,
    val groupTa: String,
    val groupEn: String,
    val icon: ImageVector,
    val keywords: List<String> = emptyList(),
    val action: () -> Unit
) {
    val title: String get() = when (AppLangStore.resolved) {
        AppLang.TAMIL -> titleTa
        AppLang.TAMIL_LATIN -> com.iraparthasarathy.telecomplugin.localization.NavilMozhimaatri.transliterate(titleTa)
        else -> titleEn
    }
    val group: String get() = when (AppLangStore.resolved) {
        AppLang.TAMIL -> groupTa
        AppLang.TAMIL_LATIN -> com.iraparthasarathy.telecomplugin.localization.NavilMozhimaatri.transliterate(groupTa)
        else -> groupEn
    }
}

private val DELIM_TABLE = BooleanArray(128).also { t ->
    " \t\n\u000B\u000C\r-_./\\#@,;:|()[]{}+*\"'`~^=<>!%&?\$".forEach { t[it.code] = true }
}

private fun stripDelimiters(text: String): String {
    val out = StringBuilder(text.length)
    for (c in text) {
        val delim = if (c.code < 128) DELIM_TABLE[c.code] else (c == '\u2014' || c == '\u2013')
        if (!delim) out.append(c)
    }
    return out.toString().lowercase()
}

private fun matchesSingle(target: String, word: String): Boolean {
    if (target.contains(word, ignoreCase = true)) return true
    val qStripped = stripDelimiters(word)
    return qStripped.isNotEmpty() && stripDelimiters(target).contains(qStripped)
}

fun searchEntries(entries: List<FloatingSearchEntry>, query: String): List<FloatingSearchEntry> {
    val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    fun titles(e: FloatingSearchEntry) = listOf(e.titleTa.lowercase(), e.titleEn.lowercase())
    fun hay(e: FloatingSearchEntry) = titles(e) + listOf(e.groupTa.lowercase(), e.groupEn.lowercase()) + e.keywords
    return entries
        .filter { e -> hay(e).let { h -> words.all { w -> h.any { matchesSingle(it, w) } } } }
        .sortedBy { e ->
            when {
                titles(e).any { t -> words.all { t.contains(it) } } -> 0
                e.keywords.firstOrNull()?.lowercase() == words.joinToString(" ") -> 1
                hay(e).let { h -> words.all { w -> h.any { it.contains(w) } } } -> 2
                else -> 3
            }
        }
}

/** Recent searches persisted locally on the phone only (exact Udukkai RecentSettingSearches). */
object RecentSettingSearches {
    private const val PREFS = "ira_telecom_plugin_prefs"
    private const val MAX = 8

    private fun key(scope: String): String =
        if (scope == "settings") "settings_recent_searches" else "recent_searches_$scope"

    fun all(context: Context, scope: String = "settings"): List<String> =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(scope), "")
            .orEmpty()
            .split('\n')
            .filter { it.isNotBlank() }

    fun add(context: Context, query: String, scope: String = "settings") {
        val q = query.trim()
        if (q.isEmpty()) return
        save(context, scope, listOf(q) + all(context, scope).filterNot { it.equals(q, ignoreCase = true) })
    }

    fun remove(context: Context, query: String, scope: String = "settings"): List<String> {
        val updated = all(context, scope).filterNot { it == query }
        save(context, scope, updated)
        return updated
    }

    fun clear(context: Context, scope: String = "settings") = save(context, scope, emptyList())

    private fun save(context: Context, scope: String, list: List<String>) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key(scope), list.take(MAX).joinToString("\n"))
            .apply()
    }
}

/** Exact Udukkai floating search pill dimensions. */
private val PILL_CLOSED_HEIGHT = 52.dp
private val PILL_OPEN_HEIGHT = 52.dp
private val PILL_CLOSED_WIDTH = 216.dp
private val PILL_OPEN_MARGIN = 16.dp

@Composable
private fun Modifier.floatingPill(colors: ShellColors, height: Dp = PILL_CLOSED_HEIGHT): Modifier = this
    .height(height)
    .cssShadow(color = Color.Black, alpha = 0.05f, blurRadius = 16.dp, offsetY = 4.dp)
    .frostedGlass(CircleShape, colors, fallbackAlpha = 0.88f)
    .border(
        width = 0.5.dp,
        color = colors.floatingBorder.copy(alpha = if (colors.isDark) 0.15f else 0.6f),
        shape = CircleShape
    )

/**
 * Floating bottom search pill — exact 1:1 port of Udukkai's SettingsSearchPill.
 */
@Composable
fun FloatingSearchPill(
    colors: ShellColors,
    onVoice: ((String) -> Unit)? = null,
    hidden: Boolean = false,
    placeholder: String? = null,
    onClick: () -> Unit
) {
    val ff = LocalAppFontFamily.current
    val voice = rememberVoiceInput { onVoice?.invoke(it) }
    val pillAlpha by animateFloatAsState(
        targetValue = if (hidden) 0f else 1f,
        animationSpec = tween(if (hidden) 140 else 220),
        label = "settingsPillAlpha"
    )
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .navigationBarsPaddingIfMobile()
            .padding(bottom = Dimens.FloatingBarBottomGap),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .graphicsLayer { alpha = pillAlpha }
                .width(PILL_CLOSED_WIDTH.coerceAtMost(maxWidth - PILL_OPEN_MARGIN * 2))
                .floatingPill(colors, height = PILL_CLOSED_HEIGHT)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = placeholder ?: K.searchWord.tr(),
                style = TextStyle(
                    fontFamily = ff,
                    fontSize = 15.5.sp,
                    color = colors.textSecondary.copy(alpha = 0.6f)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f)
            )
            if (onVoice != null && voice != null) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { voice() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Mic,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full-screen expanding floating search overlay — exact 1:1 port of Udukkai's SettingsSearchOverlay.
 */
@Composable
fun FloatingSearchOverlay(
    open: Boolean,
    entries: List<FloatingSearchEntry>,
    colors: ShellColors,
    onClose: () -> Unit,
    initialQuery: String = "",
    recentScope: String = "settings",
    placeholder: String? = null,
    emptyHint: String? = null,
    noResultsText: String? = null,
    onActive: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    var recents by remember(recentScope) { mutableStateOf(RecentSettingSearches.all(ctx, recentScope)) }
    val progress = remember { Animatable(0f) }
    var query by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val openNow by rememberUpdatedState(open)

    LaunchedEffect(open, recentScope) {
        if (open) {
            query = initialQuery
            recents = RecentSettingSearches.all(ctx, recentScope)
        } else {
            focusManager.clearFocus()
        }
        val desktop = isDesktopWindow
        if (open && progress.value == 0f && !desktop) delay(140)
        progress.animateTo(
            targetValue = if (open) 1f else 0f,
            animationSpec = tween(
                durationMillis = if (desktop) (if (open) 160 else 120) else if (open) 320 else 260,
                easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
            )
        )
    }

    val active by remember { derivedStateOf { openNow || progress.value > 0f } }
    SideEffect { onActive(active) }
    if (!active) return

    val found = remember(query, entries) { searchEntries(entries, query) }
    val imeBottom = getImeBottomPadding()
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = maxOf(imeBottom, navInset)

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .drawBehind { drawRect(colors.background.copy(alpha = progress.value)) }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Final)
                }
            }
    ) {
        val landscape = maxWidth > maxHeight
        val fieldPane = maxWidth * 0.36f
        val risePx = with(LocalDensity.current) { 28.dp.toPx() }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    alpha = p
                    translationY = risePx * (1f - p)
                }
        ) {
            FloatingSearchPage(
                query = query,
                onQuery = { query = it },
                recents = recents,
                onRecents = { recents = it },
                results = found,
                colors = colors,
                emptyHint = emptyHint,
                noResultsText = noResultsText,
                onOpenEntry = { entry ->
                    RecentSettingSearches.add(ctx, query, recentScope)
                    focusManager.clearFocus()
                    onClose()
                    entry.action()
                },
                onClose = onClose,
                clearRecents = { RecentSettingSearches.clear(ctx, recentScope) },
                removeRecent = { RecentSettingSearches.remove(ctx, it, recentScope) },
                sideways = landscape,
                paneStart = fieldPane
            )
        }

        val bg = colors.background
        if (!landscape) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = progress.value }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(72.dp + 56.dp + 16.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.3f to bg.copy(alpha = 0.16f),
                                0.65f to bg.copy(alpha = 0.55f),
                                1f to bg
                            )
                        )
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(bottomInset)
                        .background(bg)
                )
            }
        }

        val openWidth = (maxWidth - PILL_OPEN_MARGIN * 2 - 62.dp)
            .coerceAtMost(if (landscape) fieldPane - PILL_OPEN_MARGIN * 2 else maxWidth)
            .let { if (landscape) fieldPane - PILL_OPEN_MARGIN * 2 else it }
        val closedWidth = minOf(284.dp, openWidth * 0.8f)

        SearchFieldRow(
            colors = colors,
            open = open,
            query = query,
            onQuery = { query = it },
            onSearch = {
                RecentSettingSearches.add(ctx, query, recentScope)
                keyboard?.hide()
                focusManager.clearFocus()
            },
            placeholder = placeholder,
            closedWidth = closedWidth,
            openWidth = openWidth,
            progress = { progress.value },
            landscape = landscape,
            bottomInset = bottomInset,
            onClose = onClose
        )
    }
}

@Composable
private fun BoxScope.SearchFieldRow(
    colors: ShellColors,
    open: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    placeholder: String? = null,
    closedWidth: Dp,
    openWidth: Dp,
    progress: () -> Float,
    landscape: Boolean,
    bottomInset: Dp,
    onClose: () -> Unit
) {
    val place = if (landscape) {
        Modifier
            .align(Alignment.TopStart)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
            .padding(top = 8.dp, start = PILL_OPEN_MARGIN)
    } else {
        Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomInset + Dimens.FloatingBarBottomGap)
    }

    Box(place.width(if (landscape) openWidth else openWidth + 62.dp).height(PILL_OPEN_HEIGHT)) {
        Box(Modifier.width(openWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
            FloatingSearchField(
                colors = colors,
                open = open,
                query = query,
                onQuery = onQuery,
                onSearch = onSearch,
                placeholder = placeholder,
                height = PILL_OPEN_HEIGHT,
                onEscape = onClose,
                modifier = Modifier
                    .graphicsLayer { alpha = progress() }
                    .layout { measurable, constraints ->
                        val p = progress()
                        val w = (closedWidth.toPx() + (openWidth.toPx() - closedWidth.toPx()) * p).toInt()
                        val placeable = measurable.measure(
                            Constraints(minWidth = w, maxWidth = w, minHeight = 0, maxHeight = constraints.maxHeight)
                        )
                        layout(w, placeable.height) { placeable.place(0, 0) }
                    }
            )
        }
        if (!landscape) {
            SearchCloseCircle(
                colors = colors,
                onClose = onClose,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .graphicsLayer { alpha = progress() }
            )
        }
    }
}

@Composable
private fun FloatingSearchField(
    colors: ShellColors,
    open: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    placeholder: String? = null,
    height: Dp,
    modifier: Modifier,
    onEscape: (() -> Unit)? = null
) {
    val ff = LocalAppFontFamily.current
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(open) {
        if (open) {
            val desktop = isDesktopWindow
            delay(if (desktop) 16 else 260)
            repeat(if (desktop) 20 else 1) {
                if (runCatching { focus.requestFocus() }.isSuccess) return@LaunchedEffect
                delay(30)
            }
        } else {
            focusManager.clearFocus()
        }
    }

    val voice = rememberVoiceInput { onQuery(it) }
    Row(
        modifier
            .floatingPill(colors, height = height)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Search,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder ?: K.searchWord.tr(),
                    style = TextStyle(
                        fontFamily = ff,
                        fontSize = 15.5.sp,
                        color = colors.textSecondary.copy(alpha = 0.6f)
                    )
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(fontFamily = ff, fontSize = 15.5.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    .onPreviewKeyEvent { e ->
                        if (e.key == Key.Escape && e.type == KeyEventType.KeyDown) {
                            onEscape?.invoke()
                            true
                        } else {
                            false
                        }
                    }
            )
        }
        if (voice != null) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { voice() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Mic,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FloatingSearchPage(
    query: String,
    onQuery: (String) -> Unit,
    recents: List<String>,
    onRecents: (List<String>) -> Unit,
    results: List<FloatingSearchEntry>,
    colors: ShellColors,
    emptyHint: String? = null,
    noResultsText: String? = null,
    onOpenEntry: (FloatingSearchEntry) -> Unit,
    onClose: () -> Unit,
    clearRecents: () -> Unit,
    removeRecent: (String) -> List<String>,
    sideways: Boolean = false,
    paneStart: Dp = 0.dp
) {
    val ff = LocalAppFontFamily.current
    val scrollState = rememberLazyListState()
    val headerExpanded = remember { mutableStateOf(false) }

    CompositionLocalProvider(
        LocalGlobalHeaderExpanded provides headerExpanded,
        LocalElvanLandscapeChromeHandled provides false
    ) {
        ElvanShell(
            scrollState = scrollState,
            title = K.searchWord.tr(),
            showNavbar = false,
            onBack = onClose,
            collapsedOnly = sideways,
            easyPull = true,
            hasFloatingBar = true
        ) {
            val shell = LocalElvanShellController.current
            val imeOpen = getImeBottomPadding() > 0.dp
            LaunchedEffect(imeOpen) {
                if (imeOpen && !sideways) shell.collapseHeader()
            }
            val listFocus = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            val dismissOnSwipe = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (source == NestedScrollSource.UserInput && available.y > 1f) {
                            keyboard?.hide()
                            listFocus.clearFocus()
                        }
                        return Offset.Zero
                    }
                }
            }
            val topGap = if (sideways) {
                WindowInsets.safeDrawing.asPaddingValues().calculateTopPadding() + 8.dp
            } else {
                LocalElvanTopSpacerHeight.current + 6.dp
            }

            ElvanLazyColumn(
                state = scrollState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (sideways) Modifier.padding(start = paneStart) else Modifier)
                    .nestedScroll(dismissOnSwipe),
                contentPadding = PaddingValues(
                    start = Dimens.ContentPadding,
                    end = Dimens.ContentPadding,
                    bottom = Dimens.FloatingBarBottomGap + PILL_OPEN_HEIGHT + 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "shell_top_spacer") { Spacer(Modifier.height(topGap)) }

                when {
                    query.isBlank() && recents.isNotEmpty() -> item(key = "recents") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.surface)
                                .padding(16.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = K.recentSearches.tr(),
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = K.clearAll.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            clearRecents()
                                            onRecents(emptyList())
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                recents.forEach { word ->
                                    Row(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(colors.iconBg)
                                            .clickable { onQuery(word) }
                                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = word,
                                            style = TextStyle(fontFamily = ff, fontSize = 15.sp),
                                            color = colors.textPrimary
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable { onRecents(removeRecent(word)) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = MaterialSymbols.Rounded.Close,
                                                contentDescription = null,
                                                tint = colors.textPrimary.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    query.isBlank() || results.isEmpty() -> item(key = "message") {
                        Text(
                            text = if (query.isBlank()) (emptyHint ?: K.searchSettingsHint.tr()) else (noResultsText ?: K.noSearchResults.tr()),
                            style = TextStyle(fontFamily = ff, fontSize = 15.sp, textAlign = TextAlign.Center),
                            color = colors.textPrimary.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 40.dp, vertical = 24.dp)
                        )
                    }

                    else -> item(key = "results") {
                        ElvanSettingsSection(colors = colors) {
                            results.forEachIndexed { i, e ->
                                if (i > 0) ElvanSettingsDivider(colors = colors)
                                ElvanSettingsRow(
                                    icon = e.icon,
                                    title = e.title,
                                    description = e.group,
                                    onClick = { onOpenEntry(e) },
                                    colors = colors
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
