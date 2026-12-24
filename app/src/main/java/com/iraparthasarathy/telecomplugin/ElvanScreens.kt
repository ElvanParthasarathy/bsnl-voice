package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import com.iraparthasarathy.telecomplugin.localization.trWithLang
import com.iraparthasarathy.telecomplugin.localization.AppLang
import com.iraparthasarathy.telecomplugin.localization.AppLangStore
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanActionCard
import com.elvan.navil.ElvanActionSheet
import com.elvan.navil.ElvanActionSheetItem
import com.elvan.navil.ElvanConfirmSheet
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanProfilePillCard
import com.elvan.navil.ElvanRadioSettingsRow
import com.elvan.navil.ElvanSelectionItem
import com.elvan.navil.ElvanSelectionSheet
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanSettingsSwitch
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.ElvanSnackbarHost
import com.elvan.navil.ExpressiveContainedLoader
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.composables.icons.materialsymbols.MaterialSymbols as ComposeSymbols
import com.composables.icons.materialsymbols.roundedfilled.Dialer_sip
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.elvan.navil.ShellDefaults
import com.elvan.navil.rememberShellColors
import com.iraparthasarathy.sip.IraBsnlPreset
import com.iraparthasarathy.sip.IraCallRecorder
import com.iraparthasarathy.sip.IraRecordingInfo
import com.iraparthasarathy.sip.IraRegState
import com.iraparthasarathy.sip.IraSipConfig
import com.iraparthasarathy.sip.IraSipSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Route {
    Home,
    Language,
    AboutHub,
    AboutApp,
    AboutDeveloper
}

private enum class GateStage { AUTH, LOADING, RESTORE_ERROR, APP }
private enum class AuthPage { LANGUAGE, WELCOME, LOGIN }

private val GateEaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1.0f)
private val GateEaseInCubic = CubicBezierEasing(0.55f, 0.055f, 0.675f, 0.19f)

