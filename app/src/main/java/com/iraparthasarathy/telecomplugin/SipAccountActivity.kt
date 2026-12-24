package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanActionCard
import com.elvan.navil.ElvanAuthTextField
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanPill
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors

/**
 * Unified SIP Account settings screen using exact Udukkai / Ondru UI components:
 * - Standard `ElvanShell` collapsible settings header
 * - Pill-shaped `ElvanAuthTextField` (`RoundedCornerShape(50)`) inputs for all SIP fields
 * - Backup / Restore row in `ElvanSettingsSection`
 * - Floating pill `Cancel` / `Save` bottom action bar (`ElvanPill`)
 */
class SipAccountActivity : BaseElvanSubActivity() {

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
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
                errorText = K.sipServerRequired.trStatic()
                return
            }
            if (p !in 1..65535) {
                errorText = K.sipPortInvalid.trStatic()
                return
            }
            if (u.isEmpty()) {
                errorText = K.sipUsernameRequired.trStatic()
                return
            }
            if (pw.isEmpty()) {
                errorText = K.passwordRequired.trStatic()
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
            ElvanSnackbar.show(K.sipSavedToast.trStatic())
            onBack()
        }

        Box(modifier = Modifier.fillMaxSize()) {
            ElvanShell(
                scrollState = scrollState,
                title = K.sipAccountTitle.tr(),
                showNavbar = false,
                onBack = onBack
            ) {
                ElvanLazyColumn(
                    state = scrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        start = Dimens.ContentPadding,
                        end = Dimens.ContentPadding,
                        bottom = Dimens.SubpageContentPaddingBottom + 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
                ) {
                    item(key = "shell_top_spacer") {
                        Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                    }

                    item(key = "sip_subtitle") {
                        Text(
                            text = K.sipAccountSubtitle.tr(),
                            style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 13.5.sp, lineHeight = 19.sp),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    item(key = "sip_fields") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ElvanAuthTextField(
                                value = server,
                                onValueChange = { server = it; errorText = null },
                                placeholder = K.serverHint.tr(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                                colors = colors
                            )
                            ElvanAuthTextField(
                                value = port,
                                onValueChange = { port = it.filter(Char::isDigit).take(5); errorText = null },
                                placeholder = K.portHint.tr(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                colors = colors
                            )
                            ElvanAuthTextField(
                                value = username,
                                onValueChange = { username = it; errorText = null },
                                placeholder = K.username.tr(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
                                colors = colors
                            )
                            ElvanAuthTextField(
                                value = password,
                                onValueChange = { password = it; errorText = null },
                                placeholder = K.password.tr(),
                                isPassword = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { saveAll() }),
                                colors = colors
                            )
                            if (errorText != null) {
                                Text(
                                    text = errorText!!,
                                    color = colors.danger,
                                    style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 13.sp, lineHeight = 18.sp),
                                    modifier = Modifier.padding(start = 16.dp)
                                )
                            }
                        }
                    }

                    item(key = "sip_backup") {
                        ElvanSettingsSection(title = K.secTools.tr(), colors = colors) {
                            ElvanSettingsRow(
                                icon = MaterialSymbols.Rounded.Lock,
                                title = K.backupRestore.tr(),
                                description = K.backupRestoreDesc.tr(),
                                onClick = { showBackupSheet = true },
                                colors = colors
                            )
                        }
                    }
                }
            }

            // Udukkai-style floating pill Save / Cancel bottom action bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                ElvanPill(
                    liftProgress = 1f,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = K.cancel.tr(),
                                style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent)
                                .clickable { saveAll() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = K.save.tr(),
                                style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                color = if (colors.isDark) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }

        if (showBackupSheet) {
            var modeExport by remember { mutableStateOf(true) }
            var pass by remember { mutableStateOf("") }
            var code by remember { mutableStateOf("") }
            ElvanActionCard(
                visible = true,
                title = K.backupRestore.tr(),
                cancelText = K.cancel.tr(),
                confirmText = if (modeExport) K.copy.tr() else K.save.tr(),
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
                            ElvanSnackbar.show(K.backupCopied.trStatic())
                            showBackupSheet = false
                        } catch (_: Exception) {
                            ElvanSnackbar.show(K.passphraseHint.trStatic())
                        }
                    } else {
                        try {
                            val restored = com.iraparthasarathy.sip.IraSecretBox.importBackup(code, pass, cur)
                            server = restored.server
                            port = restored.port.toString()
                            username = restored.username
                            password = restored.password
                            ElvanSnackbar.show(K.backupRestored.trStatic())
                            showBackupSheet = false
                        } catch (_: Exception) {
                            ElvanSnackbar.show(K.backupFailed.trStatic())
                        }
                    }
                },
                colors = colors
            ) {
                ElvanAuthTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    placeholder = K.passphraseHint.tr(),
                    isPassword = true,
                    colors = colors
                )
                if (!modeExport) {
                    Spacer(Modifier.height(10.dp))
                    ElvanAuthTextField(
                        value = code,
                        onValueChange = { code = it },
                        placeholder = K.backupCodeHint.tr(),
                        colors = colors
                    )
                }
            }
        }
    }
}
