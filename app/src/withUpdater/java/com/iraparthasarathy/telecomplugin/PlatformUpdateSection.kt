package com.iraparthasarathy.telecomplugin

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elvan.navil.ElvanSettingsRow
import com.elvan.navil.ElvanSettingsSection
import com.elvan.navil.ExpressiveLoadingIndicator
import com.elvan.navil.MaterialSymbols
import com.elvan.navil.ShellColors
import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.tr

/**
 * Exact 1:1 port of Udukkai's `PlatformUpdateSection.android.kt`:
 * Single inline row inside `AboutAppPage` — checks in place when up to date,
 * opens `WhatsNewSheet` directly when an update is available (no extra page hop).
 */
@Composable
fun PlatformUpdateSection(colors: ShellColors) {
    val available = AppUpdate.available
    val checking = AppUpdate.checking
    var showWhatsNew by remember { mutableStateOf(false) }

    val statusText = when {
        available != null -> K.updateAvailableInline.tr(available.version)
        checking -> K.updateChecking.tr()
        else -> K.updateUpToDateInline.tr(BuildConfig.VERSION_NAME)
    }

    ElvanSettingsSection(colors = colors) {
        ElvanSettingsRow(
            icon = MaterialSymbols.Rounded.Download,
            title = K.softwareUpdateTitle.tr(),
            description = statusText,
            onClick = {
                if (available != null) {
                    showWhatsNew = true
                } else if (!checking) {
                    AppUpdate.checkNow()
                }
            },
            customTrailing = if (checking) {
                { ExpressiveLoadingIndicator(color = colors.textPrimary, modifier = Modifier.size(20.dp)) }
            } else null,
            colors = colors
        )
    }

    if (showWhatsNew && available != null) {
        WhatsNewSheet(
            release = available,
            onDismiss = { showWhatsNew = false }
        )
    }
}
