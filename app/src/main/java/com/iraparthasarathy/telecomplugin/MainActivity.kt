package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.AppLangStore
import com.iraparthasarathy.telecomplugin.localization.ProvideAppLanguage
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.elvan.navil.ElvanSansFontFamily
import com.elvan.navil.LocalAppFontFamily
import com.elvan.navil.LocalNavilText
import com.elvan.navil.LocalShellColors
import com.elvan.navil.NavilTheme
import com.elvan.navil.rememberShellColors
import com.iraparthasarathy.sip.IraSipConfig
import com.iraparthasarathy.sip.IraSipSnapshot

class MainActivity : ComponentActivity() {

    private var snapshotState by mutableStateOf(IraSipSnapshot())
    private var engineEnabledState by mutableStateOf(false)
    private var configState by mutableStateOf(IraSipConfig())
    private var acctEnabledState by mutableStateOf(false)
    private var logsState by mutableStateOf("")

    private val uiRefresh: () -> Unit = {
        runOnUiThread { pullState() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        IraPluginHost.init(applicationContext)
        AppLangStore.init(applicationContext)
        if (BuildConfig.HAS_FIREBASE) {
            IraAuthManager.init(applicationContext)
        }
        if (BuildConfig.HAS_IN_APP_UPDATER) {
            AppUpdate.init(applicationContext)
        }
        if (BuildConfig.IS_PLAY_STORE_BUILD) {
            PlayStoreUpdateHelper.init(this)
        }
        ensurePermissions()
        pullState()
        IraPluginHost.addUiListener(uiRefresh)

        setContent {
            val colors = rememberShellColors()
            val headerExpanded = com.elvan.navil.GlobalHeaderState.expanded.value
            androidx.compose.runtime.LaunchedEffect(headerExpanded) {
                AppLangStore.persistHeaderExpanded(applicationContext, headerExpanded)
            }
            ProvideAppLanguage {
                CompositionLocalProvider(
                    LocalShellColors provides colors,
                    LocalAppFontFamily provides ElvanSansFontFamily,
                    LocalNavilText provides { nt -> AppLangStore.navilText(nt) }
                ) {
                    BsnlPluginApp(
                    snapshot = snapshotState,
                    engineEnabled = engineEnabledState,
                    config = configState,
                    acctEnabled = acctEnabledState,
                    logsText = logsState,
                    onToggleMaster = { enable ->
                        IraPluginHost.setEngineEnabled(enable)
                        pullState()
                    },
                    onSaveConfig = { cfg, reregister ->
                        saveAndApply(cfg, reregister)
                    },
                    onReregister = {
                        IraPluginHost.registerPhoneAccount()
                        val cfg = IraPluginHost.applyLockedDefaults(IraPluginHost.store.load())
                        IraPluginHost.engine.configure(cfg, reregisterIfRunning = false)
                        IraPluginHost.setEngineEnabled(true)
                        pullState()
                    },
                    onOpenCallingAccounts = {
                        IraPluginHost.registerPhoneAccount()
                        IraPluginHost.openCallingAccountsSettings(this)
                    },
                    onOpenDialer = { openDialer() },
                    onClearLogs = {
                        IraPluginHost.clearLogs()
                        pullState()
                    }
                )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (BuildConfig.HAS_IN_APP_UPDATER) {
            AppUpdate.onWindowResumed(this)
            AppUpdate.checkIfDue()
        }
        if (BuildConfig.IS_PLAY_STORE_BUILD) {
            PlayStoreUpdateHelper.onResume(this)
        }
        pullState()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (BuildConfig.IS_PLAY_STORE_BUILD) {
            PlayStoreUpdateHelper.onActivityResult(this, requestCode, resultCode)
        }
    }

    override fun onDestroy() {
        IraPluginHost.removeUiListener(uiRefresh)
        super.onDestroy()
    }

    private fun pullState() {
        snapshotState = IraPluginHost.latestSnapshot
        engineEnabledState = IraPluginHost.engineEnabled
        configState = IraPluginHost.store.load()
        acctEnabledState = IraPluginHost.isPhoneAccountEnabled()
        logsState = IraPluginHost.getLogsText()
    }

    private fun saveAndApply(cfg: IraSipConfig, reregister: Boolean) {
        val withHost = IraPluginHost.applyLockedDefaults(cfg)
        IraPluginHost.store.save(withHost)
        IraPluginHost.registerPhoneAccount()
        IraPluginHost.engine.configure(withHost, reregisterIfRunning = false)
        if (BuildConfig.HAS_FIREBASE && withHost.isConfigured) {
            IraAuthManager.pushSharedConfig(withHost)
        }
        if (reregister && IraPluginHost.engineEnabled && withHost.isConfigured) {
            IraPluginHost.engine.register("settings-updated")
        }
        pullState()
    }

    private fun openDialer() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL))
        } catch (_: Exception) {}
    }

    private fun ensurePermissions() {
        val perms = mutableListOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 200)
        }
    }
}
