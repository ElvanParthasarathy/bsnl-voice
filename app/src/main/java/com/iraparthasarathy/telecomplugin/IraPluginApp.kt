package com.iraparthasarathy.telecomplugin

import android.app.Application

class IraPluginApp : Application() {
    override fun onCreate() {
        super.onCreate()
        IraPluginHost.init(this)
        if (BuildConfig.HAS_FIREBASE) {
            IraAuthManager.init(this)
        }
        if (BuildConfig.HAS_IN_APP_UPDATER) {
            AppUpdate.init(this)
        }
    }
}
