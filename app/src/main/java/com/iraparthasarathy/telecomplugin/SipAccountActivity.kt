package com.iraparthasarathy.telecomplugin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.materialsymbols.MaterialSymbols as ComposeSymbols
import com.composables.icons.materialsymbols.roundedfilled.Dialer_sip
import com.elvan.navil.ElvanActionCard
import com.elvan.navil.ElvanPill
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.ElvanTopBarIconButton
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.iraparthasarathy.sip.IraBsnlPreset

/**
 * Unified SIP Account settings screen matching the Login screen design:
 * - All fields together at top (SIP server, Port, Username, Password with show/hide toggle)
 * - Clean inline validation error line
 * - Backup / restore shortcut right below
 * - Primary Save pill button pinned cleanly at the bottom (single atomic save — no popup loops!)
 */
class SipAccountActivity : BaseElvanSubActivity() {

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val initial = remember { IraPluginHost.store.load() }

        var server by remember { mutableStateOf(initial.server) }
        var port by remember { mutableStateOf(if (initial.port > 0) initial.port.toString() else "5060") }
        var username by remember { mutableStateOf(initial.username) }
        var password by remember { mutableStateOf(initial.password) }
        var errorText by remember { mutableStateOf<String?>(null) }
        var showBackupSheet by remember { mutableStateOf(false) }

        fun saveAll() {
            val s = server.trim()
            val p = port.trim().toIntOrNull() ?: 5060
            val u = username.trim()
            val pw = password

            if (s.isEmpty()) {
                errorText = S.sipServerRequired
                return
            }
            if (p !in 1..65535) {
                errorText = S.sipPortInvalid
                return
            }
            if (u.isEmpty()) {
                errorText = S.sipUsernameRequired
                return
            }
            if (pw.isEmpty()) {
                errorText = S.passwordRequired
                return
            }

            errorText = null
            val current = IraPluginHost.store.load()
            val updated = IraPluginHost.applyLockedDefaults(
                current.copy(
                    server = s,
                    port = p,
                    domain = s,
                    outboundProxy = s,
                    outboundProxyPort = p,
                    username = u,
                    authUsername = u,
                    password = pw
                )
            )
            IraPluginHost.store.save(updated)
            IraPluginHost.registerPhoneAccount()
            IraPluginHost.engine.configure(updated, reregisterIfRunning = false)
            if (BuildConfig.HAS_FIREBASE && updated.isConfigured) {
                IraAuthManager.pushSharedConfig(updated)
            }
            if (IraPluginHost.engineEnabled && updated.isConfigured) {
                IraPluginHost.engine.register("sip-account-saved")
            }
            ElvanSnackbar.show(S.sipSavedToast)
            onBack()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Scrollable content area with header + all SIP fields
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 72.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val greenGrad = Brush.verticalGradient(
                        listOf(Color(0xFF13E348), Color(0xFF0EBB4D), Color(0xFF0B9B4F))
                    )
                    val sheenGrad = Brush.linearGradient(
                        listOf(Color.White, Color(0xFFE9F9EE), Color(0xFFC2EDD0))
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(greenGrad),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ComposeSymbols.RoundedFilled.Dialer_sip,
                            contentDescription = S.sipAccountTitle,
                            tint = Color.White,
                            modifier = Modifier
                                .size(38.dp)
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
                        text = S.sipAccountTitle,
                        style = TextStyle(
                            fontFamily = ElvanSansFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 29.sp
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = S.sipAccountSubtitle,
                        style = TextStyle(
                            fontFamily = ElvanSansFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        ),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SipLoginField(
                            value = server,
                            onValueChange = { server = it; errorText = null },
                            placeholder = S.serverHint,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Next,
                            colors = colors,
                            modifier = Modifier.weight(1f)
                        )
                        SipLoginField(
                            value = port,
                            onValueChange = { port = it.filter(Char::isDigit).take(5); errorText = null },
                            placeholder = "5060",
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                            colors = colors,
                            modifier = Modifier.width(104.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    SipLoginField(
                        value = username,
                        onValueChange = { username = it; errorText = null },
                        placeholder = S.username,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(14.dp))

                    SipLoginField(
                        value = password,
                        onValueChange = { password = it; errorText = null },
                        placeholder = S.password,
                        isPassword = true,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        onDone = { saveAll() },
                        colors = colors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            color = colors.danger,
                            style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 13.sp, lineHeight = 18.sp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 10.dp)
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = S.backupRestore,
                        style = TextStyle(
                            fontFamily = ElvanSansFontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color(0xFF0072DE),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showBackupSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                // Pinned bottom Save pill button (matches Login / Continue button)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 14.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0072DE))
                        .clickable { saveAll() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = S.save,
                        style = TextStyle(
                            fontFamily = ElvanSansFontFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }

            // Floating top-left back pill (exact AccountActivities / ChangePassword style)
            ElvanPill(
                liftProgress = 1f,
                colors = colors,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 8.dp)
                    .size(50.dp)
            ) {
                ElvanTopBarIconButton(onClick = onBack, size = 50.dp) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.ArrowBack,
                        contentDescription = S.close,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (showBackupSheet) {
            var modeExport by remember { mutableStateOf(true) }
            var pass by remember { mutableStateOf("") }
            var code by remember { mutableStateOf("") }
            ElvanActionCard(
                visible = true,
                title = S.backupRestore,
                cancelText = S.cancel,
                confirmText = if (modeExport) S.copy else S.save,
                tertiaryText = if (modeExport) "Import" else "Export",
                onTertiary = { modeExport = !modeExport },
                onDismissRequest = { showBackupSheet = false },
                onConfirm = {
                    val cur = IraPluginHost.store.load().copy(
                        server = server.trim(),
                        port = port.trim().toIntOrNull() ?: 5060,
                        username = username.trim(),
                        password = password
                    )
                    if (modeExport) {
                        try {
                            val enc = com.iraparthasarathy.sip.IraSecretBox.exportBackup(cur, pass)
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("BSNL Voice Backup", enc))
                            ElvanSnackbar.show(S.backupCopied)
                            showBackupSheet = false
                        } catch (_: Exception) {
                            ElvanSnackbar.show(S.passphraseHint)
                        }
                    } else {
                        try {
                            val restored = com.iraparthasarathy.sip.IraSecretBox.importBackup(code, pass, cur)
                            server = restored.server
                            port = restored.port.toString()
                            username = restored.username
                            password = restored.password
                            ElvanSnackbar.show(S.backupRestored)
                            showBackupSheet = false
                        } catch (_: Exception) {
                            ElvanSnackbar.show(S.backupFailed)
                        }
                    }
                },
                colors = colors
            ) {
                NavilField(
                    value = pass,
                    onValueChange = { pass = it },
                    placeholder = S.passphraseHint,
                    isPassword = true,
                    colors = colors
                )
                if (!modeExport) {
                    Spacer(Modifier.height(10.dp))
                    NavilField(
                        value = code,
                        onValueChange = { code = it },
                        placeholder = S.backupCodeHint,
                        colors = colors
                    )
                }
            }
        }
    }
}

@Composable
private fun SipLoginField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    onDone: (() -> Unit)? = null,
    colors: ShellColors,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                placeholder,
                style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 15.sp),
                color = colors.textSecondary
            )
        },
        singleLine = true,
        visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) MaterialSymbols.Rounded.Visibility else MaterialSymbols.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = colors.textSecondary
                    )
                }
            }
        } else null,
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.9f else 0.95f),
            unfocusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.9f else 0.95f),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            cursorColor = Color(0xFF0072DE)
        ),
        modifier = modifier
    )
}
