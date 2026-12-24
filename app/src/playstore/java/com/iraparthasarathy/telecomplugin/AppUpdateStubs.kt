package com.iraparthasarathy.telecomplugin

import android.content.Context
import androidx.compose.runtime.Composable
import com.elvan.navil.ShellBanner

/**
 * Zero-updater stub compiled only into `playRelease` builds.
 * Google Play Store handles updates directly via [PlayStoreUpdateHelper].
 */
object AppUpdate {
    val available: Any? = null
    val availableVersion: String? = null
    val checking: Boolean = false

    fun init(context: Context) = Unit
    fun checkIfDue() = Unit
    fun checkNow() = Unit
    fun onWindowResumed(context: Context) = Unit
    fun openUpdateScreen(context: Context) = Unit
}

@Composable
fun rememberAppUpdateBanner(): ShellBanner? = null

@Composable
fun PlatformUpdateSection(colors: com.elvan.navil.ShellColors) = Unit
