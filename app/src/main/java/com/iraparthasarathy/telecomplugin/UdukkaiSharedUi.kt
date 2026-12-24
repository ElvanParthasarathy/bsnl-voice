package com.iraparthasarathy.telecomplugin

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.elvan.navil.ElvanCheckMark
import com.elvan.navil.ElvanPopupMenu
import com.elvan.navil.ElvanPopupMenuItem
import com.elvan.navil.ElvanSelectionItem
import com.elvan.navil.ElvanSettingsTextField
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.iraparthasarathy.sip.IraSecretBox
import com.iraparthasarathy.sip.IraSipConfig
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean centered Udukkai-style selection dialog (replaces bottom-up selection sheets
 * for Gender / Role, Relationship, etc.).
 */
@Composable
fun <T> UdukkaiSelectionDialog(
    visible: Boolean,
    title: String,
    items: List<ElvanSelectionItem<T>>,
    selected: T?,
    onSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    colors: ShellColors,
    cancelText: String = K.cancel.tr()
) {
    if (!visible) return
    val ff = LocalAppFontFamily.current
    val cardBg = if (colors.isDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
    val rippleColor = if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp, bottom = 12.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = ff, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 22.dp)
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items.forEach { item ->
                        val isSelected = item.value == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isSelected) colors.accentContainer else Color.Transparent)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = rippleColor, bounded = true)
                                ) { onSelected(item.value) }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.label,
                                style = TextStyle(
                                    fontFamily = ff,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(12.dp))
                            ElvanCheckMark(
                                selected = isSelected,
                                selectedTint = colors.accent,
                                idleTint = colors.textTertiary,
                                size = 22.dp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest, shape = RoundedCornerShape(50)) {
                        Text(
                            text = cancelText,
                            style = TextStyle(fontFamily = ff, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Udukkai-style labeled pill selector that opens a spring [ElvanPopupMenu] dropdown menu
 * directly from the pill (NOT a dialog or bottom sheet).
 */
@Composable
fun <T> ElvanDropdownPillField(
    label: String,
    selectedLabel: String,
    options: List<Triple<T, String, ImageVector>>,
    onSelect: (T) -> Unit,
    colors: ShellColors,
    modifier: Modifier = Modifier
) {
    val ff = LocalAppFontFamily.current
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = ff,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.3.sp
            ),
            color = colors.textPrimary.copy(alpha = 0.5f),
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .clickable { expanded = true },
                shape = RoundedCornerShape(100.dp),
                color = colors.iconBg,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLabel,
                        style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            ElvanPopupMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                colors = colors,
                items = options.map { (value, title, icon) ->
                    ElvanPopupMenuItem(
                        title = title,
                        icon = icon,
                        onClick = {
                            expanded = false
                            onSelect(value)
                        }
                    )
                }
            )
        }
    }
}

/**
 * Clean centered dialog for single-file Backup / Restore passphrase entry.
 * Uses labeled [ElvanSettingsTextField] + clear Cancel / Confirm pill row.
 */
@Composable
fun BsnlPassphraseDialog(
    visible: Boolean,
    title: String,
    subtitle: String,
    confirmText: String,
    passphrase: String,
    onPassphraseChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    colors: ShellColors,
    cancelText: String = K.cancel.tr(),
    errorText: String? = null
) {
    if (!visible) return
    val ff = LocalAppFontFamily.current
    val cardBg = if (colors.isDark) Color(0xFF1A1A1A) else Color(0xFFFFFFFF)
    var showPass by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            tonalElevation = 0.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(fontFamily = ff, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(16.dp))
                ElvanSettingsTextField(
                    label = K.passphraseLabel.tr(),
                    value = passphrase,
                    onValueChange = onPassphraseChange,
                    placeholder = K.passphraseHint.tr(),
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { showPass = !showPass },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showPass) MaterialSymbols.Rounded.VisibilityOff else MaterialSymbols.Rounded.Visibility,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    colors = colors
                )
                if (!errorText.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorText,
                        style = TextStyle(fontFamily = ff, fontSize = 12.5.sp),
                        color = colors.danger,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismissRequest, shape = RoundedCornerShape(50)) {
                        Text(
                            text = cancelText,
                            style = TextStyle(fontFamily = ff, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                            color = colors.textPrimary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val saveInk = if (colors.isDark) Color.Black else Color.White
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .clickable { onConfirm() }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmText,
                            style = TextStyle(fontFamily = ff, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = saveInk
                        )
                    }
                }
            }
        }
    }
}

/**
 * Udukkai-style labeled pill selector that opens the rock-solid bottom-up
 * [UdukkaiSelectionBottomSheet] (exact pattern of Udukkai's `ElvanSettingsDropdown`).
 */
