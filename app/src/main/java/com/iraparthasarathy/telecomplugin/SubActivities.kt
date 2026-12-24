package com.iraparthasarathy.telecomplugin

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.SolidColor
import com.elvan.navil.ElvanActionCard
import com.iraparthasarathy.sip.IraDtmfMode
import com.iraparthasarathy.sip.IraRecordFormat
import kotlinx.coroutines.delay
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanActionSheet
import com.elvan.navil.ElvanActionSheetItem
import com.elvan.navil.ElvanCheckMark
import com.elvan.navil.ElvanConfirmSheet
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanProfilePillCard
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.ElvanSelectionItem
import com.elvan.navil.ElvanSelectionSheet
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanSettingsSwitch
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.ElvanSnackbarHost
import com.elvan.navil.GlobalHeaderState
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.LocalNavilText
import com.elvan.navil.LocalShellColors
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.OneUiBlue
import com.elvan.navil.ShellColors
import com.elvan.navil.rememberShellColors
import com.iraparthasarathy.sip.IraCallRecorder
import com.iraparthasarathy.sip.IraRecordingInfo
import com.iraparthasarathy.sip.IraSipConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared edge-to-edge host for sub-screens so each page lives in its own native Android window,
 * preserving the caller Activity's exact scroll position on Back and sharing/persisting
 * Udukkai's GlobalHeaderState across Activities and restarts.
 */
abstract class BaseElvanSubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        IraPluginHost.init(applicationContext)
        AppLangStore.init(applicationContext)

        setContent {
            val colors = rememberShellColors()
            val headerExpanded = GlobalHeaderState.expanded.value
            LaunchedEffect(headerExpanded) {
                AppLangStore.persistHeaderExpanded(applicationContext, headerExpanded)
            }
            CompositionLocalProvider(
                LocalShellColors provides colors,
                LocalAppFontFamily provides ElvanSansFontFamily,
                LocalNavilText provides { nt -> S.navilText(nt) }
            ) {
                LaunchedEffect(Unit) { ElvanSnackbar.isBottomBarVisible = false }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background)
                ) {
                    PageContent(colors = colors, onBack = { finish() })
                    ElvanSnackbarHost(colors = colors)
                }
            }
        }
    }

    @Composable
    protected abstract fun PageContent(colors: ShellColors, onBack: () -> Unit)
}

class LanguageActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        LanguageSettingsPage(onBack = onBack, colors = colors)
    }
}

/**
 * Exact 1:1 port of Udukkai's DisplaySettingsScreen.kt (Samsung One UI top-of-phone preview cards,
 * animated ElvanCheckMark radio label, and borderless System Auto toggleable row).
 */
class DisplayActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val currentMode = AppLangStore.themeMode
        val ff = LocalAppFontFamily.current

        ElvanShell(
            scrollState = scrollState,
            title = S.display,
            showNavbar = false,
            onBack = onBack
        ) {
            ElvanLazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.ContentPadding,
                    end = Dimens.ContentPadding,
                    bottom = Dimens.SubpageContentPaddingBottom
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
            ) {
                item(key = "spacer_top") {
                    Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                }

                item(key = "theme_section") {
                    ElvanSettingsSection(colors = colors) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ThemeOptionBox(
                                title = S.lightMode,
                                isSelected = currentMode == AppThemeMode.LIGHT,
                                isDarkModeDesign = false,
                                onClick = { AppLangStore.setThemeMode(ctx, AppThemeMode.LIGHT) },
                                colors = colors
                            )
                            ThemeOptionBox(
                                title = S.darkMode,
                                isSelected = currentMode == AppThemeMode.DARK,
                                isDarkModeDesign = true,
                                onClick = { AppLangStore.setThemeMode(ctx, AppThemeMode.DARK) },
                                colors = colors
                            )
                        }

                        ElvanSettingsDivider(colors = colors)

                        val isSystem = currentMode == AppThemeMode.SYSTEM
                        val autoRippleColor = if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = isSystem,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = autoRippleColor, bounded = true),
                                    role = Role.Switch
                                ) {
                                    val next = if (isSystem) {
                                        if (colors.isDark) AppThemeMode.DARK else AppThemeMode.LIGHT
                                    } else {
                                        AppThemeMode.SYSTEM
                                    }
                                    AppLangStore.setThemeMode(ctx, next)
                                },
                            color = Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = S.autoTheme,
                                    style = TextStyle(
                                        fontFamily = ff,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 20.sp
                                    ),
                                    color = colors.textPrimary
                                )
                                ElvanSettingsSwitch(
                                    modifier = Modifier.clearAndSetSemantics { },
                                    checked = isSystem,
                                    onCheckedChange = { isChecked ->
                                        val next = if (isChecked) {
                                            AppThemeMode.SYSTEM
                                        } else {
                                            if (colors.isDark) AppThemeMode.DARK else AppThemeMode.LIGHT
                                        }
                                        AppLangStore.setThemeMode(ctx, next)
                                    },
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

@Composable
private fun ThemeOptionBox(
    title: String,
    isSelected: Boolean,
    isDarkModeDesign: Boolean,
    onClick: () -> Unit,
    colors: ShellColors
) {
    val isDark = colors.isDark
    val ff = LocalAppFontFamily.current

    val rimColor = if (isDarkModeDesign) Color(0xFF2D2D2F) else Color(0xFFD4D4D7)
    val frameColor = if (isDarkModeDesign) Color(0xFF38383B) else Color(0xFFE2E2E5)
    val cardColor = if (isDarkModeDesign) Color(0xFF5E5E62) else Color.White
    val dotColor = OneUiBlue
    val barColor = if (isDarkModeDesign) Color(0xFF8E8E93) else Color(0xFFD3D3D3)
    val tileShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            onClick = onClick,
            shape = tileShape,
            color = rimColor,
            modifier = Modifier
                .width(116.dp)
                .height(82.dp)
                .clip(tileShape)
                .clearAndSetSemantics { }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val rim = 3.dp.toPx()
                val frameRadius = CornerRadius(13.dp.toPx())
                drawPath(
                    Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = rim,
                                top = rim,
                                right = size.width - rim,
                                bottom = size.height + frameRadius.x,
                                topLeftCornerRadius = frameRadius,
                                topRightCornerRadius = frameRadius
                            )
                        )
                    },
                    frameColor
                )
                val side = 9.dp.toPx()
                val cardWidth = size.width - side * 2
                val cardTop = 19.dp.toPx()
                val cardHeight = 50.dp.toPx()
                val cardRadius = CornerRadius(10.dp.toPx())
                drawRoundRect(cardColor, Offset(side, cardTop), Size(cardWidth, cardHeight), cardRadius)
                drawRoundRect(cardColor, Offset(side, cardTop + cardHeight + 7.dp.toPx()), Size(cardWidth, cardHeight), cardRadius)
                val barLeft = side + 29.dp.toPx()
                val barSize = Size(side + cardWidth - 11.dp.toPx() - barLeft, 6.dp.toPx())
                listOf(13.dp, 37.dp).forEachIndexed { row, rowY ->
                    val y = cardTop + rowY.toPx()
                    drawCircle(dotColor.copy(alpha = if (row == 0) 0.75f else 1f), 5.5.dp.toPx(), Offset(side + 14.dp.toPx(), y))
                    drawRect(barColor, Offset(barLeft, y - barSize.height / 2f), barSize)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val optionRippleColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .selectable(
                    selected = isSelected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = optionRippleColor, bounded = true),
                    role = Role.RadioButton,
                    onClick = onClick
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            ElvanCheckMark(
                selected = isSelected,
                selectedTint = LocalShellColors.current.textPrimary,
                idleTint = Color(0xFF888888),
                size = 20.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            val on by animateFloatAsState(if (isSelected) 1f else 0f, tween(180), label = "themeLabel")
            Box(contentAlignment = Alignment.CenterStart) {
                listOf(FontWeight.Medium to 1f - on, FontWeight.SemiBold to on).forEach { (weight, weightAlpha) ->
                    Text(
                        text = title,
                        style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = weight),
                        color = lerp(colors.textPrimary.copy(alpha = 0.5f), colors.textPrimary, on),
                        modifier = Modifier
                            .graphicsLayer { alpha = weightAlpha }
                            .then(if (weight == FontWeight.SemiBold) Modifier.clearAndSetSemantics { } else Modifier)
                    )
                }
            }
        }
    }
}

class SearchActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val entries = remember(AppLangStore.current, AppLangStore.themeMode) {
            listOf(
                FloatingSearchEntry("பதிவு நிலை", "Registration", "நிலை மற்றும் அழைப்பு", "Status & Calling", MaterialSymbols.Rounded.CheckCircle, listOf("register", "status", "200", "wifi", "sip")) { finish() },
                FloatingSearchEntry("அழைப்புக் கணக்கு", "Calling account", "நிலை மற்றும் அழைப்பு", "Status & Calling", MaterialSymbols.Rounded.Call, listOf("calling account", "sim", "dialer", "enable", "phoneaccount")) {
                    IraPluginHost.registerPhoneAccount()
                    IraPluginHost.openCallingAccountsSettings(ctx)
                },
                FloatingSearchEntry("Call recording", "Call recording", "கருவிகள்", "Tools", MaterialSymbols.Rounded.Mic, listOf("record", "wav", "m4a", "aac", "stereo", "mono", "30", "auto delete", "player")) {
                    ctx.startActivity(Intent(ctx, CallRecordingActivity::class.java))
                },
                FloatingSearchEntry("நம்பகத்தன்மை", "Reliability", "கருவிகள்", "Tools", MaterialSymbols.Rounded.Sync, listOf("drop alert", "offline", "battery", "background", "reliability")) {
                    ctx.startActivity(Intent(ctx, AudioCallingActivity::class.java))
                },
                FloatingSearchEntry("தோற்றம்", "Display", "மேலும்", "More", MaterialSymbols.Rounded.LightMode, listOf("display", "theme", "light", "dark", "mode", "system", "appearance", "தோற்றம்")) {
                    ctx.startActivity(Intent(ctx, DisplayActivity::class.java))
                },
                FloatingSearchEntry("மொழி", "Language", "மேலும்", "More", MaterialSymbols.Rounded.Translate, listOf("language", "tamil", "english", "device", "auto", "தமிழ்", "மொழி")) {
                    ctx.startActivity(Intent(ctx, LanguageActivity::class.java))
                },
                FloatingSearchEntry("செயலி பற்றி", "About app", "பற்றி", "About", MaterialSymbols.Rounded.Info, listOf("about", "version", "build", "package", "engine", "iraps")) {
                    ctx.startActivity(Intent(ctx, AboutAppActivity::class.java))
                },
                FloatingSearchEntry("IraPs Ondru", "IraPs Ondru", "பற்றி", "About", MaterialSymbols.Rounded.BusinessCenter, listOf("developer", "company", "iraps", "ondru", "ui", "contact", "email", "github")) {
                    ctx.startActivity(Intent(ctx, AboutDeveloperActivity::class.java))
                },
                FloatingSearchEntry("Privacy Policy", "Privacy policy", "சட்ட விவரங்கள்", "Legal", MaterialSymbols.Rounded.Lock, listOf("privacy", "policy", "data", "local", "recordings")) {
                    ctx.startActivity(Intent(ctx, PrivacyActivity::class.java))
                },
                FloatingSearchEntry("Terms of Use", "Terms of use", "சட்ட விவரங்கள்", "Legal", MaterialSymbols.Rounded.Description, listOf("terms", "use", "legal", "bsnl", "ftth", "consent")) {
                    ctx.startActivity(Intent(ctx, TermsActivity::class.java))
                },
                FloatingSearchEntry("Open-source licences", "Open-source licences", "சட்ட விவரங்கள்", "Legal", MaterialSymbols.Rounded.Code, listOf("license", "licence", "apache", "kotlin", "compose", "ondru", "iraps", "g711")) {
                    ctx.startActivity(Intent(ctx, LicencesActivity::class.java))
                }
            )
        }
        FloatingSearchOverlay(
            open = true,
            entries = entries,
            colors = colors,
            onClose = onBack
        )
    }
}

class AboutHubActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        AboutHubPage(
            onBack = onBack,
            onOpenApp = { ctx.startActivity(Intent(ctx, AboutAppActivity::class.java)) },
            onOpenDev = { ctx.startActivity(Intent(ctx, AboutDeveloperActivity::class.java)) },
            onOpenPrivacy = { ctx.startActivity(Intent(ctx, PrivacyActivity::class.java)) },
            onOpenTerms = { ctx.startActivity(Intent(ctx, TermsActivity::class.java)) },
            onOpenLicences = { ctx.startActivity(Intent(ctx, LicencesActivity::class.java)) },
            colors = colors
        )
    }
}

class AboutAppActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        AboutAppPage(onBack = onBack, colors = colors)
    }
}

class AboutDeveloperActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        AboutDeveloperPage(onBack = onBack, colors = colors)
    }
}

class PrivacyActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        LegalDocPage(
            title = S.privacyPolicy,
            sections = listOf(
                "Local-Only Operation" to "BSNL Voice (IraPs SIP) runs entirely on your device. There are no analytics SDKs, advertising libraries, or cloud servers operated by IraPs.",
                "SIP Credentials" to "Your server, username, and password are stored strictly inside Android MODE_PRIVATE SharedPreferences on this device and are never transmitted anywhere except directly to your configured BSNL FTTH SIP server.",
                "Call Recordings" to "Call recording is OFF by default. When enabled by you, Stereo or Mono WAV files are saved strictly locally to Internal storage/Recordings/Call/ and tagged so auto-delete (default 30 days) only removes files created by this app.",
                "Diagnostics Logs" to "Live SIP/NAT/RTCP logs live in memory only for troubleshooting and are cleared when the app closes or when you tap Clear."
            ),
            onBack = onBack,
            colors = colors
        )
    }
}

class TermsActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        LegalDocPage(
            title = S.termsOfUse,
            sections = listOf(
                "Personal FTTH Use" to "This app is designed for personal use with your own BSNL FTTH landline SIP credentials over your local voice VLAN / Wi-Fi network.",
                "Single Active Session" to "BSNL FTTH voice accounts typically allow one active SIP registration at a time. Toggle the app Off cleanly before registering on another device or router.",
                "Call Recording Consent" to "Always follow local laws and obtain consent from the other party when enabling Call recording.",
                "Emergency Calling Notice" to "This plugin uses VoIP over local FTTH Wi-Fi and is not a replacement for cellular emergency services. Keep a mobile network available for emergency calls.",
                "No Warranty" to "Provided as-is without warranty of uninterrupted availability, carrier compatibility, or fitness for a particular purpose."
            ),
            onBack = onBack,
            colors = colors
        )
    }
}

class LicencesActivity : BaseElvanSubActivity() {
    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        LegalDocPage(
            title = S.openSourceLicences,
            sections = listOf(
                "Ondru UI" to "Copyright © 2026 IraPs.\nLicensed under the Apache License, Version 2.0.",
                "Google Material Symbols (Rounded Filled)" to "Icons including dialer_sip are licensed under the Apache License, Version 2.0.",
                "Kotlin, AndroidX & Jetpack Compose" to "Copyright JetBrains s.r.o. and Google LLC.\nLicensed under the Apache License, Version 2.0.",
                "Haze (dev.chrisbanes.haze)" to "Licensed under the Apache License, Version 2.0.",
                "iraps-sip" to "Pure-Kotlin clean-room SIP/RTP engine with adaptive jitter buffering and ITU-T G.711 Appendix I compliant PLC. Contains zero GPLv2 code."
            ),
            onBack = onBack,
            colors = colors
        )
    }
}

