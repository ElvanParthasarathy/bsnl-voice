package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elvan.navil.ElvanSheetHandle
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.ShellBanner
import com.elvan.navil.rememberShellColors

/**
 * Exact Udukkai-matched floating Home banner card inside `ElvanShell(banners = ...)`.
 */
@Composable
fun rememberAppUpdateBanner(): ShellBanner? {
    val available = AppUpdate.available ?: return null
    if (AppUpdate.dismissedBannerVersion == available.version) return null

    var showSheet by remember { mutableStateOf(false) }

    if (showSheet) {
        WhatsNewSheet(
            release = available,
            onDismiss = { showSheet = false }
        )
    }

    return ShellBanner(
        id = available.version,
        badge = K.updateBannerBadge.tr(),
        title = K.updateBannerTitle.tr(available.version),
        message = K.updateBannerMsg.tr(),
        actionText = K.updateActionBtn.tr(),
        onClick = { showSheet = true },
        onDismiss = { AppUpdate.dismissedBannerVersion = available.version }
    )
}

/**
 * Exact Udukkai-matched modal bottom sheet showing aggregated release notes,
 * download progress (MB / %), and silent PackageInstaller trigger button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(
    release: AppUpdate.Release,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ff = LocalAppFontFamily.current
    val colors = rememberShellColors()
    val phase = AppUpdate.phase
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxBody = (LocalConfiguration.current.screenHeightDp * 0.72f).dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { ElvanSheetHandle(colors = colors) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxBody)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = K.whatsNewTitle.tr(),
                fontFamily = ff,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = colors.textPrimary
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                shape = CircleShape,
                color = colors.textSecondary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = "v${release.version}",
                    fontFamily = ff,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (release.notes.isEmpty()) {
                    Text(
                        text = K.updateDefaultNotes.tr(),
                        fontFamily = ff,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = colors.textPrimary
                    )
                } else {
                    release.notes.forEach { note ->
                        if (release.notes.size > 1) {
                            Text(
                                text = "v${note.version}",
                                fontFamily = ff,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.accent
                            )
                        }
                        if (note.sections.isNotEmpty()) {
                            note.sections.forEach { section ->
                                NoteSectionBlock(section)
                            }
                        } else if (note.body.isNotBlank()) {
                            Text(
                                text = note.body,
                                fontFamily = ff,
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            when (phase) {
                AppUpdate.Phase.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.textSecondary.copy(alpha = 0.15f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = AppUpdate.progress.coerceIn(0.02f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accent)
                            )
                        }
                        val pct = (AppUpdate.progress * 100).toInt()
                        val mbRead = ((AppUpdate.progress * (release.size.toFloat() / (1024 * 1024))) * 10).toInt() / 10f
                        val mbTotal = ((release.size.toFloat() / (1024 * 1024)) * 10).toInt() / 10f
                        val sizeText = if (mbTotal > 0f) " ($mbRead MB / $mbTotal MB)" else ""
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = K.updateDownloading.tr(sizeText),
                                fontFamily = ff,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "$pct%",
                                fontFamily = ff,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                AppUpdate.Phase.Installing -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.textSecondary.copy(alpha = 0.15f)
                        )
                        Text(
                            text = K.updateInstalling.tr(),
                            fontFamily = ff,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        )
                    }
                }

                else -> {
                    val isFailed = phase == AppUpdate.Phase.Failed
                    val btnBg = if (isFailed) colors.danger else if (colors.isDark) Color.White else Color(0xFF1D1D1F)
                    val btnText = if (isFailed) Color.White else if (colors.isDark) Color.Black else Color.White
                    Button(
                        onClick = { AppUpdate.install(context) },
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
                            text = if (isFailed) K.updateTryAgain.tr() else K.updateNowBtn.tr(),
                            fontFamily = ff,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = btnText
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun NoteSectionBlock(section: AppUpdate.NoteSection) {
    val ff = LocalAppFontFamily.current
    val colors = rememberShellColors()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        section.title?.let {
            Text(
                text = it,
                fontFamily = ff,
                color = colors.textSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        section.items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    Modifier
                        .padding(top = 8.dp, end = 12.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
                Text(
                    text = item,
                    fontFamily = ff,
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
