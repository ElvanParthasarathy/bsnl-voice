package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import com.iraparthasarathy.telecomplugin.localization.AppLangStore
import com.iraparthasarathy.telecomplugin.localization.AppThemeMode
import com.iraparthasarathy.telecomplugin.localization.ProvideAppLanguage
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.text.style.TextOverflow
import com.elvan.navil.ElvanActionCard
import com.elvan.navil.cssShadow
import com.elvan.navil.frostedGlass
import com.elvan.navil.navigationBarsPaddingIfMobile
import com.iraparthasarathy.sip.IraDtmfMode
import com.iraparthasarathy.sip.IraRecordFormat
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
            ProvideAppLanguage {
                CompositionLocalProvider(
                    LocalShellColors provides colors,
                    LocalAppFontFamily provides ElvanSansFontFamily,
                    LocalNavilText provides { nt -> AppLangStore.navilText(nt) }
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
            title = K.display.tr(),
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
                                title = K.lightMode.tr(),
                                isSelected = currentMode == AppThemeMode.LIGHT,
                                isDarkModeDesign = false,
                                onClick = { AppLangStore.setThemeMode(ctx, AppThemeMode.LIGHT) },
                                colors = colors
                            )
                            ThemeOptionBox(
                                title = K.darkMode.tr(),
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
                                    text = K.autoTheme.tr(),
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
                FloatingSearchEntry("Test line", "Test line", "கருவிகள்", "Tools", MaterialSymbols.Rounded.Tune, listOf("test", "diagnostic", "rtt", "check", "log", "logs")) {
                    ctx.startActivity(Intent(ctx, TestLineActivity::class.java))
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
            title = K.privacyPolicy.tr(),
            sections = listOf(
                "Local-Only Operation" to "BSNL Voice (IraPs SIP) runs entirely on your device. There are no analytics SDKs, advertising libraries, or cloud servers operated by IraPs.",
                "SIP Credentials" to "Your server, username, and password are stored strictly inside Android MODE_PRIVATE SharedPreferences on this device and are never transmitted anywhere except directly to your configured BSNL FTTH SIP server.",
                "Call Recordings" to K.privacyRecBody.tr(),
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
            title = K.termsOfUse.tr(),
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
            title = K.openSourceLicences.tr(),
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
private data class ParsedRecordingMeta(
    val title: String,
    val dateLabel: String,
    val sizeLabel: String,
    val formatLabel: String
)

private fun parseRecordingMeta(info: IraRecordingInfo, fallbackFmt: SimpleDateFormat): ParsedRecordingMeta {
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

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", totalSec / 60L, totalSec % 60L)
}

/**
 * Redesigned Call Recordings page matching Udukkai:
 * - Slim single-line top On / Off pill (dims Recording settings, keeps Library playable).
 * - M4A / AAC default format with clean options card.
 * - Saved Recordings Library parsed cleanly with format badges, active playing highlight,
 *   and trailing More options action sheet (Play/Pause, Share, Delete).
 * - Reliable AndroidX Media3 ExoPlayer controller with floating frosted Now Playing mini-bar
 *   (play/pause, -10s/+10s, 1x/1.5x/2x speed, scrubber, close).
 * - Exact Udukkai frosted Floating Search pill + expanding overlay (separate recent history).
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

        val player = rememberRecordingPlayerController(ctx)
        var recordings by remember { mutableStateOf(emptyList<IraRecordingInfo>()) }
        var showWipeSheet by remember { mutableStateOf(false) }
        var showFormatSheet by remember { mutableStateOf(false) }
        var actionSheetItem by remember { mutableStateOf<IraRecordingInfo?>(null) }
        var confirmDeleteOne by remember { mutableStateOf<IraRecordingInfo?>(null) }
        var confirmDeleteAll by remember { mutableStateOf(false) }

        var searchOpen by remember { mutableStateOf(false) }
        var searchActive by remember { mutableStateOf(false) }
        var voiceQuery by remember { mutableStateOf("") }
        BackHandler(enabled = searchOpen) { searchOpen = false }

        val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }

        fun refreshRecordings() {
            recordings = IraCallRecorder.listRecordings(ctx)
        }

        fun updateConfig(updated: IraSipConfig) {
            val withHost = IraPluginHost.applyLockedDefaults(updated)
            IraPluginHost.store.save(withHost)
            IraPluginHost.engine.configure(withHost, reregisterIfRunning = false)
            configState = withHost
        }

        fun shareRecording(item: IraRecordingInfo) {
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

        LaunchedEffect(Unit) { refreshRecordings() }

        LaunchedEffect(player.errorMessage) {
            val err = player.errorMessage ?: return@LaunchedEffect
            ElvanSnackbar.show(K.playbackError.trStatic(err))
        }

        val wipeLabel = when (cfg.recordingAutoDeleteDays) {
            30 -> K.days30.tr()
            90 -> K.days90.tr()
            else -> K.keepForever.tr()
        }
        val formatLabel = if (cfg.recordFormat == IraRecordFormat.WAV) K.recFormatWav.tr() else K.recFormatM4a.tr()
        val parsedList = remember(recordings) {
            recordings.map { it to parseRecordingMeta(it, fmt) }
        }
        val totalMb = remember(recordings) {
            String.format(Locale.US, "%.1f MB", recordings.sumOf { it.sizeBytes } / (1024.0 * 1024.0))
        }
        val summaryTitle = if (recordings.isEmpty()) {
            K.recordingsCount.tr(0)
        } else {
            K.recordingsSizeSummary.tr(recordings.size, totalMb)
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

        val hasMiniPlayer = player.currentItem != null
        val listBottomExtra = if (hasMiniPlayer) 196.dp else 88.dp

        Box(Modifier.fillMaxSize()) {
            ElvanShell(
                scrollState = scrollState,
                title = K.callRecording.tr(),
                showNavbar = false,
                onBack = onBack,
                hasFloatingBar = true,
                floatingBar = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val activeItem = player.currentItem
                        if (activeItem != null && !searchOpen && !searchActive) {
                            val activeMeta = remember(activeItem) { parseRecordingMeta(activeItem, fmt) }
                            NowPlayingMiniBar(
                                title = activeMeta.title,
                                controller = player,
                                colors = colors,
                                modifier = Modifier.padding(horizontal = Dimens.ContentPadding)
                            )
                        }
                        if (recordings.isNotEmpty()) {
                            FloatingSearchPill(
                                colors = colors,
                                placeholder = K.searchRecordings.tr(),
                                onVoice = { q ->
                                    voiceQuery = q
                                    searchOpen = true
                                },
                                hidden = searchOpen || searchActive,
                                onClick = {
                                    voiceQuery = ""
                                    searchOpen = true
                                }
                            )
                        }
                    }
                }
            ) {
                ElvanLazyColumn(
                    state = scrollState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = Dimens.ContentPadding,
                        end = Dimens.ContentPadding,
                        bottom = Dimens.SubpageContentPaddingBottom + listBottomExtra
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
                ) {
                    item(key = "shell_top_spacer") {
                        Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                    }

                    // Slim single-line top On / Off switch pill matching Home
                    item(key = "rec_master_pill") {
                        ElvanTogglePillCard(
                            title = if (cfg.autoRecordCalls) K.on.tr() else K.off.tr(),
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

                    // Card 1: Recording settings (dimmed when Off)
                    item(key = "rec_options") {
                        DisabledSectionBox(enabled = cfg.autoRecordCalls) {
                            ElvanSettingsSection(title = K.secRecordingSettings.tr(), colors = colors) {
                                ElvanSettingsRow(
                                    icon = MaterialSymbols.Rounded.Tune,
                                    title = K.channelsLabel.tr(),
                                    description = if (cfg.recordStereo) K.stereoRec.tr() else K.monoRec.tr(),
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
                                    title = K.recFormat.tr(),
                                    description = formatLabel,
                                    onClick = { showFormatSheet = true },
                                    colors = colors
                                )
                                ElvanSettingsDivider(colors = colors)
                                ElvanSettingsRow(
                                    icon = MaterialSymbols.Rounded.Delete,
                                    title = K.autoDelete.tr(),
                                    description = wipeLabel,
                                    onClick = { showWipeSheet = true },
                                    colors = colors
                                )
                                ElvanSettingsDivider(colors = colors)
                                StaticInfoRow(
                                    icon = MaterialSymbols.Rounded.Folder,
                                    title = K.saveLocation.tr(),
                                    description = "Internal storage/${IraCallRecorder.SAVE_LOCATION_LABEL}",
                                    colors = colors
                                )
                            }
                        }
                    }

                    // Card 2: Saved Recordings Library (always enabled — playable even when recording is Off)
                    item(key = "rec_list") {
                        ElvanSettingsSection(title = summaryTitle, colors = colors) {
                            if (parsedList.isEmpty()) {
                                Text(
                                    text = K.noRecordings.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 18.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp)
                                )
                            } else {
                                parsedList.forEachIndexed { idx, (info, meta) ->
                                    val isCurrent = player.currentItem?.id == info.id
                                    val isItemPlaying = isCurrent && player.isPlaying
                                    RecordingLibraryRow(
                                        meta = meta,
                                        isCurrent = isCurrent,
                                        isPlaying = isItemPlaying,
                                        colors = colors,
                                        onPlayToggle = { player.playOrToggle(info) },
                                        onMore = { actionSheetItem = info }
                                    )
                                    if (idx < parsedList.lastIndex) ElvanSettingsDivider(colors = colors)
                                }
                                ElvanSettingsDivider(colors = colors)
                                ElvanSettingsRow(
                                    icon = MaterialSymbols.Rounded.DeleteForever,
                                    iconTint = colors.danger,
                                    title = K.deleteAll.tr(),
                                    titleColor = colors.danger,
                                    onClick = { confirmDeleteAll = true },
                                    colors = colors
                                )
                            }
                        }
                    }
                }
            }

            // Exact Udukkai frosted expanding floating search overlay for Recordings
            FloatingSearchOverlay(
                open = searchOpen,
                entries = searchEntries,
                colors = colors,
                recentScope = "recordings",
                placeholder = K.searchRecordings.tr(),
                emptyHint = K.searchRecordingsHint.tr(),
                noResultsText = K.noMatchingRecordings.tr(),
                onClose = { searchOpen = false },
                initialQuery = voiceQuery,
                onActive = { searchActive = it }
            )
        }

        ElvanSelectionSheet(
            visible = showWipeSheet,
            title = K.autoDelete.tr(),
            items = listOf(
                ElvanSelectionItem(30, K.days30.tr()),
                ElvanSelectionItem(90, K.days90.tr()),
                ElvanSelectionItem(0, K.keepForever.tr())
            ),
            selected = cfg.recordingAutoDeleteDays,
            onSelected = { days ->
                updateConfig(cfg.copy(recordingAutoDeleteDays = days))
                if (days > 0) {
                    Thread {
                        val removed = IraCallRecorder.purgeOlderThan(ctx.applicationContext, days)
                        if (removed > 0) {
                            runOnUiThread { refreshRecordings() }
                            ElvanSnackbar.show(K.removedOld.trStatic(removed))
                        }
                    }.start()
                }
            },
            onDismissRequest = { showWipeSheet = false },
            colors = colors
        )

        ElvanSelectionSheet(
            visible = showFormatSheet,
            title = K.recFormat.tr(),
            items = listOf(
                ElvanSelectionItem(IraRecordFormat.M4A, K.recFormatM4a.tr()),
                ElvanSelectionItem(IraRecordFormat.WAV, K.recFormatWav.tr())
            ),
            selected = cfg.recordFormat,
            onSelected = { updateConfig(cfg.copy(recordFormat = it)) },
            onDismissRequest = { showFormatSheet = false },
            colors = colors
        )

        actionSheetItem?.let { item ->
            val meta = parseRecordingMeta(item, fmt)
            val isItemPlaying = player.currentItem?.id == item.id && player.isPlaying
            ElvanActionSheet(
                visible = true,
                title = meta.title,
                items = listOf(
                    ElvanActionSheetItem(
                        title = if (isItemPlaying) K.pause.tr() else K.play.tr(),
                        icon = if (isItemPlaying) MaterialSymbols.Rounded.Close else MaterialSymbols.Rounded.Call,
                        onClick = { player.playOrToggle(item) }
                    ),
                    ElvanActionSheetItem(
                        title = K.share.tr(),
                        icon = MaterialSymbols.Rounded.Sync,
                        onClick = { shareRecording(item) }
                    ),
                    ElvanActionSheetItem(
                        title = K.delete.tr(),
                        icon = MaterialSymbols.Rounded.Delete,
                        destructive = true,
                        onClick = { confirmDeleteOne = item }
                    )
                ),
                onDismissRequest = { actionSheetItem = null },
                colors = colors
            )
        }

        confirmDeleteOne?.let { item ->
            val meta = parseRecordingMeta(item, fmt)
            ElvanConfirmSheet(
                visible = true,
                title = K.confirmDeleteOne.tr(),
                message = meta.title,
                confirmLabel = K.yes.tr(),
                cancelLabel = K.cancel.tr(),
                destructive = true,
                onConfirm = {
                    if (player.currentItem?.id == item.id) player.stopAndClear()
                    val ok = IraCallRecorder.deleteRecording(ctx, item)
                    ElvanSnackbar.show(if (ok) K.deleted.trStatic() else K.deleteFailed.trStatic())
                    refreshRecordings()
                    confirmDeleteOne = null
                },
                onDismissRequest = { confirmDeleteOne = null },
                colors = colors
            )
        }

        ElvanConfirmSheet(
            visible = confirmDeleteAll,
            title = K.confirmDeleteAll.tr(recordings.size),
            message = K.confirmDeleteAllMsg.tr(),
            confirmLabel = K.yes.tr(),
            cancelLabel = K.cancel.tr(),
            destructive = true,
            onConfirm = {
                player.stopAndClear()
                val n = IraCallRecorder.deleteAllRecordings(ctx)
                ElvanSnackbar.show(K.deletedCountToast.trStatic(n))
                refreshRecordings()
                confirmDeleteAll = false
            },
            onDismissRequest = { confirmDeleteAll = false },
            colors = colors
        )
    }
}

@Composable
private fun RecordingLibraryRow(
    meta: ParsedRecordingMeta,
    isCurrent: Boolean,
    isPlaying: Boolean,
    colors: ShellColors,
    onPlayToggle: () -> Unit,
    onMore: () -> Unit
) {
    val ff = LocalAppFontFamily.current
    val rippleColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val sub = listOf(meta.dateLabel, meta.sizeLabel).filter { it.isNotBlank() }.joinToString(" • ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = rippleColor, bounded = true),
                onClick = onPlayToggle
            )
            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isCurrent) colors.accent else colors.iconBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isPlaying) "❚❚" else "▶",
                style = TextStyle(fontSize = if (isPlaying) 12.sp else 13.sp, fontWeight = FontWeight.Bold),
                color = if (isCurrent) (if (colors.isDark) Color.Black else Color.White) else colors.textPrimary
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = meta.title,
                    style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) colors.link else colors.textPrimary,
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
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onMore),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⋮",
                style = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun NowPlayingMiniBar(
    title: String,
    controller: RecordingPlayerController,
    colors: ShellColors,
    modifier: Modifier = Modifier
) {
    val ff = LocalAppFontFamily.current
    val dur = controller.durationMs.coerceAtLeast(1L)
    val pos = controller.positionMs.coerceIn(0L, dur)
    val speedLabel = when (controller.playbackSpeed) {
        1.5f -> "1.5x"
        2f -> "2x"
        else -> "1x"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .cssShadow(color = Color.Black, alpha = 0.08f, blurRadius = 18.dp, offsetY = 4.dp)
            .frostedGlass(RoundedCornerShape(24.dp), colors, fallbackAlpha = 0.94f)
            .border(
                width = 0.5.dp,
                color = colors.floatingBorder.copy(alpha = if (colors.isDark) 0.16f else 0.6f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (controller.isBuffering) K.playbackLoading.tr() else "${formatDurationMs(pos)} / ${formatDurationMs(dur)}",
                    style = TextStyle(fontFamily = ff, fontSize = 11.5.sp),
                    color = colors.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.iconBg)
                    .clickable { controller.cycleSpeed() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = speedLabel,
                    style = TextStyle(fontFamily = ff, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.iconBg)
                    .clickable { controller.skipBy(-10_000L) },
                contentAlignment = Alignment.Center
            ) {
                Text("-10", style = TextStyle(fontFamily = ff, fontSize = 10.5.sp, fontWeight = FontWeight.Bold), color = colors.textPrimary)
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable { controller.toggleCurrent() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (controller.isPlaying) "❚❚" else "▶",
                    style = TextStyle(fontSize = if (controller.isPlaying) 11.sp else 12.sp, fontWeight = FontWeight.Bold),
                    color = if (colors.isDark) Color.Black else Color.White
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.iconBg)
                    .clickable { controller.skipBy(10_000L) },
                contentAlignment = Alignment.Center
            ) {
                Text("+10", style = TextStyle(fontFamily = ff, fontSize = 10.5.sp, fontWeight = FontWeight.Bold), color = colors.textPrimary)
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { controller.stopAndClear() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Close,
                    contentDescription = K.close.tr(),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Slider(
            value = pos.toFloat(),
            onValueChange = { controller.seekTo(it.toLong()) },
            valueRange = 0f..dur.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = colors.link,
                activeTrackColor = colors.link,
                inactiveTrackColor = colors.iconBg
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        )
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
            title = K.audioCalling.tr(),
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
                            title = K.dropAlert.tr(),
                            description = K.dropAlertDesc.tr(),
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
                            title = K.batteryOpt.tr(),
                            description = if (batteryOk) K.batteryOptOk.tr() else K.batteryOptWarn.tr(),
                            onClick = { IraPluginHost.openBatteryOptimizationSettings(ctx) },
                            colors = colors
                        )
                    }
                }
            }
        }
    }
}
