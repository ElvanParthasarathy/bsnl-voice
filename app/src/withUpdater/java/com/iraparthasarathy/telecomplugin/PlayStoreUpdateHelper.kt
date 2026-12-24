package com.iraparthasarathy.telecomplugin

import android.app.Activity

/**
 * No-op stub compiled only into GitHub `debug` and `release` builds (no Play Core dependency).
 */
object PlayStoreUpdateHelper {
    const val REQUEST_CODE = 1001
    fun init(activity: Activity) = Unit
    fun checkForAppUpdate(activity: Activity) = Unit
    fun onResume(activity: Activity) = Unit
    fun onActivityResult(activity: Activity, requestCode: Int, resultCode: Int) = Unit
}
