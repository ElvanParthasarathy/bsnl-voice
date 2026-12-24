package com.iraparthasarathy.telecomplugin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.ElvanSettingsAnimatedExpand
import com.elvan.navil.ElvanSettingsDisplayRow
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsEditContainer
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanSettingsTextField
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.iraparthasarathy.sip.IraSipConfig
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic

/**
 * SIP Account settings matching Udukkai's `BankSettingsScreen.kt` 1:1:
 * - Every field (`SIP Server & Port`, `Username`, `Password`) shows as a clean read-only row
 *   with a circular Edit pencil button on the right.
 * - Tapping Edit smoothly expands an inline `ElvanSettingsEditContainer` with labeled
 *   `ElvanSettingsTextField` inputs (label ABOVE every field!) and `Cancel` / `Save` lane.
 * - Single-file smart Backup & Restore (save ONE `.bsnlbak` file / restore via normal file picker).
 */
class SipAccountActivity : BaseElvanSubActivity() {

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        var cfg by remember { mutableStateOf(IraPluginHost.store.load()) }

        var editingSection by remember { mutableStateOf<String?>(null) }
        var draftServer by remember { mutableStateOf("") }
        var draftPort by remember { mutableStateOf("5060") }
        var draftUser by remember { mutableStateOf("") }
        var draftPass by remember { mutableStateOf("") }
        var showDraftPass by remember { mutableStateOf(false) }
        var errorText by remember { mutableStateOf<String?>(null) }

        // Single-file Backup & Restore dialog states
        var showExportDialog by remember { mutableStateOf(false) }
        var exportPass by remember { mutableStateOf("") }
        var exportError by remember { mutableStateOf<String?>(null) }

        var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
        var importPass by remember { mutableStateOf("") }
        var importError by remember { mutableStateOf<String?>(null) }

        fun persist(updated: IraSipConfig, reregister: Boolean = true) {
            val withDefaults = IraPluginHost.applyLockedDefaults(updated)
            IraPluginHost.store.save(withDefaults)
            cfg = withDefaults
            IraPluginHost.registerPhoneAccount()
            IraPluginHost.engine.configure(withDefaults, reregisterIfRunning = false)
            if (BuildConfig.HAS_FIREBASE && withDefaults.isConfigured) {
                IraAuthManager.pushSharedConfig(withDefaults)
            }
            if (reregister && IraPluginHost.engineEnabled && withDefaults.isConfigured) {
                IraPluginHost.engine.register("sip-account-saved")
            }
            ElvanSnackbar.show(K.sipSavedToast.trStatic())
        }

