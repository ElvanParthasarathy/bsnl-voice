package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import com.iraparthasarathy.telecomplugin.localization.trStatic
import com.iraparthasarathy.telecomplugin.localization.AppLangStore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.Dimens
import com.elvan.navil.ElvanLazyColumn
import com.elvan.navil.ElvanSettingsDivider
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ElvanSettingsSwitch
import com.elvan.navil.ElvanShell
import com.elvan.navil.ExpressiveLoadingIndicator
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalElvanTopSpacerHeight
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean Software Update screen modeled after Udukkai's GitHub Releases updater (Stable releases only).
 */
class SoftwareUpdateActivity : BaseElvanSubActivity() {
    override fun onResume() {
        super.onResume()
        AppUpdate.onWindowResumed(this)
    }

    @Composable
    override fun PageContent(colors: ShellColors, onBack: () -> Unit) {
        val scrollState = rememberLazyListState()
        val ff = LocalAppFontFamily.current
        val uriHandler = LocalUriHandler.current
        val available = AppUpdate.available
        val checking = AppUpdate.checking
        val err = AppUpdate.lastError
        var showWhatsNew by remember { mutableStateOf(false) }

        val lastCheckedText = remember(AppUpdate.lastCheckedMs, AppLangStore.current) {
            if (AppUpdate.lastCheckedMs <= 0L) {
                K.updateNeverChecked.trStatic()
            } else {
                val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                "${K.updateLastChecked.trStatic()}: ${fmt.format(Date(AppUpdate.lastCheckedMs))}"
            }
        }

        val statusTitle = when {
            available != null -> K.updateAvailableTitle.tr(available.version)
            checking -> K.updateChecking.tr()
            err != null -> K.updateCheckFailedTitle.tr()
            else -> K.updateUpToDateTitle.tr()
        }

        val statusSub = when {
            available != null -> K.updateBannerMsg.tr()
            checking -> AppUpdate.repoSlug
            err != null -> err
            else -> "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • $lastCheckedText"
        }

        ElvanShell(
            scrollState = scrollState,
            title = K.softwareUpdateTitle.tr(),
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

                item(key = "update_hero") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        color = colors.surface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            available != null -> colors.accent.copy(alpha = 0.14f)
                                            err != null -> colors.danger.copy(alpha = 0.12f)
                                            else -> colors.success.copy(alpha = 0.12f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (checking) {
                                    ExpressiveLoadingIndicator(
                                        color = colors.textPrimary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = when {
                                            available != null -> MaterialSymbols.Rounded.Download
                                            err != null -> MaterialSymbols.Rounded.Info
                                            else -> MaterialSymbols.Rounded.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            available != null -> colors.accent
                                            err != null -> colors.danger
                                            else -> colors.success
                                        },
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Text(
                                text = statusTitle,
                                style = TextStyle(fontFamily = ff, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = statusSub,
                                style = TextStyle(fontFamily = ff, fontSize = 13.sp, lineHeight = 18.sp),
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            val primaryLabel = when {
                                available != null -> K.updateNowBtn.tr()
                                checking -> K.updateChecking.tr()
                                else -> K.updateCheckNow.tr()
                            }
                            val btnBg = if (available != null) Color(0xFF0072DE) else if (colors.isDark) Color.White else Color(0xFF1D1D1F)
                            val btnText = if (available != null) Color.White else if (colors.isDark) Color.Black else Color.White

                            Button(
                                onClick = {
                                    if (available != null) {
                                        showWhatsNew = true
                                    } else if (!checking) {
                                        AppUpdate.checkNow()
                                    }
                                },
                                enabled = !checking,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnBg,
                                    contentColor = btnText
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = primaryLabel,
                                    fontFamily = ff,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = btnText
                                )
                            }
                        }
                    }
                }

                item(key = "update_options") {
                    ElvanSettingsSection(title = K.updateOptionsTitle.tr(), colors = colors) {
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Download,
                            title = K.updateWifiAuto.tr(),
                            description = K.updateWifiAutoDesc.tr(),
                            customTrailing = {
                                ElvanSettingsSwitch(
                                    checked = AppUpdate.wifiAutoDownload,
                                    onCheckedChange = { AppUpdate.updateWifiAutoDownload(it) },
                                    colors = colors
                                )
                            },
                            onClick = { AppUpdate.updateWifiAutoDownload(!AppUpdate.wifiAutoDownload) },
                            colors = colors
                        )
                        ElvanSettingsDivider(colors = colors)
                        ElvanSettingsRow(
                            icon = MaterialSymbols.Rounded.Code,
                            title = K.updateOpenGitHub.tr(),
                            description = AppUpdate.repoSlug,
                            onClick = { uriHandler.openUri(AppUpdate.releasesPageUrl) },
                            colors = colors
                        )
                    }
                }

                item(key = "update_details") {
                    ElvanSettingsSection(title = K.appDetails.tr(), colors = colors) {
                        StaticInfoRow(MaterialSymbols.Rounded.Info, K.version.tr(), BuildConfig.VERSION_NAME, colors)
                        ElvanSettingsDivider(colors = colors)
                        StaticInfoRow(MaterialSymbols.Rounded.Code, K.buildNumber.tr(), BuildConfig.VERSION_CODE.toString(), colors)
                        ElvanSettingsDivider(colors = colors)
                        StaticInfoRow(MaterialSymbols.Rounded.Sync, K.appSource.tr(), AppLangStore.distLabel(), colors)
                    }
                }
            }
        }

        if (showWhatsNew && available != null) {
            WhatsNewSheet(
                release = available,
                onDismiss = { showWhatsNew = false }
            )
        }
    }
}
