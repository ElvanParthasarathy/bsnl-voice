package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import com.iraparthasarathy.telecomplugin.localization.trWithLang
import com.iraparthasarathy.telecomplugin.localization.AppLang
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
            val taL = AppLang.TAMIL
            val enL = AppLang.ENGLISH
            listOf(
                FloatingSearchEntry(K.registration.trWithLang(taL), K.registration.trWithLang(enL), K.secStatus.trWithLang(taL), K.secStatus.trWithLang(enL), MaterialSymbols.Rounded.CheckCircle, listOf("register", "status", "200", "wifi", "sip")) { finish() },
                FloatingSearchEntry(K.callingAccount.trWithLang(taL), K.callingAccount.trWithLang(enL), K.secStatus.trWithLang(taL), K.secStatus.trWithLang(enL), MaterialSymbols.Rounded.Call, listOf("calling account", "sim", "dialer", "enable", "phoneaccount")) {
                    IraPluginHost.registerPhoneAccount()
                    IraPluginHost.openCallingAccountsSettings(ctx)
                },
                FloatingSearchEntry(K.callRecording.trWithLang(taL), K.callRecording.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.Mic, listOf("record", "wav", "m4a", "aac", "stereo", "mono", "30", "auto delete", "player", "பதிவு")) {
                    ctx.startActivity(Intent(ctx, CallRecordingActivity::class.java))
                },
                FloatingSearchEntry(K.audioCalling.trWithLang(taL), K.audioCalling.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.Sync, listOf("drop alert", "offline", "battery", "background", "reliability", "மின்கலம்")) {
                    ctx.startActivity(Intent(ctx, AudioCallingActivity::class.java))
                },
                FloatingSearchEntry(K.testLine.trWithLang(taL), K.testLine.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.Tune, listOf("test", "diagnostic", "rtt", "check", "log", "logs", "சரிபார்ப்பு")) {
                    ctx.startActivity(Intent(ctx, TestLineActivity::class.java))
                },
                FloatingSearchEntry(K.display.trWithLang(taL), K.display.trWithLang(enL), K.secMore.trWithLang(taL), K.secMore.trWithLang(enL), MaterialSymbols.Rounded.LightMode, listOf("display", "theme", "light", "dark", "mode", "system", "appearance", "தோற்றம்")) {
                    ctx.startActivity(Intent(ctx, DisplayActivity::class.java))
                },
                FloatingSearchEntry(K.languageTitle.trWithLang(taL), K.languageTitle.trWithLang(enL), K.secMore.trWithLang(taL), K.secMore.trWithLang(enL), MaterialSymbols.Rounded.Translate, listOf("language", "tamil", "english", "device", "auto", "தமிழ்", "மொழி")) {
                    ctx.startActivity(Intent(ctx, LanguageActivity::class.java))
                },
                FloatingSearchEntry(K.aboutApp.trWithLang(taL), K.aboutApp.trWithLang(enL), K.about.trWithLang(taL), K.about.trWithLang(enL), MaterialSymbols.Rounded.Info, listOf("about", "version", "build", "package", "engine", "iraps", "செயலி")) {
                    ctx.startActivity(Intent(ctx, AboutAppActivity::class.java))
                },
                FloatingSearchEntry(K.elvanNavil.trWithLang(taL), K.elvanNavil.trWithLang(enL), K.about.trWithLang(taL), K.about.trWithLang(enL), MaterialSymbols.Rounded.BusinessCenter, listOf("developer", "company", "iraps", "ondru", "ui", "contact", "email", "github")) {
                    ctx.startActivity(Intent(ctx, AboutDeveloperActivity::class.java))
                },
                FloatingSearchEntry(K.privacyPolicy.trWithLang(taL), K.privacyPolicy.trWithLang(enL), K.legalSection.trWithLang(taL), K.legalSection.trWithLang(enL), MaterialSymbols.Rounded.Lock, listOf("privacy", "policy", "data", "local", "recordings", "தனியுரிமை")) {
                    ctx.startActivity(Intent(ctx, PrivacyActivity::class.java))
                },
                FloatingSearchEntry(K.termsOfUse.trWithLang(taL), K.termsOfUse.trWithLang(enL), K.legalSection.trWithLang(taL), K.legalSection.trWithLang(enL), MaterialSymbols.Rounded.Description, listOf("terms", "use", "legal", "bsnl", "ftth", "consent", "நெறிகள்")) {
                    ctx.startActivity(Intent(ctx, TermsActivity::class.java))
                },
                FloatingSearchEntry(K.openSourceLicences.trWithLang(taL), K.openSourceLicences.trWithLang(enL), K.legalSection.trWithLang(taL), K.legalSection.trWithLang(enL), MaterialSymbols.Rounded.Code, listOf("license", "licence", "apache", "kotlin", "compose", "ondru", "iraps", "g711", "உரிமங்கள்")) {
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
    // Exact Udukkai LegalScreen.kt: clean boxless document typography directly on canvas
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "shell_top_spacer") {
                Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
            }
            sections.forEachIndexed { idx, (heading, body) ->
                item(key = "legal_$idx") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = heading,
                            style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = body,
                            style = TextStyle(fontFamily = ff, fontSize = 14.sp, lineHeight = 21.sp),
                            color = colors.textPrimary.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Call Recording Settings (exact Udukkai Bank/Address Edit pattern):
 * - Slim single-line top On / Off pill (dims Recording settings only).
 * - Separate circular Edit buttons for Format and Auto-delete opening bottom-up selection sheets.
 * - Dedicated Recorded calls card opening [RecordingsLibraryActivity] (top search, swipe-down player,
 *   3-dot dropdown menu, long-press drag-to-select + Select All).
 */
class CallRecordingActivity : BaseElvanSubActivity() {
    private var configState by mutableStateOf(IraSipConfig())
    private var refreshTick by mutableStateOf(0)

    override fun onResume() {
        super.onResume()
        configState = IraPluginHost.store.load()
        refreshTick++
    }

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val cfg = configState

        var recordings by remember { mutableStateOf(emptyList<IraRecordingInfo>()) }
        var editingSection by remember { mutableStateOf<String?>(null) }
        var draftFormat by remember { mutableStateOf(cfg.recordFormat) }
        var draftWipeDays by remember { mutableStateOf(cfg.recordingAutoDeleteDays) }

        fun updateConfig(updated: IraSipConfig) {
            val withHost = IraPluginHost.applyLockedDefaults(updated)
            IraPluginHost.store.save(withHost)
            IraPluginHost.engine.configure(withHost, reregisterIfRunning = false)
            configState = withHost
        }

        LaunchedEffect(refreshTick) {
            recordings = IraCallRecorder.listRecordings(ctx)
        }

        @Composable
        fun wipeDaysLabel(days: Int) = when (days) {
            30 -> K.days30.tr()
            90 -> K.days90.tr()
            else -> K.keepForever.tr()
        }
        val wipeLabel = wipeDaysLabel(cfg.recordingAutoDeleteDays)
        val formatLabel = if (cfg.recordFormat == IraRecordFormat.WAV) K.recFormatWav.tr() else K.recFormatM4a.tr()
        val totalMb = remember(recordings) {
            String.format(Locale.US, "%.1f MB", recordings.sumOf { it.sizeBytes } / (1024.0 * 1024.0))
        }
        val libraryDesc = if (recordings.isEmpty()) K.recordingsCount.tr(0) else K.openRecordingsDesc.tr(recordings.size, totalMb)

        ElvanShell(
            scrollState = scrollState,
            title = K.callRecording.tr(),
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

                // Card 1: Recording settings — Udukkai inline Edit -> Cancel/Save + Pill Dropdown Menu!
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
                            com.elvan.navil.ElvanSettingsAnimatedExpand(
                                isEditing = editingSection == "format",
                                displayContent = {
                                    com.elvan.navil.ElvanSettingsDisplayRow(
                                        title = K.recFormat.tr(),
                                        primaryValue = formatLabel,
                                        onEdit = {
                                            draftFormat = cfg.recordFormat
                                            editingSection = "format"
                                        },
                                        colors = colors
                                    )
                                },
                                editContent = {
                                    com.elvan.navil.ElvanSettingsEditContainer(
                                        title = K.recFormat.tr(),
                                        cancelText = K.cancel.tr(),
                                        saveText = K.save.tr(),
                                        onCancel = { editingSection = null },
                                        onSave = {
                                            updateConfig(cfg.copy(recordFormat = draftFormat))
                                            editingSection = null
                                        },
                                        colors = colors
                                    ) {
                                        ElvanBottomSheetPillField(
                                            label = K.recFormat.tr(),
                                            selectedValue = draftFormat,
                                            selectedLabel = if (draftFormat == IraRecordFormat.WAV) K.recFormatWav.tr() else K.recFormatM4a.tr(),
                                            items = listOf(
                                                ElvanSelectionItem(IraRecordFormat.M4A, K.recFormatM4a.tr()),
                                                ElvanSelectionItem(IraRecordFormat.WAV, K.recFormatWav.tr())
                                            ),
                                            onSelect = { draftFormat = it },
                                            colors = colors
                                        )
                                    }
                                }
                            )
                            ElvanSettingsDivider(colors = colors)
                            com.elvan.navil.ElvanSettingsAnimatedExpand(
                                isEditing = editingSection == "wipe",
                                displayContent = {
                                    com.elvan.navil.ElvanSettingsDisplayRow(
                                        title = K.autoDelete.tr(),
                                        primaryValue = wipeLabel,
                                        onEdit = {
                                            draftWipeDays = cfg.recordingAutoDeleteDays
                                            editingSection = "wipe"
                                        },
                                        colors = colors
                                    )
                                },
                                editContent = {
                                    com.elvan.navil.ElvanSettingsEditContainer(
                                        title = K.autoDelete.tr(),
                                        cancelText = K.cancel.tr(),
                                        saveText = K.save.tr(),
                                        onCancel = { editingSection = null },
                                        onSave = {
                                            val days = draftWipeDays
                                            updateConfig(cfg.copy(recordingAutoDeleteDays = days))
                                            editingSection = null
                                            if (days > 0) {
                                                Thread {
                                                    val removed = IraCallRecorder.purgeOlderThan(ctx.applicationContext, days)
                                                    if (removed > 0) {
                                                        runOnUiThread { refreshTick++ }
                                                        ElvanSnackbar.show(K.removedOld.trStatic(removed))
                                                    }
                                                }.start()
                                            }
                                        },
                                        colors = colors
                                    ) {
                                        ElvanBottomSheetPillField(
                                            label = K.autoDelete.tr(),
                                            selectedValue = draftWipeDays,
                                            selectedLabel = wipeDaysLabel(draftWipeDays),
                                            items = listOf(
                                                ElvanSelectionItem(30, K.days30.tr()),
                                                ElvanSelectionItem(90, K.days90.tr()),
                                                ElvanSelectionItem(0, K.keepForever.tr())
                                            ),
                                            onSelect = { draftWipeDays = it },
                                            colors = colors
                                        )
                                    }
                                }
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

                // Card 2: Open dedicated Recorded Calls Library page (always enabled)
                item(key = "rec_library_link") {
                    ElvanSettingsSection(colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Mic,
                            title = K.recordedCallsTitle.tr(),
                            description = libraryDesc,
                            onClick = { ctx.startActivity(Intent(ctx, RecordingsLibraryActivity::class.java)) },
                            colors = colors
                        )
                    }
                }
            }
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