@Composable
fun BsnlPluginApp(
    snapshot: IraSipSnapshot,
    engineEnabled: Boolean,
    config: IraSipConfig,
    acctEnabled: Boolean,
    logsText: String,
    onToggleMaster: (Boolean) -> Unit,
    onSaveConfig: (IraSipConfig, Boolean) -> Unit,
    onReregister: () -> Unit,
    onOpenCallingAccounts: () -> Unit,
    onOpenDialer: () -> Unit,
    onClearLogs: () -> Unit
) {
    val ctx = LocalContext.current
    val colors = rememberShellColors()
    var route by remember { mutableStateOf(Route.Home) }

    // Sheet states
    var showConfirmOff by remember { mutableStateOf(false) }
    var showServerSheet by remember { mutableStateOf(false) }
    var showUserSheet by remember { mutableStateOf(false) }
    var showPassSheet by remember { mutableStateOf(false) }
    var showLogsSheet by remember { mutableStateOf(false) }
    var showDiagSheet by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showRtdbUrlSheet by remember { mutableStateOf(false) }

    // Floating search states (exact Udukkai pattern)
    var searchOpen by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    var voiceQuery by remember { mutableStateOf("") }

    BackHandler(enabled = searchOpen) { searchOpen = false }

    val searchEntries = remember(AppLangStore.current, AppLangStore.themeMode) {
        val taL = AppLang.TAMIL
        val enL = AppLang.ENGLISH
        listOf(
            FloatingSearchEntry(K.registration.trWithLang(taL), K.registration.trWithLang(enL), K.secStatus.trWithLang(taL), K.secStatus.trWithLang(enL), MaterialSymbols.Rounded.CheckCircle, listOf("register", "status", "200", "wifi", "sip")) {
                if (engineEnabled) IraPluginHost.engine.register("search-tap") else ctx.startActivity(Intent(ctx, TestLineActivity::class.java))
            },
            FloatingSearchEntry(K.callingAccount.trWithLang(taL), K.callingAccount.trWithLang(enL), K.secStatus.trWithLang(taL), K.secStatus.trWithLang(enL), MaterialSymbols.Rounded.Call, listOf("calling account", "sim", "dialer", "enable", "phoneaccount")) {
                onOpenCallingAccounts()
            },
            FloatingSearchEntry(K.sipAccountTitle.trWithLang(taL), K.sipAccountTitle.trWithLang(enL), K.secAccounts.trWithLang(taL), K.secAccounts.trWithLang(enL), MaterialSymbols.Rounded.Storage, listOf("server", "port", "ip", "5060", "proxy", "domain", "username", "password", "auth", "sip", "வழங்கி", "வாயில்")) {
                ctx.startActivity(Intent(ctx, SipAccountActivity::class.java))
            },
            FloatingSearchEntry(K.backupRestore.trWithLang(taL), K.backupRestore.trWithLang(enL), K.secAccount.trWithLang(taL), K.secAccount.trWithLang(enL), MaterialSymbols.Rounded.Lock, listOf("backup", "restore", "export", "import", "transfer", "phone", "காப்பு", "மீட்பு")) {
                showBackupSheet = true
            },
            FloatingSearchEntry(K.callRecording.trWithLang(taL), K.callRecording.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.Mic, listOf("record", "wav", "m4a", "aac", "stereo", "mono", "30", "auto delete", "player", "பதிவு")) {
                ctx.startActivity(Intent(ctx, CallRecordingActivity::class.java))
            },
            FloatingSearchEntry(K.audioCalling.trWithLang(taL), K.audioCalling.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.Sync, listOf("drop alert", "offline", "battery", "background", "reliability", "மின்கலம்")) {
                ctx.startActivity(Intent(ctx, AudioCallingActivity::class.java))
            },
            FloatingSearchEntry(K.testLine.trWithLang(taL), K.testLine.trWithLang(enL), K.secTools.trWithLang(taL), K.secTools.trWithLang(enL), MaterialSymbols.Rounded.CheckCircle, listOf("test", "diagnostic", "rtt", "check", "log", "logs", "சரிபார்ப்பு")) {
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
            *(if (BuildConfig.HAS_IN_APP_UPDATER) arrayOf(
                FloatingSearchEntry(K.softwareUpdateTitle.trWithLang(taL), K.softwareUpdateTitle.trWithLang(enL), K.about.trWithLang(taL), K.about.trWithLang(enL), MaterialSymbols.Rounded.Download, listOf("update", "software", "release", "github", "version", "புதுப்பிப்பு")) {
                    AppUpdate.openUpdateScreen(ctx)
                }
            ) else emptyArray()),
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

    LaunchedEffect(Unit) {
        ElvanSnackbar.isBottomBarVisible = false
    }

    var authPage by remember(IraAuthManager.isLoggedIn, AppLangStore.welcomeDone) { mutableStateOf(AuthPage.LANGUAGE) }
    var freshLogin by remember { mutableStateOf(false) }
    var bypassRestoreError by remember { mutableStateOf(false) }

    LaunchedEffect(IraAuthManager.isLoggedIn) {
        if (BuildConfig.HAS_FIREBASE && !IraAuthManager.isLoggedIn) {
            bypassRestoreError = false
            freshLogin = false
        }
    }

    LaunchedEffect(freshLogin) {
        if (freshLogin) {
            delay(600L)
            withTimeoutOrNull(8_000L) {
                while (!IraAuthManager.syncSettled) {
                    delay(100L)
                }
            }
            freshLogin = false
        }
    }

    val gateStage = when {
        BuildConfig.HAS_FIREBASE && !IraAuthManager.isLoggedIn -> GateStage.AUTH
        !BuildConfig.HAS_FIREBASE && !AppLangStore.welcomeDone -> GateStage.AUTH
        BuildConfig.HAS_FIREBASE && freshLogin -> GateStage.LOADING
        BuildConfig.HAS_FIREBASE && !config.isConfigured && IraAuthManager.syncSettled && IraAuthManager.syncError && !bypassRestoreError -> GateStage.RESTORE_ERROR
        else -> GateStage.APP
    }

    BackHandler(enabled = gateStage == GateStage.AUTH && authPage != AuthPage.LANGUAGE) {
        authPage = when (authPage) {
            AuthPage.LOGIN -> AuthPage.WELCOME
            AuthPage.WELCOME -> AuthPage.LANGUAGE
            AuthPage.LANGUAGE -> AuthPage.LANGUAGE
        }
    }

    AnimatedContent(
        targetState = gateStage,
        transitionSpec = {
            fadeIn(tween(350, easing = GateEaseOutCubic)) togetherWith
                fadeOut(tween(250, easing = GateEaseInCubic))
        },
        label = "onboarding_gate"
    ) { stage ->
        when (stage) {
            GateStage.AUTH -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    AuthBackdrop(isDark = colors.isDark)
                    AnimatedContent(
                        targetState = authPage,
                        transitionSpec = {
                            fadeIn(tween(300, easing = GateEaseOutCubic)) togetherWith
                                fadeOut(tween(200, easing = GateEaseInCubic))
                        },
                        label = "auth_page"
                    ) { page ->
                        when (page) {
                            AuthPage.LANGUAGE -> LanguageSelectScreen(
                                initialLang = AppLangStore.current,
                                onContinue = { picked ->
                                    AppLangStore.setLanguage(ctx, picked, markOnboarded = true)
                                    authPage = AuthPage.WELCOME
                                },
                                colors = colors
                            )
                            AuthPage.WELCOME -> WelcomeScreen(
                                colors = colors,
                                onGetStarted = {
                                    if (BuildConfig.HAS_FIREBASE) {
                                        authPage = AuthPage.LOGIN
                                    } else {
                                        AppLangStore.markWelcomeDone(ctx)
                                    }
                                }
                            )
                            AuthPage.LOGIN -> SignInScreen(
                                colors = colors,
                                onLoginSuccess = {
                                    freshLogin = true
                                    IraAuthManager.syncNow()
                                }
                            )
                        }
                    }
                }
            }

            GateStage.LOADING -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AuthBackdrop(isDark = colors.isDark)
                    ExpressiveContainedLoader(
                        modifier = Modifier.size(48.dp),
                        progress = null,
                        containerColor = colors.surface,
                        indicatorColor = colors.textSecondary
                    )
                }
            }

            GateStage.RESTORE_ERROR -> {
                val ff = LocalAppFontFamily.current
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AuthBackdrop(isDark = colors.isDark)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(26.dp),
                        color = colors.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Sync,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = K.restoreErrorTitle.tr(),
                                style = TextStyle(fontFamily = ff, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = K.restoreErrorMsg.tr(),
                                style = TextStyle(fontFamily = ff, fontSize = 13.5.sp, lineHeight = 19.sp),
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    freshLogin = true
                                    IraAuthManager.syncNow()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0072DE))
                            ) {
                                Text(
                                    text = K.retrySync.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                            TextButton(
                                onClick = { bypassRestoreError = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = K.continueManually.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                            }
                            TextButton(
                                onClick = { IraAuthManager.signOut(ctx) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = K.signOut.tr(),
                                    style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                    color = colors.danger
                                )
                            }
                        }
                    }
                }
            }

            GateStage.APP -> {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        HomeScreen(
            snapshot = snapshot,
            engineEnabled = engineEnabled,
            config = config,
            acctEnabled = acctEnabled,
            colors = colors,
            onRequestToggle = { wantOn ->
                if (wantOn) onToggleMaster(true) else showConfirmOff = true
            },
            onManualRegister = {
                if (engineEnabled) IraPluginHost.engine.register("manual-tap") else ctx.startActivity(Intent(ctx, TestLineActivity::class.java))
            },
            onOpenCallingAccounts = onOpenCallingAccounts,
            onOpenServer = { showServerSheet = true },
            onOpenUsername = { showUserSheet = true },
            onOpenPassword = { showPassSheet = true },
            onReregister = {
                onReregister()
                ElvanSnackbar.show(K.reregisterToast.trStatic())
            },
            onSaveConfig = { onSaveConfig(it, false) },
            onOpenRecording = { ctx.startActivity(Intent(ctx, CallRecordingActivity::class.java)) },
            onOpenAudioCalling = { ctx.startActivity(Intent(ctx, AudioCallingActivity::class.java)) },
            onOpenDiagnostics = { ctx.startActivity(Intent(ctx, TestLineActivity::class.java)) },
            onOpenBackup = { showBackupSheet = true },
            onOpenDialer = onOpenDialer,
            onOpenLogs = { ctx.startActivity(Intent(ctx, TestLineActivity::class.java)) },
            onOpenLanguage = { ctx.startActivity(Intent(ctx, LanguageActivity::class.java)) },
            onOpenDisplay = { ctx.startActivity(Intent(ctx, DisplayActivity::class.java)) },
            onOpenAbout = { ctx.startActivity(Intent(ctx, AboutHubActivity::class.java)) },
            onSyncNow = { IraAuthManager.syncNow() },
            onEditRtdbUrl = { IraAuthManager.openAccountSettings(ctx) },
            onRequestSignOut = { showSignOutConfirm = true },
            searchHidden = searchOpen || searchActive,
            onOpenSearch = {
                voiceQuery = ""
                searchOpen = true
            },
            onVoiceSearch = { q ->
                voiceQuery = q
                searchOpen = true
            }
        )

        FloatingSearchOverlay(
            open = searchOpen,
            entries = searchEntries,
            colors = colors,
            onClose = { searchOpen = false },
            initialQuery = voiceQuery,
            onActive = { searchActive = it }
        )

        ElvanSnackbarHost(colors = colors)
    }
            }
        }
    }

    // ── Edge-to-edge Elvan Action Sheets (Cancel / Yes / Save) ──

    ElvanConfirmSheet(
        visible = showConfirmOff,
        title = K.confirmMasterOffTitle.tr(),
        message = K.confirmMasterOffMsg.tr(),
        confirmLabel = K.yes.tr(),
        cancelLabel = K.cancel.tr(),
        destructive = true,
        onConfirm = {
            showConfirmOff = false
            onToggleMaster(false)
        },
        onDismissRequest = { showConfirmOff = false },
        colors = colors
    )

    ElvanConfirmSheet(
        visible = BuildConfig.HAS_FIREBASE && showSignOutConfirm,
        title = K.signOutConfirmTitle.tr(),
        message = K.signOutConfirmMsg.tr(),
        confirmLabel = K.signOut.tr(),
        cancelLabel = K.cancel.tr(),
        destructive = true,
        onConfirm = {
            showSignOutConfirm = false
            IraAuthManager.signOut(ctx)
        },
        onDismissRequest = { showSignOutConfirm = false },
        colors = colors
    )

    if (showRtdbUrlSheet) {
        var urlDraft by remember(IraAuthManager.rtdbUrl) { mutableStateOf(IraAuthManager.rtdbUrl) }
        ElvanActionCard(
            visible = true,
            title = K.rtdbUrlTitle.tr(),
            cancelText = K.cancel.tr(),
            confirmText = K.save.tr(),
            onDismissRequest = { showRtdbUrlSheet = false },
            onConfirm = {
                IraAuthManager.updateRtdbUrl(urlDraft)
                showRtdbUrlSheet = false
            },
            colors = colors
        ) {
            NavilField(label = K.rtdbUrlTitle.tr(), value = urlDraft, onValueChange = { urlDraft = it }, placeholder = K.rtdbUrlHint.tr(), colors = colors)
        }
    }

    if (showServerSheet) {
        var srv by remember(config.server) { mutableStateOf(config.server) }
        var port by remember(config.port) { mutableStateOf(config.port.toString()) }
        ElvanActionCard(
            visible = true,
            title = K.serverAndPort.tr(),
            cancelText = K.cancel.tr(),
            confirmText = K.save.tr(),
            onDismissRequest = { showServerSheet = false },
            onConfirm = {
                val s = srv.trim()
                val p = port.trim().toIntOrNull() ?: 5060
                onSaveConfig(
                    config.copy(server = s, domain = s, outboundProxy = s, port = p, outboundProxyPort = p),
                    true
                )
                showServerSheet = false
            },
            colors = colors
        ) {
            NavilField(label = K.serverLabel.tr(), value = srv, onValueChange = { srv = it }, placeholder = K.serverHint.tr(), colors = colors)
            Spacer(Modifier.height(12.dp))
            NavilField(
                label = K.portLabel.tr(),
                value = port,
                onValueChange = { port = it.filter(Char::isDigit) },
                placeholder = K.portHint.tr(),
                keyboardType = KeyboardType.Number,
                colors = colors
            )
        }
    }

    if (showUserSheet) {
        var user by remember(config.username) { mutableStateOf(config.username) }
        ElvanActionCard(
            visible = true,
            title = K.username.tr(),
            cancelText = K.cancel.tr(),
            confirmText = K.save.tr(),
            onDismissRequest = { showUserSheet = false },
            onConfirm = {
                val u = user.trim()
                onSaveConfig(config.copy(username = u, authUsername = u), true)
                showUserSheet = false
            },
            colors = colors
        ) {
            NavilField(label = K.username.tr(), value = user, onValueChange = { user = it }, placeholder = K.username.tr(), colors = colors)
        }
    }

    if (showPassSheet) {
        var pass by remember(config.password) { mutableStateOf(config.password) }
        var visible by remember { mutableStateOf(false) }
        ElvanActionCard(
            visible = true,
            title = K.password.tr(),
            cancelText = K.cancel.tr(),
            confirmText = K.save.tr(),
            onDismissRequest = { showPassSheet = false },
            onConfirm = {
                onSaveConfig(config.copy(password = pass), true)
                showPassSheet = false
            },
            colors = colors
        ) {
            NavilField(
                label = K.password.tr(),
                value = pass,
                onValueChange = { pass = it },
                placeholder = K.password.tr(),
                isPassword = !visible,
                trailing = {
                    IconButton(onClick = { visible = !visible }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (visible) MaterialSymbols.Rounded.VisibilityOff else MaterialSymbols.Rounded.Visibility,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                colors = colors
            )
        }
    }

    if (showLogsSheet) {
        val text = logsText.ifBlank { K.noLogs.tr() }
        ElvanActionCard(
            visible = true,
            title = K.liveLogs.tr(),
            cancelText = K.close.tr(),
            confirmText = K.copy.tr(),
            tertiaryText = K.clear.tr(),
            tertiaryColor = colors.danger,
            onTertiary = {
                onClearLogs()
                ElvanSnackbar.show(K.clear.trStatic())
            },
            onDismissRequest = { showLogsSheet = false },
            onConfirm = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("IraSIP Logs", text))
                ElvanSnackbar.show(K.logsCopied.trStatic())
            },
            colors = colors
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 320.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.iconBg)
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = text,
                    color = colors.textPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (showDiagSheet) {
        val d = remember(snapshot) { IraPluginHost.engine.runLineDiagnostics() }
        val acctOn = remember(acctEnabled) { IraPluginHost.isPhoneAccountEnabled() }
        val lines = listOf(
            "Wi-Fi" to d.wifiIp,
            "Status" to (if (d.registered) "200 OK${if (d.regRttMs >= 0) " (${d.regRttMs} ms)" else ""}" else d.regMessage),
            "Calling account" to (if (acctOn) "Enabled" else "Disabled"),
            "Microphone" to (if (d.micPermissionGranted) "Allowed" else "Missing"),
            "Audio DSP" to "${if (d.aecAvailable) "AEC" else "-"} / ${if (d.nsAvailable) "NS" else "-"} / ${if (d.agcAvailable) "AGC" else "SW"}",
            "Battery" to (if (d.ignoringBatteryOptimizations) "Unrestricted" else "Restricted")
        )
        ElvanActionCard(
            visible = true,
            title = K.testLine.tr(),
            cancelText = K.close.tr(),
            confirmText = "Refresh",
            tertiaryText = K.viewLogs.tr(),
            onTertiary = {
                showDiagSheet = false
                showLogsSheet = true
            },
            onDismissRequest = { showDiagSheet = false },
            onConfirm = {
                onReregister()
                showDiagSheet = false
                ElvanSnackbar.show(K.reregisterToast.trStatic())
            },
            colors = colors
        ) {
            val ff = LocalAppFontFamily.current
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                lines.forEach { (k, v) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, style = TextStyle(fontFamily = ff, fontSize = 13.sp), color = colors.textSecondary)
                        Text(v, style = TextStyle(fontFamily = ff, fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                    }
                }
            }
        }
    }

    if (showBackupSheet) {
        var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }
        var importPass by remember { mutableStateOf("") }
        var importErr by remember { mutableStateOf<String?>(null) }

        val createBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            if (uri == null) {
                showBackupSheet = false
                return@rememberLauncherForActivityResult
            }
            try {
                val content = BsnlBackupFileHelper.buildPlainBackupFileContent(config)
                BsnlBackupFileHelper.writeToUri(ctx, uri, content)
                ElvanSnackbar.show(K.backupSavedFile.trStatic())
            } catch (_: Exception) {
                ElvanSnackbar.show(K.backupFailed.trStatic())
            }
            showBackupSheet = false
        }

        val openBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
            contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) {
                showBackupSheet = false
                return@rememberLauncherForActivityResult
            }
            try {
                val raw = BsnlBackupFileHelper.readFromUri(ctx, uri)
                if (BsnlBackupFileHelper.isLegacyEncrypted(raw)) {
                    importPass = ""
                    importErr = null
                    pendingImportUri = uri
                } else {
                    val restored = BsnlBackupFileHelper.parsePlainBackupFileContent(raw, config)
                    onSaveConfig(restored, true)
                    ElvanSnackbar.show(K.backupRestored.trStatic())
                    showBackupSheet = false
                }
            } catch (_: Exception) {
                ElvanSnackbar.show(K.backupFailed.trStatic())
                showBackupSheet = false
            }
        }

        if (pendingImportUri == null) {
            ElvanActionCard(
                visible = true,
                title = K.backupRestore.tr(),
                cancelText = K.cancel.tr(),
                confirmText = K.exportBackupTitle.tr(),
                tertiaryText = K.importBackupTitle.tr(),
                onTertiary = { openBackupLauncher.launch(arrayOf("*/*")) },
                onDismissRequest = { showBackupSheet = false },
                onConfirm = {
                    createBackupLauncher.launch(BsnlBackupFileHelper.suggestedFileName())
                },
                colors = colors
            ) {
                Text(
                    text = K.exportBackupDesc.tr() + " • " + K.importBackupDesc.tr(),
                    style = TextStyle(fontFamily = LocalAppFontFamily.current, fontSize = 13.5.sp, lineHeight = 19.sp),
                    color = colors.textSecondary
                )
            }
        }

        val uriToRestore = pendingImportUri
        BsnlPassphraseDialog(
            visible = uriToRestore != null,
            title = K.importBackupTitle.tr(),
            subtitle = K.backupImportFileSubtitle.tr(),
            confirmText = K.save.tr(),
            passphrase = importPass,
            onPassphraseChange = { importPass = it; importErr = null },
            errorText = importErr,
            onDismissRequest = { pendingImportUri = null; showBackupSheet = false },
            onConfirm = {
                if (uriToRestore == null) return@BsnlPassphraseDialog
                if (importPass.length < 4) {
                    importErr = K.passphraseHint.trStatic()
                    return@BsnlPassphraseDialog
                }
                try {
                    val raw = BsnlBackupFileHelper.readFromUri(ctx, uriToRestore)
                    val restored = BsnlBackupFileHelper.parseBackupFileContent(raw, importPass, config)
                    onSaveConfig(restored, true)
                    ElvanSnackbar.show(K.backupRestored.trStatic())
                    pendingImportUri = null
                    showBackupSheet = false
                } catch (_: Exception) {
                    importErr = K.backupFailed.trStatic()
                }
            },
            colors = colors
        )
    }
}