        val createBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            try {
                val content = BsnlBackupFileHelper.buildBackupFileContent(cfg, exportPass)
                BsnlBackupFileHelper.writeToUri(ctx, uri, content)
                exportPass = ""
                ElvanSnackbar.show(K.backupSavedFile.trStatic())
            } catch (_: Exception) {
                ElvanSnackbar.show(K.backupFailed.trStatic())
            }
        }

        val openBackupLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            importPass = ""
            importError = null
            pendingImportUri = uri
        }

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
                    bottom = Dimens.SubpageContentPaddingBottom
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.SectionSpacing)
            ) {
                item(key = "shell_top_spacer") {
                    Spacer(modifier = Modifier.height(LocalElvanTopSpacerHeight.current))
                }

                item(key = "sip_fields") {
                    ElvanSettingsSection(colors = colors) {
                        // 1. SIP Server & Port
                        val serverSummary = if (cfg.server.isNotBlank()) "${cfg.server}:${if (cfg.port > 0) cfg.port else 5060}" else ""
                        ElvanSettingsAnimatedExpand(
                            isEditing = editingSection == "server",
                            displayContent = {
                                ElvanSettingsDisplayRow(
                                    title = K.serverAndPort.tr(),
                                    primaryValue = serverSummary,
                                    onEdit = {
                                        draftServer = cfg.server
                                        draftPort = if (cfg.port > 0) cfg.port.toString() else "5060"
                                        errorText = null
                                        editingSection = "server"
                                    },
                                    colors = colors
                                )
                            },
                            editContent = {
                                ElvanSettingsEditContainer(
                                    title = K.serverAndPort.tr(),
                                    cancelText = K.cancel.tr(),
                                    saveText = K.save.tr(),
                                    onCancel = { editingSection = null; errorText = null },
                                    onSave = {
                                        val s = draftServer.trim()
                                        val p = draftPort.trim().toIntOrNull() ?: 5060
                                        if (s.isEmpty()) {
                                            errorText = K.sipServerRequired.trStatic()
                                            return@ElvanSettingsEditContainer
                                        }
                                        if (p !in 1..65535) {
                                            errorText = K.sipPortInvalid.trStatic()
                                            return@ElvanSettingsEditContainer
                                        }
                                        errorText = null
                                        editingSection = null
                                        persist(cfg.copy(server = s, port = p, domain = s, outboundProxy = s, outboundProxyPort = p))
                                    },
                                    colors = colors
                                ) {
                                    ElvanSettingsTextField(
                                        label = K.serverLabel.tr(),
                                        value = draftServer,
                                        onValueChange = { draftServer = it; errorText = null },
                                        placeholder = K.serverHint.tr(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                                        colors = colors
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    ElvanSettingsTextField(
                                        label = K.portLabel.tr(),
                                        value = draftPort,
                                        onValueChange = { draftPort = it.filter(Char::isDigit).take(5); errorText = null },
                                        placeholder = K.portHint.tr(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                        maxLength = 5,
                                        colors = colors
                                    )
                                    errorText?.let {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = it,
                                            color = colors.danger,
                                            style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 12.5.sp),
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        )
                        ElvanSettingsDivider(colors = colors)

                        // 2. Username
                        ElvanSettingsAnimatedExpand(
                            isEditing = editingSection == "username",
                            displayContent = {
                                ElvanSettingsDisplayRow(
                                    title = K.username.tr(),
                                    primaryValue = cfg.username,
                                    onEdit = {
                                        draftUser = cfg.username
                                        errorText = null
                                        editingSection = "username"
                                    },
                                    colors = colors
                                )
                            },
                            editContent = {
                                ElvanSettingsEditContainer(
                                    title = K.username.tr(),
                                    cancelText = K.cancel.tr(),
                                    saveText = K.save.tr(),
                                    onCancel = { editingSection = null; errorText = null },
                                    onSave = {
                                        val u = draftUser.trim()
                                        if (u.isEmpty()) {
                                            errorText = K.sipUsernameRequired.trStatic()
                                            return@ElvanSettingsEditContainer
                                        }
                                        errorText = null
                                        editingSection = null
                                        persist(cfg.copy(username = u, authUsername = u))
                                    },
                                    colors = colors
                                ) {
                                    ElvanSettingsTextField(
                                        label = K.username.tr(),
                                        value = draftUser,
                                        onValueChange = { draftUser = it; errorText = null },
                                        placeholder = K.username.tr(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                                        colors = colors
                                    )
                                    errorText?.let {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = it,
                                            color = colors.danger,
                                            style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 12.5.sp),
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        )
                        ElvanSettingsDivider(colors = colors)

                        // 3. Password (masked display, Keystore AES-256 note)
                        ElvanSettingsAnimatedExpand(
                            isEditing = editingSection == "password",
                            displayContent = {
                                ElvanSettingsDisplayRow(
                                    title = K.password.tr(),
                                    primaryValue = if (cfg.password.isNotEmpty()) "••••••••" else "",
                                    secondaryValue = K.passwordEncrypted.tr(),
                                    onEdit = {
                                        draftPass = cfg.password
                                        showDraftPass = false
                                        errorText = null
                                        editingSection = "password"
                                    },
                                    colors = colors
                                )
                            },
                            editContent = {
                                ElvanSettingsEditContainer(
                                    title = K.password.tr(),
                                    cancelText = K.cancel.tr(),
                                    saveText = K.save.tr(),
                                    onCancel = { editingSection = null; errorText = null },
                                    onSave = {
                                        if (draftPass.isEmpty()) {
                                            errorText = K.passwordRequired.trStatic()
                                            return@ElvanSettingsEditContainer
                                        }
                                        errorText = null
                                        editingSection = null
                                        persist(cfg.copy(password = draftPass))
                                    },
                                    colors = colors
                                ) {
                                    ElvanSettingsTextField(
                                        label = K.password.tr(),
                                        value = draftPass,
                                        onValueChange = { draftPass = it; errorText = null },
                                        placeholder = K.password.tr(),
                                        visualTransformation = if (showDraftPass) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                        trailingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { showDraftPass = !showDraftPass },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (showDraftPass) MaterialSymbols.Rounded.VisibilityOff else MaterialSymbols.Rounded.Visibility,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        colors = colors
                                    )
                                    errorText?.let {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = it,
                                            color = colors.danger,
                                            style = TextStyle(fontFamily = ElvanSansFontFamily, fontSize = 12.5.sp),
                                            modifier = Modifier.padding(start = 12.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }

                // Smart single-file Backup & Restore card (matching Udukkai Storage & Backup)
                item(key = "sip_backup_card") {
                    ElvanSettingsSection(title = K.backupRestore.tr(), colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.CloudUpload,
                            title = K.exportBackupTitle.tr(),
                            description = K.exportBackupDesc.tr(),
                            onClick = {
                                exportPass = ""
                                exportError = null
                                showExportDialog = true
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Restore,
                            title = K.importBackupTitle.tr(),
                            description = K.importBackupDesc.tr(),
                            onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                            colors = colors
                        )
                    }
                }
            }
        }

        BsnlPassphraseDialog(
            visible = showExportDialog,
            title = K.exportBackupTitle.tr(),
            subtitle = K.backupSaveFileSubtitle.tr(),
            confirmText = K.save.tr(),
            passphrase = exportPass,
            onPassphraseChange = { exportPass = it; exportError = null },
            errorText = exportError,
            onDismissRequest = { showExportDialog = false },
            onConfirm = {
                if (exportPass.length < 4) {
                    exportError = K.passphraseHint.trStatic()
                    return@BsnlPassphraseDialog
                }
                showExportDialog = false
                createBackupLauncher.launch(BsnlBackupFileHelper.suggestedFileName())
            },
            colors = colors
        )

        val importUri = pendingImportUri
        BsnlPassphraseDialog(
            visible = importUri != null,
            title = K.importBackupTitle.tr(),
            subtitle = K.backupImportFileSubtitle.tr(),
            confirmText = K.save.tr(),
            passphrase = importPass,
            onPassphraseChange = { importPass = it; importError = null },
            errorText = importError,
            onDismissRequest = { pendingImportUri = null },
            onConfirm = {
                if (importUri == null) return@BsnlPassphraseDialog
                if (importPass.length < 4) {
                    importError = K.passphraseHint.trStatic()
                    return@BsnlPassphraseDialog
                }
                try {
                    val raw = BsnlBackupFileHelper.readFromUri(ctx, importUri)
                    val restored = BsnlBackupFileHelper.parseBackupFileContent(raw, importPass, cfg)
                    persist(restored, reregister = true)
                    pendingImportUri = null
                    ElvanSnackbar.show(K.backupRestored.trStatic())
                } catch (_: Exception) {
                    importError = K.backupFailed.trStatic()
                }
            },
            colors = colors
        )
    }
}
