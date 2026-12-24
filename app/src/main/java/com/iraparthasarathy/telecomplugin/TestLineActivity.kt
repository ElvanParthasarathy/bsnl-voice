package com.iraparthasarathy.telecomplugin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanShell
import com.elvan.navil.ElvanSnackbar
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic

/**
 * Dedicated Test line page: live diagnostics, audio DSP check, battery status,
 * quick actions, and scrollable SIP logs — always reachable even when the line is Off.
 */
class TestLineActivity : BaseElvanSubActivity() {

    private var logsTick by mutableIntStateOf(0)

    override fun onResume() {
        super.onResume()
        logsTick++
    }

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val ctx = LocalContext.current
        val scrollState = rememberLazyListState()
        val ff = LocalAppFontFamily.current
        val snapshot = IraPluginHost.latestSnapshot
        val diag = remember(snapshot, logsTick) { IraPluginHost.engine.runLineDiagnostics() }
        val acctOn = remember(logsTick) { IraPluginHost.isPhoneAccountEnabled() }
        val logsText = remember(snapshot, logsTick) { IraPluginHost.getLogsText() }

        ElvanShell(
            scrollState = scrollState,
            title = K.testLine.tr(),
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

                // Card 1: Line Status & Diagnostics
                item(key = "diag_status") {
                    val regValue = if (diag.registered) {
                        "200 OK${if (diag.regRttMs >= 0) " (${diag.regRttMs} ms)" else ""}"
                    } else {
                        diag.regMessage.ifBlank { K.off.tr() }
                    }
                    val dspValue = "${if (diag.aecAvailable) "AEC" else "-"} / ${if (diag.nsAvailable) "NS" else "-"} / ${if (diag.agcAvailable) "AGC" else "SW"}"
                    ElvanSettingsSection(title = K.secLineStatus.tr(), colors = colors) {
                        StaticInfoRow(
                            icon = MaterialSymbols.Rounded.CheckCircle,
                            title = K.statusLabel.tr(),
                            description = regValue,
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        StaticInfoRow(
                            icon = MaterialSymbols.Rounded.Sync,
                            title = K.wifiLabel.tr(),
                            description = diag.wifiIp.ifBlank { K.networkNone.tr() },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Call,
                            title = K.callingAccount.tr(),
                            description = if (acctOn) K.enabledLabel.tr() else K.disabledLabel.tr(),
                            onClick = {
                                IraPluginHost.registerPhoneAccount()
                                IraPluginHost.openCallingAccountsSettings(ctx)
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        StaticInfoRow(
                            icon = MaterialSymbols.Rounded.Mic,
                            title = K.microphoneLabel.tr(),
                            description = if (diag.micPermissionGranted) K.allowedLabel.tr() else K.missingLabel.tr(),
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        StaticInfoRow(
                            icon = MaterialSymbols.Rounded.Tune,
                            title = K.audioDspLabel.tr(),
                            description = dspValue,
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Info,
                            title = K.batteryOpt.tr(),
                            description = if (diag.ignoringBatteryOptimizations) K.unrestrictedLabel.tr() else K.restrictedLabel.tr(),
                            onClick = { IraPluginHost.openBatteryOptimizationSettings(ctx) },
                            colors = colors
                        )
                    }
                }

                // Card 2: Quick Actions
                item(key = "diag_actions") {
                    ElvanSettingsSection(title = K.secActions.tr(), colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Sync,
                            title = K.refreshReregister.tr(),
                            description = K.reregister.tr(),
                            onClick = {
                                IraPluginHost.registerPhoneAccount()
                                val cfg = IraPluginHost.applyLockedDefaults(IraPluginHost.store.load())
                                IraPluginHost.engine.configure(cfg, reregisterIfRunning = false)
                                IraPluginHost.setEngineEnabled(true)
                                logsTick++
                                ElvanSnackbar.show(K.reregisterToast.trStatic())
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Call,
                            title = K.openDialer.tr(),
                            onClick = {
                                val i = Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                try { ctx.startActivity(i) } catch (_: Exception) {}
                            },
                            colors = colors
                        )
                    }
                }

                // Card 3: Live Logs
                item(key = "diag_logs") {
                    val body = logsText.ifBlank { K.noLogs.tr() }
                    ElvanSettingsSection(title = K.liveLogs.tr(), colors = colors) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 180.dp, max = 380.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.iconBg)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = body,
                                    color = colors.textPrimary,
                                    style = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp
                                    )
                                )
                            }
                        }
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Code,
                            title = K.copyLogs.tr(),
                            onClick = {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("IraSIP Logs", body))
                                ElvanSnackbar.show(K.logsCopied.trStatic())
                            },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Delete,
                            iconTint = colors.danger,
                            title = K.clearLogs.tr(),
                            titleColor = colors.danger,
                            onClick = {
                                IraPluginHost.clearLogs()
                                logsTick++
                                ElvanSnackbar.show(K.logsCleared.trStatic())
                            },
                            colors = colors
                        )
                    }
                }
            }
        }
    }
}