@Composable
private fun HomeScreen(
    snapshot: IraSipSnapshot,
    engineEnabled: Boolean,
    config: IraSipConfig,
    acctEnabled: Boolean,
    colors: ShellColors,
    onRequestToggle: (Boolean) -> Unit,
    onManualRegister: () -> Unit,
    onOpenCallingAccounts: () -> Unit,
    onOpenServer: () -> Unit,
    onOpenUsername: () -> Unit,
    onOpenPassword: () -> Unit,
    onReregister: () -> Unit,
    onSaveConfig: (IraSipConfig) -> Unit,
    onOpenRecording: () -> Unit,
    onOpenAudioCalling: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenAbout: () -> Unit,
    onSyncNow: () -> Unit,
    onEditRtdbUrl: () -> Unit,
    onRequestSignOut: () -> Unit,
    searchHidden: Boolean,
    onOpenSearch: () -> Unit,
    onVoiceSearch: (String) -> Unit
) {
    val scrollState = rememberLazyListState()
    val ff = LocalAppFontFamily.current

    val regColor = when {
        !engineEnabled -> colors.textSecondary
        snapshot.regState == IraRegState.REGISTERED -> colors.success
        snapshot.regState == IraRegState.REGISTERING -> colors.itemColor
        snapshot.regState == IraRegState.IDLE -> colors.textSecondary
        else -> colors.danger
    }
    val otherPhone = if (BuildConfig.HAS_FIREBASE) IraAuthManager.activeOtherDeviceName else null
    val regBadge = if (!engineEnabled) "OFF" else snapshot.regMessage
    val regSub = when {
        !engineEnabled && !otherPhone.isNullOrBlank() -> K.activeOnOtherPhone.tr(otherPhone)
        !engineEnabled -> K.safeOtherPhone.tr()
        else -> "${snapshot.wifiStatus}${if (snapshot.lastRegRttMs >= 0) " • ${snapshot.lastRegRttMs} ms" else ""}"
    }

    val recSub = if (config.autoRecordCalls) {
        val fmt = if (config.recordFormat == com.iraparthasarathy.sip.IraRecordFormat.M4A) "M4A" else "WAV"
        val ch = if (config.recordStereo) "Stereo" else "Mono"
        val wipe = if (config.recordingAutoDeleteDays > 0) "${config.recordingAutoDeleteDays}d" else "∞"
        "$ch $fmt • $wipe"
    } else {
        K.off.tr()
    }

    val updateBanner = if (BuildConfig.HAS_IN_APP_UPDATER) rememberAppUpdateBanner() else null
    val activeBanners = remember(updateBanner) { listOfNotNull(updateBanner) }

    ElvanShell(
        scrollState = scrollState,
        title = K.appName.tr(),
        banners = activeBanners,
        showNavbar = false,
        hasFloatingBar = true,
        floatingBar = {
            FloatingSearchPill(
                colors = colors,
                onVoice = onVoiceSearch,
                hidden = searchHidden,
                onClick = onOpenSearch
            )
        }
    ) {
        ElvanLazyColumn(
            state = scrollState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.ContentPadding,
                end = Dimens.ContentPadding,
                bottom = Dimens.SubpageContentPaddingBottom + 72.dp
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
        ) {
            item(key = "shell_top_spacer") {
                Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
            }

            // Top Area: Pure On / Off hero pill ONLY (clean, matching Call recording)
            item(key = "master_pill") {
                ElvanTogglePillCard(
                    title = if (engineEnabled) K.on.tr() else K.off.tr(),
                    trailing = {
                        ElvanSettingsSwitch(
                            checked = engineEnabled,
                            onCheckedChange = onRequestToggle,
                            colors = colors
                        )
                    },
                    onClick = { onRequestToggle(!engineEnabled) },
                    colors = colors
                )
            }

            // Card 1: Status & Calling (dimmed when Off)
            item(key = "sec_status") {
                DisabledSectionBox(enabled = engineEnabled) {
                ElvanSettingsSection(title = K.secStatus.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.CheckCircle,
                        title = K.registration.tr(),
                        description = regSub,
                        onClick = onManualRegister,
                        customTrailing = {
                            Text(
                                text = regBadge,
                                style = TextStyle(fontFamily = ff, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = regColor
                            )
                        },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Call,
                        title = K.callingAccount.tr(),
                        description = if (acctEnabled) K.acctEnabled.tr() else K.acctDisabled.tr(),
                        onClick = onOpenCallingAccounts,
                        colors = colors
                    )
                }
                }
            }

            // Card 2: Calling Features (dimmed when Off)
            item(key = "sec_features") {
                DisabledSectionBox(enabled = engineEnabled) {
                ElvanSettingsSection(title = K.secFeatures.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Mic,
                        title = K.callRecording.tr(),
                        description = recSub,
                        onClick = onOpenRecording,
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Sync,
                        title = K.audioCalling.tr(),
                        description = K.audioCallingDesc.tr(),
                        onClick = onOpenAudioCalling,
                        colors = colors
                    )
                }
                }
            }

            // Card 3: Tools (always enabled — Test line & live logs work even when Off)
            item(key = "sec_tools") {
                ElvanSettingsSection(title = K.secTools.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Tune,
                        title = K.testLine.tr(),
                        description = K.testLineDesc.tr(),
                        onClick = onOpenDiagnostics,
                        colors = colors
                    )
                }
            }

            // Card 4: Accounts (always enabled)
            item(key = "sec_accounts") {
                val acctCtx = LocalContext.current
                ElvanSettingsSection(title = K.secAccounts.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Storage,
                        title = K.sipAccountTitle.tr(),
                        description = config.username.ifBlank { K.notSet.tr() },
                        onClick = { acctCtx.startActivity(Intent(acctCtx, SipAccountActivity::class.java)) },
                        colors = colors
                    )
                    if (BuildConfig.HAS_FIREBASE) {
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Call,
                            title = K.familyDevicesTitle.tr(),
                            description = K.familyDevicesDesc.tr(),
                            onClick = { IraAuthManager.openFamilyDevices(acctCtx) },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        val acctName = IraAuthManager.signedInDisplayName?.takeIf { it.isNotBlank() } ?: K.secCloudAccount.tr()
                        GoogleAccountRow(
                            photoUrl = IraAuthManager.signedInPhotoUrl,
                            title = acctName,
                            description = IraAuthManager.signedInEmail.orEmpty(),
                            onClick = onEditRtdbUrl,
                            colors = colors
                        )
                    }
                }
            }

            // Card 5: Preferences (exact Udukkai Display + Language pair)
            item(key = "sec_preferences") {
                ElvanSettingsSection(title = K.secPreferences.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.LightMode,
                        title = K.display.tr(),
                        description = AppLangStore.displayThemeLabel(),
                        onClick = onOpenDisplay,
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Translate,
                        title = K.languageTitle.trWithLang(AppLangStore.current),
                        description = AppLangStore.current.nativeLabel,
                        onClick = onOpenLanguage,
                        colors = colors
                    )
                }
            }

            // Card 6: About (exact Udukkai SettingsScreenShell.kt — update lives inline inside About app)
            item(key = "sec_about") {
                val aboutCtx = LocalContext.current
                ElvanSettingsSection(title = K.secAbout.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Info,
                        title = K.aboutApp.tr(),
                        description = K.aboutAppDesc.tr(K.appName.tr(), BuildConfig.VERSION_NAME),
                        onClick = { aboutCtx.startActivity(Intent(aboutCtx, AboutAppActivity::class.java)) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.BusinessCenter,
                        title = K.elvanNavil.tr(),
                        description = K.elvanNavilDesc.tr(),
                        onClick = { aboutCtx.startActivity(Intent(aboutCtx, AboutDeveloperActivity::class.java)) },
                        colors = colors
                    )
                }
            }

            // Card 7: Legal (flattened directly like Udukkai SettingsScreenShell.kt)
            item(key = "sec_legal") {
                val legalCtx = LocalContext.current
                ElvanSettingsSection(title = K.legalSection.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Lock,
                        title = K.privacyPolicy.tr(),
                        description = K.privacyPolicyHint.tr(),
                        onClick = { legalCtx.startActivity(Intent(legalCtx, PrivacyActivity::class.java)) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Description,
                        title = K.termsOfUse.tr(),
                        description = K.termsOfUseHint.tr(),
                        onClick = { legalCtx.startActivity(Intent(legalCtx, TermsActivity::class.java)) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Code,
                        title = K.openSourceLicences.tr(),
                        description = K.openSourceLicencesHint.tr(),
                        onClick = { legalCtx.startActivity(Intent(legalCtx, LicencesActivity::class.java)) },
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
internal fun LanguageSettingsPage(
    onBack: () -> Unit,
    colors: ShellColors
) {
    val ctx = LocalContext.current
    val scrollState = rememberLazyListState()
    val ff = LocalAppFontFamily.current
    val current = AppLangStore.current

    ElvanShell(
        scrollState = scrollState,
        title = K.languageTitle.trWithLang(current),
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
            item(key = "lang_list") {
                ElvanSettingsSection(colors = colors) {
                    ElvanRadioSettingsRow(
                        title = K.deviceLanguage.trWithLang(current),
                        description = K.deviceLanguageDescAuto.trWithLang(current, if (AppLang.fromDeviceLocale() == AppLang.TAMIL) "தமிழ்" else "English"),
                        value = AppLang.SYSTEM,
                        groupValue = current,
                        onSelected = { AppLangStore.setLanguage(ctx, it) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanRadioSettingsRow(
                        title = "தமிழ்",
                        description = K.langTamilDesc.trWithLang(current),
                        value = AppLang.TAMIL,
                        groupValue = current,
                        onSelected = { AppLangStore.setLanguage(ctx, it) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanRadioSettingsRow(
                        title = "Thamizh",
                        description = K.langTamilLatinDesc.trWithLang(current),
                        value = AppLang.TAMIL_LATIN,
                        groupValue = current,
                        onSelected = { AppLangStore.setLanguage(ctx, it) },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanRadioSettingsRow(
                        title = "English",
                        description = K.langEnglishDesc.trWithLang(current),
                        value = AppLang.ENGLISH,
                        groupValue = current,
                        onSelected = { AppLangStore.setLanguage(ctx, it) },
                        colors = colors
                    )
                }
            }
            item(key = "lang_info") {
                Text(
                    text = K.languageInfo.tr(),
                    style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.textPrimary.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun AboutHubPage(
    onBack: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenDev: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenLicences: () -> Unit,
    colors: ShellColors
) {
    val scrollState = rememberLazyListState()
    ElvanShell(
        scrollState = scrollState,
        title = K.about.tr(),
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
            item(key = "about_items") {
                ElvanSettingsSection(colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Info,
                        title = K.aboutApp.tr(),
                        description = "v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE} • ${IraBsnlPreset.ENGINE_CODENAME} v${IraBsnlPreset.ENGINE_VERSION}",
                        onClick = onOpenApp,
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.BusinessCenter,
                        title = K.elvanNavil.tr(),
                        description = K.elvanNavilDesc.tr(),
                        onClick = onOpenDev,
                        colors = colors
                    )
                }
            }
            item(key = "about_legal") {
                ElvanSettingsSection(title = K.legalSection.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Lock,
                        title = K.privacyPolicy.tr(),
                        description = K.privacyPolicyHint.tr(),
                        onClick = onOpenPrivacy,
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Description,
                        title = K.termsOfUse.tr(),
                        description = K.termsOfUseHint.tr(),
                        onClick = onOpenTerms,
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Code,
                        title = K.openSourceLicences.tr(),
                        description = K.openSourceLicencesHint.tr(),
                        onClick = onOpenLicences,
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
internal fun AboutAppPage(
    onBack: () -> Unit,
    colors: ShellColors
) {
    val scrollState = rememberLazyListState()
    val ff = LocalAppFontFamily.current
    val scope = rememberCoroutineScope()
    var taps by remember { mutableIntStateOf(0) }
    val spin = remember { Animatable(0f) }

    ElvanShell(
        scrollState = scrollState,
        title = K.aboutApp.tr(),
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

            item(key = "app_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .graphicsLayer { rotationZ = spin.value }
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF13E348),
                                        Color(0xFF0EBB4D),
                                        Color(0xFF0B9B4F)
                                    )
                                )
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                taps++
                                scope.launch {
                                    spin.animateTo(
                                        spin.value + 360f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                                if (taps % 7 == 0) ElvanSnackbar.show(K.mantraToast.trStatic())
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val sheenGrad = Brush.linearGradient(
                            listOf(Color.White, Color(0xFFE9F9EE), Color(0xFFC2EDD0))
                        )
                        Icon(
                            imageVector = ComposeSymbols.RoundedFilled.Dialer_sip,
                            contentDescription = K.appName.tr(),
                            tint = Color.White,
                            modifier = Modifier
                                .size(50.dp)
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithCache {
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(sheenGrad, blendMode = BlendMode.SrcAtop)
                                    }
                                }
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = K.appName.tr(),
                        style = TextStyle(fontFamily = ff, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = TextStyle(fontFamily = ff, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        color = colors.textSecondary.copy(alpha = 0.7f)
                    )
                }
            }

            if (BuildConfig.HAS_IN_APP_UPDATER) {
                item(key = "about_software_update_section") {
                    PlatformUpdateSection(colors = colors)
                }
            }

            item(key = "app_details") {
                ElvanSettingsSection(title = K.appDetails.tr(), colors = colors) {
                    StaticInfoRow(MaterialSymbols.Rounded.Info, K.version.tr(), BuildConfig.VERSION_NAME, colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Code, K.buildNumber.tr(), BuildConfig.VERSION_CODE.toString(), colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Tune, K.engineVersion.tr(), "${IraBsnlPreset.ENGINE_CODENAME} v${IraBsnlPreset.ENGINE_VERSION}", colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Download, K.packageName.tr(), LocalContext.current.packageName, colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Sync, K.appSource.tr(), AppLangStore.distLabel(), colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Person, K.madeBy.tr(), K.companyName.tr(), colors)
                }
            }

            item(key = "what_it_does") {
                ElvanSettingsSection(title = K.whatItDoes.tr(), colors = colors) {
                    StaticInfoRow(MaterialSymbols.Rounded.Call, K.feat1Title.tr(), K.feat1Desc.tr(), colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.AutoAwesome, K.feat2Title.tr(), K.feat2Desc.tr(), colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Numbers, K.feat3Title.tr(), K.feat3Desc.tr(), colors)
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(MaterialSymbols.Rounded.Mic, K.feat4Title.tr(), K.feat4Desc.tr(), colors)
                }
            }
        }
    }
}

@Composable
internal fun AboutDeveloperPage(
    onBack: () -> Unit,
    colors: ShellColors
) {
    val scrollState = rememberLazyListState()
    val ff = LocalAppFontFamily.current
    val uriHandler = LocalUriHandler.current
    val brandName = "IraPs Ondru"

    ElvanShell(
        scrollState = scrollState,
        title = K.elvanNavil.tr(),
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

            item(key = "brand_hero") {
                ElvanSettingsSection(colors = colors) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = brandName,
                            style = TextStyle(fontFamily = ff, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.textPrimary.copy(alpha = 0.08f))
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "IraPs • Ondru UI",
                                style = TextStyle(fontFamily = ff, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            item(key = "credits") {
                ElvanSettingsSection(title = K.credits.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Person,
                        title = K.designedBuiltBy.tr(),
                        description = K.makerName.tr(),
                        onClick = { uriHandler.openUri("https://jaiprakashpartha.vercel.app/") },
                        colors = colors
                    )
                }
            }

            item(key = "contact") {
                ElvanSettingsSection(title = K.contactSection.tr(), colors = colors) {
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Email,
                        title = K.email.tr(),
                        description = "elvanpartha@gmail.com",
                        onClick = { uriHandler.openUri("mailto:elvanpartha@gmail.com") },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Person,
                        title = "LinkedIn",
                        description = "linkedin.com/in/elvanparthasarathy",
                        onClick = { uriHandler.openUri("https://www.linkedin.com/in/elvanparthasarathy") },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    ElvanSettingsRow(
                        icon = MaterialSymbols.Rounded.Code,
                        title = "GitHub",
                        description = "github.com/elvanparthasarathy",
                        onClick = { uriHandler.openUri("https://github.com/elvanparthasarathy") },
                        colors = colors
                    )
                    ElvanSettingsDivider(colors = colors)
                    StaticInfoRow(
                        MaterialSymbols.Rounded.LocationOn,
                        K.location.tr(),
                        K.chennaiTn.tr(),
                        colors
                    )
                }
            }
        }
    }
}

@Composable
internal fun ElvanTogglePillCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    colors: ShellColors = rememberShellColors()
) {
    val ff = LocalAppFontFamily.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ShellDefaults.ripple(colors, bounded = true),
                onClick = onClick
            ),
        shape = RoundedCornerShape(999.dp),
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(start = 24.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = ff,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                Spacer(modifier = Modifier.width(12.dp))
                trailing()
            }
        }
    }
}

@Composable
internal fun GoogleAccountRow(
    photoUrl: String?,
    title: String,
    description: String,
    onClick: () -> Unit,
    colors: ShellColors
) {
    val ff = LocalAppFontFamily.current
    val rippleColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(color = rippleColor, bounded = true),
                onClick = onClick
            ),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoogleAvatar(
                photoUrl = photoUrl,
                displayName = title,
                colors = colors,
                size = 38.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 17.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = MaterialSymbols.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun DisabledSectionBox(
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .then(if (!enabled) Modifier.clearAndSetSemantics { disabled() } else Modifier)
    ) {
        content()
        if (!enabled) {
            // Consumes taps only so vertical scrolling through the list keeps working smoothly.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
        }
    }
}

@Composable
internal fun StaticInfoRow(icon: ImageVector, title: String, description: String, colors: ShellColors) {
    ElvanSettingsRow(
        icon = icon,
        title = title,
        description = description,
        onClick = {},
        customTrailing = {},
        colors = colors
    )
}

@Composable
private fun SheetSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: ShellColors
) {
    ElvanSettingsRow(
        title = title,
        onClick = { onCheckedChange(!checked) },
        customTrailing = {
            ElvanSettingsSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = colors
            )
        },
        colors = colors
    )
}

@Composable
internal fun NavilField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    colors: ShellColors
) {
    val ff = LocalAppFontFamily.current
    Column(modifier = Modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = ff,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.3.sp
                ),
                color = colors.textPrimary.copy(alpha = 0.55f),
                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(100.dp))
                .background(colors.iconBg)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(fontFamily = ff, fontSize = 15.sp),
                        color = colors.textSecondary
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = ff, fontSize = 15.sp, color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.link),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
    }
}