@Composable
private fun LegalDocPage(
    title: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit,
    colors: ShellColors
) {
    val scrollState = rememberLazyListState()
    val ff = LocalAppFontFamily.current
    ElvanShell(
        scrollState = scrollState,
        title = title,
        showNavbar = false,
        onBack = onBack
    ) {
        ElvanLazyColumn(
            state = scrollState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.ContentPadding,
                end = Dimens.ContentPadding,
                bottom = Dimens.SubpageContentPaddingBottom
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
        ) {
            item(key = "shell_top_spacer") {
                Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
            }
            sections.forEachIndexed { idx, (heading, body) ->
                item(key = "legal_$idx") {
                    ElvanSettingsSection(title = heading, colors = colors) {
                        Text(
                            text = body,
                            style = TextStyle(fontFamily = ff, fontSize = 14.sp, lineHeight = 21.sp),
                            color = colors.textPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated full-screen Call Recording page (Samsung One UI style) with the same hero top On/Off pill.
 */
class CallRecordingActivity : BaseElvanSubActivity() {
    private var configState by mutableStateOf(IraSipConfig())

    override fun onResume() {
        super.onResume()
        configState = IraPluginHost.store.load()
    }

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val ff = LocalAppFontFamily.current
        val cfg = configState

        var recordings by remember { mutableStateOf(emptyList<IraRecordingInfo>()) }
        var searchQuery by remember { mutableStateOf("") }
        var showWipeSheet by remember { mutableStateOf(false) }
        var showFormatSheet by remember { mutableStateOf(false) }
        var playerItem by remember { mutableStateOf<IraRecordingInfo?>(null) }
        var confirmDeleteOne by remember { mutableStateOf<IraRecordingInfo?>(null) }
        var confirmDeleteAll by remember { mutableStateOf(false) }
        val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
        val hasContacts = ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

        fun refreshRecordings() {
            recordings = IraCallRecorder.listRecordings(ctx)
        }

        fun updateConfig(updated: IraSipConfig) {
            val withHost = IraPluginHost.applyLockedDefaults(updated)
            IraPluginHost.store.save(withHost)
            IraPluginHost.engine.configure(withHost, reregisterIfRunning = false)
            configState = withHost
        }

        LaunchedEffect(Unit) { refreshRecordings() }

        val wipeLabel = when (cfg.recordingAutoDeleteDays) {
            30 -> S.days30
            90 -> S.days90
            else -> S.keepForever
        }
        val formatLabel = if (cfg.recordFormat == IraRecordFormat.M4A) S.recFormatM4a else S.recFormatWav
        val filteredRecs = remember(recordings, searchQuery) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) recordings else recordings.filter { it.displayName.lowercase().contains(q) }
        }
        val totalMb = remember(recordings) { recordings.sumOf { it.sizeBytes } / (1024.0 * 1024.0) }
        val summaryTitle = remember(recordings, totalMb, cfg.recordingAutoDeleteDays) {
            val mb = String.format(Locale.US, "%.1f MB", totalMb)
            if (recordings.isEmpty()) S.recordingsCount(0) else "${S.recordingsCount(recordings.size)} • $mb"
        }

        ElvanShell(
            scrollState = scrollState,
            title = S.callRecording,
            showNavbar = false,
            onBack = onBack
        ) {
            ElvanLazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.ContentPadding,
                    end = Dimens.ContentPadding,
                    bottom = Dimens.SubpageContentPaddingBottom
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
            ) {
                item(key = "shell_top_spacer") {
                    Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                }

                // Clean slim single-line top On/Off switch pill matching Home
                item(key = "rec_master_pill") {
                    ElvanTogglePillCard(
                        title = if (cfg.autoRecordCalls) S.on else S.off,
                        trailing = {
                            ElvanSettingsSwitch(
                                checked = cfg.autoRecordCalls,
                                onCheckedChange = { updateConfig(cfg.copy(autoRecordCalls = it)) },
                                colors = colors
                            )
                        },
                        onClick = { updateConfig(cfg.copy(autoRecordCalls = !cfg.autoRecordCalls)) },
                        colors = colors
                    )
                }

                item(key = "rec_options") {
                    DisabledSectionBox(enabled = cfg.autoRecordCalls) {
                    ElvanSettingsSection(title = S.callRecording, colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Tune,
                            title = if (cfg.recordStereo) S.stereoRec else S.monoRec,
                            onClick = { updateConfig(cfg.copy(recordStereo = !cfg.recordStereo)) },
                            customTrailing = {
                                ElvanSettingsSwitch(
                                    checked = cfg.recordStereo,
                                    onCheckedChange = { updateConfig(cfg.copy(recordStereo = it)) },
                                    colors = colors
                                )
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Description,
                            title = S.recFormat,
                            description = formatLabel,
                            onClick = { showFormatSheet = true },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Delete,
                            title = S.autoDelete,
                            description = wipeLabel,
                            onClick = { showWipeSheet = true },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Folder,
                            title = S.saveLocation,
                            description = "Internal storage/${IraCallRecorder.SAVE_LOCATION_LABEL}",
                            onClick = {},
                            customTrailing = {},
                            colors = colors
                        )
                    }
                    }
                }

                if (recordings.isNotEmpty()) {
                    item(key = "rec_search") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(colors.surface)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(MaterialSymbols.Rounded.Search, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(S.searchRecordings, style = TextStyle(fontFamily = ff, fontSize = 14.sp), color = colors.textSecondary)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontFamily = ff, fontSize = 14.sp, color = colors.textPrimary),
                                    cursorBrush = SolidColor(colors.link),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item(key = "rec_list") {
                    ElvanSettingsSection(title = summaryTitle, colors = colors) {
                        if (filteredRecs.isEmpty()) {
                            Text(
                                text = S.noRecordings,
                                style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 18.sp),
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp)
                            )
                        } else {
                            filteredRecs.forEachIndexed { idx, info ->
                                val kb = (info.sizeBytes / 1024L).coerceAtLeast(1L)
                                val dt = if (info.addedEpochSec > 0L) fmt.format(Date(info.addedEpochSec * 1000L)) else ""
                                ElvanSettingsRow(
                                    icon = MaterialSymbols.Rounded.Call,
                                    title = info.displayName,
                                    description = "$kb KB • $dt",
                                    onClick = { playerItem = info },
                                    colors = colors
                                )
                                if (idx < filteredRecs.lastIndex) ElvanSettingsDivider(colors = colors)
                            }
                            ElvanSettingsDivider(colors = colors)
                            ElvanSettingsRow(
                                icon = MaterialSymbols.Rounded.DeleteForever,
                                iconTint = colors.danger,
                                title = S.deleteAll,
                                titleColor = colors.danger,
                                onClick = { confirmDeleteAll = true },
                                colors = colors
                            )
                        }
                    }
                }
            }
        }

        ElvanSelectionSheet(
            visible = showWipeSheet,
            title = S.autoDelete,
            items = listOf(
                ElvanSelectionItem(30, S.days30),
                ElvanSelectionItem(90, S.days90),
                ElvanSelectionItem(0, S.keepForever)
            ),
            selected = cfg.recordingAutoDeleteDays,
            onSelected = { days ->
                updateConfig(cfg.copy(recordingAutoDeleteDays = days))
                if (days > 0) {
                    Thread {
                        val removed = IraCallRecorder.purgeOlderThan(ctx.applicationContext, days)
                        if (removed > 0) {
                            runOnUiThread { refreshRecordings() }
                            ElvanSnackbar.show(S.removedOld(removed))
                        }
                    }.start()
                }
            },
            onDismissRequest = { showWipeSheet = false },
            colors = colors
        )

        ElvanSelectionSheet(
            visible = showFormatSheet,
            title = S.recFormat,
            items = listOf(
                ElvanSelectionItem(IraRecordFormat.WAV, S.recFormatWav),
                ElvanSelectionItem(IraRecordFormat.M4A, S.recFormatM4a)
            ),
            selected = cfg.recordFormat,
            onSelected = { updateConfig(cfg.copy(recordFormat = it)) },
            onDismissRequest = { showFormatSheet = false },
            colors = colors
        )

        playerItem?.let { item ->
            InAppRecordingPlayerSheet(
                item = item,
                colors = colors,
                onShare = {
                    try {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType
                            putExtra(Intent.EXTRA_STREAM, item.uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(Intent.createChooser(share, S.share))
                    } catch (_: Exception) {
                        ElvanSnackbar.show(S.noAudioPlayer)
                    }
                },
                onDelete = {
                    playerItem = null
                    confirmDeleteOne = item
                },
                onDismiss = { playerItem = null }
            )
        }

        confirmDeleteOne?.let { item ->
            ElvanConfirmSheet(
                visible = true,
                title = S.confirmDeleteOne,
                message = item.displayName,
                confirmLabel = S.yes,
                cancelLabel = S.cancel,
                destructive = true,
                onConfirm = {
                    val ok = IraCallRecorder.deleteRecording(ctx, item)
                    ElvanSnackbar.show(if (ok) S.deleted else S.deleteFailed)
                    refreshRecordings()
                    confirmDeleteOne = null
                },
                onDismissRequest = { confirmDeleteOne = null },
                colors = colors
            )
        }

        ElvanConfirmSheet(
            visible = confirmDeleteAll,
            title = S.confirmDeleteAll(recordings.size),
            message = S.confirmDeleteAllMsg,
            confirmLabel = S.yes,
            cancelLabel = S.cancel,
            destructive = true,
            onConfirm = {
                val n = IraCallRecorder.deleteAllRecordings(ctx)
                ElvanSnackbar.show("$n • ${S.deleted}")
                refreshRecordings()
                confirmDeleteAll = false
            },
            onDismissRequest = { confirmDeleteAll = false },
            colors = colors
        )
    }
}

@Composable
private fun InAppRecordingPlayerSheet(
    item: IraRecordingInfo,
    colors: ShellColors,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val ff = LocalAppFontFamily.current
    var playing by remember { mutableStateOf(false) }
    var posMs by remember { mutableStateOf(0) }
    var durMs by remember { mutableStateOf(1) }

    val player = remember(item.uri) {
        try {
            MediaPlayer().apply {
                setDataSource(ctx, item.uri)
                prepare()
                durMs = duration.coerceAtLeast(1)
                setOnCompletionListener { playing = false; posMs = 0 }
            }
        } catch (_: Exception) {
            null
        }
    }

    androidx.compose.runtime.DisposableEffect(player) {
        onDispose {
            try { player?.stop() } catch (_: Exception) {}
            try { player?.release() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(playing, player) {
        while (playing && player != null) {
            posMs = try { player.currentPosition } catch (_: Exception) { posMs }
            delay(200)
        }
    }

    fun fmtMs(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%d:%02d", totalSec / 60, totalSec % 60)
    }

    ElvanActionCard(
        visible = true,
        title = item.displayName,
        cancelText = S.close,
        confirmText = if (playing) "Pause" else S.play,
        tertiaryText = S.share,
        onTertiary = onShare,
        onDismissRequest = onDismiss,
        onConfirm = {
            if (player == null) {
                ElvanSnackbar.show(S.noAudioPlayer)
            } else if (playing) {
                player.pause()
                playing = false
            } else {
                player.start()
                playing = true
            }
        },
        colors = colors
    ) {
        Column(Modifier.fillMaxWidth()) {
            Slider(
                value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                onValueChange = { v ->
                    posMs = v.toInt()
                    try { player?.seekTo(posMs) } catch (_: Exception) {}
                },
                valueRange = 0f..durMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = colors.link,
                    activeTrackColor = colors.link,
                    inactiveTrackColor = colors.iconBg
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(fmtMs(posMs), style = TextStyle(fontFamily = ff, fontSize = 12.sp), color = colors.textSecondary)
                Text(fmtMs(durMs), style = TextStyle(fontFamily = ff, fontSize = 12.sp), color = colors.textSecondary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = S.delete,
                style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                color = colors.danger,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDelete)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Clean 3-item Reliability screen (all audio DSP, AGC, DTMF Auto, self-healing, and
 * call-waiting protection stay silently locked ON under the hood).
 */
class AudioCallingActivity : BaseElvanSubActivity() {
    private var configState by mutableStateOf(IraSipConfig())

    override fun onResume() {
        super.onResume()
        configState = IraPluginHost.store.load()
    }

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val cfg = configState
        val batteryOk = IraPluginHost.isIgnoringBatteryOptimizations()

        fun updateConfig(updated: IraSipConfig) {
            val withHost = IraPluginHost.applyLockedDefaults(updated)
            IraPluginHost.store.save(withHost)
            IraPluginHost.engine.configure(withHost, reregisterIfRunning = false)
            configState = withHost
        }

        ElvanShell(
            scrollState = scrollState,
            title = S.audioCalling,
            showNavbar = false,
            onBack = onBack
        ) {
            ElvanLazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.ContentPadding,
                    end = Dimens.ContentPadding,
                    bottom = Dimens.SubpageContentPaddingBottom
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
            ) {
                item(key = "spacer") { Spacer(Modifier.height(LocalElvanTopSpacerHeight.current)) }

                item(key = "reliability_sec") {
                    ElvanSettingsSection(colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Notifications,
                            title = S.dropAlert,
                            description = S.dropAlertDesc,
                            onClick = { updateConfig(cfg.copy(dropAlertEnabled = !cfg.dropAlertEnabled)) },
                            customTrailing = {
                                ElvanSettingsSwitch(
                                    checked = cfg.dropAlertEnabled,
                                    onCheckedChange = { updateConfig(cfg.copy(dropAlertEnabled = it)) },
                                    colors = colors
                                )
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.CheckCircle,
                            title = S.batteryOpt,
                            description = if (batteryOk) S.batteryOptOk else S.batteryOptWarn,
                            onClick = { IraPluginHost.openBatteryOptimizationSettings(ctx) },
                            colors = colors
                        )
                    }
                }
            }
        }
    }
}