@Composable
fun <T> ElvanBottomSheetPillField(
    label: String,
    selectedValue: T,
    selectedLabel: String,
    items: List<ElvanSelectionItem<T>>,
    onSelect: (T) -> Unit,
    colors: ShellColors,
    showSearch: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ff = LocalAppFontFamily.current
    var sheetOpen by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = ff,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.3.sp
            ),
            color = colors.textPrimary.copy(alpha = 0.5f),
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(100.dp))
                .clickable { sheetOpen = true },
            shape = RoundedCornerShape(100.dp),
            color = colors.iconBg,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    style = TextStyle(fontFamily = ff, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    UdukkaiSelectionBottomSheet(
        visible = sheetOpen,
        title = label,
        items = items,
        selected = selectedValue,
        onSelected = onSelect,
        onDismissRequest = { sheetOpen = false },
        colors = colors,
        showSearch = showSearch
    )
}

/**
 * Single-file plain JSON backup helper (no passphrase prompt on save/restore).
 * Still detects and restores legacy passphrase-encrypted `.bsnlbak` / `IRABACKUP1:` files.
 */
object BsnlBackupFileHelper {
    const val FILE_EXTENSION = "bsnlbak"
    const val FORMAT_TAG = "bsnl_voice_backup"

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "BSNL_Voice_Backup_$stamp.$FILE_EXTENSION"
    }

    fun buildPlainBackupFileContent(config: IraSipConfig): String = JSONObject().apply {
        put("format", FORMAT_TAG)
        put("version", 2)
        put("encrypted", false)
        put("createdAt", System.currentTimeMillis())
        put("server", config.server)
        put("port", config.port)
        put("domain", config.domain)
        put("outboundProxy", config.outboundProxy)
        put("outboundProxyPort", config.outboundProxyPort)
        put("username", config.username)
        put("authUsername", config.authUsername)
        put("password", config.password)
        put("autoRecordCalls", config.autoRecordCalls)
        put("recordStereo", config.recordStereo)
        put("recordFormat", config.recordFormat.name)
        put("recordingAutoDeleteDays", config.recordingAutoDeleteDays)
        put("dropAlertEnabled", config.dropAlertEnabled)
    }.toString(2)

    fun isLegacyEncrypted(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.startsWith("IRABACKUP1:")) return true
        if (!trimmed.startsWith("{")) return false
        return try {
            val obj = JSONObject(trimmed)
            obj.has("payload") && !obj.has("server")
        } catch (_: Exception) {
            false
        }
    }

    fun parsePlainBackupFileContent(raw: String, fallback: IraSipConfig): IraSipConfig {
        val obj = JSONObject(raw.trim())
        val recFmt = runCatching {
            com.iraparthasarathy.sip.IraRecordFormat.valueOf(
                obj.optString("recordFormat", fallback.recordFormat.name)
            )
        }.getOrDefault(fallback.recordFormat)
        return fallback.copy(
            server = obj.optString("server", fallback.server),
            port = obj.optInt("port", fallback.port.takeIf { it > 0 } ?: 5060),
            domain = obj.optString("domain", obj.optString("server", fallback.domain)),
            outboundProxy = obj.optString("outboundProxy", obj.optString("server", fallback.outboundProxy)),
            outboundProxyPort = obj.optInt("outboundProxyPort", obj.optInt("port", 5060)),
            username = obj.optString("username", fallback.username),
            authUsername = obj.optString("authUsername", obj.optString("username", fallback.authUsername)),
            password = obj.optString("password", fallback.password),
            autoRecordCalls = obj.optBoolean("autoRecordCalls", fallback.autoRecordCalls),
            recordStereo = obj.optBoolean("recordStereo", fallback.recordStereo),
            recordFormat = recFmt,
            recordingAutoDeleteDays = obj.optInt("recordingAutoDeleteDays", fallback.recordingAutoDeleteDays),
            dropAlertEnabled = obj.optBoolean("dropAlertEnabled", fallback.dropAlertEnabled)
        )
    }

    fun parseBackupFileContent(raw: String, passphrase: String, fallback: IraSipConfig): IraSipConfig {
        val trimmed = raw.trim()
        val payload = if (trimmed.startsWith("{")) {
            JSONObject(trimmed).optString("payload").ifBlank {
                throw IllegalArgumentException("Missing backup payload")
            }
        } else {
            trimmed
        }
        return IraSecretBox.importBackup(payload, passphrase, fallback)
    }

    fun writeToUri(context: Context, uri: Uri, content: String) {
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Cannot open file for writing")
        out.use { it.write(content.toByteArray(Charsets.UTF_8)) }
    }

    fun readFromUri(context: Context, uri: Uri): String {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot open selected backup file")
        return input.use { it.bufferedReader(Charsets.UTF_8).readText() }
    }
}
