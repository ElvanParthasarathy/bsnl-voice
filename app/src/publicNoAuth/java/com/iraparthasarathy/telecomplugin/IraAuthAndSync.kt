package com.iraparthasarathy.telecomplugin

import android.content.Context
import com.iraparthasarathy.sip.IraSipConfig

/**
 * Zero-Firebase stub compiled only into the public `public` flavor.
 * No sign-in screen, no allowlist, no Google Play Services auth, no account management,
 * no family devices, no keepalive sync service, and no RTDB sync exist.
 */
object IraAuthManager {
    val isLoggedIn: Boolean = true
    val signedInEmail: String? = null
    val signedInDisplayName: String? = null
    val signedInPhotoUrl: String? = null
    val isGoogleProvider: Boolean = false
    val hasPassword: Boolean = false
    val isGoogleLinked: Boolean = false
    val googleEmail: String? = null
    val syncStatus: String = ""
    val syncSettled: Boolean = true
    val syncError: Boolean = false
    val rtdbUrl: String = ""
    val activeOtherDeviceName: String? = null

    fun init(context: Context) = Unit
    fun updateRtdbUrl(newUrl: String) = Unit
    fun signOut(context: Context) = Unit
    fun syncNow() = Unit
    fun pushSharedConfig(config: IraSipConfig) = Unit
    fun claimActiveDevice() = Unit
    fun releaseActiveDevice() = Unit
    fun onEngineStateChanged() = Unit
    fun onBoot(context: Context) = Unit
    fun openAccountSettings(context: Context) = Unit
    fun openFamilyDevices(context: Context) = Unit
    fun openFamilyDeviceDetail(context: Context, deviceId: String) = Unit
}
