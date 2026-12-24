package com.iraparthasarathy.telecomplugin

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import com.iraparthasarathy.sip.IraCallState
import com.iraparthasarathy.sip.IraSipEngine
import com.iraparthasarathy.sip.IraSipListener
import com.iraparthasarathy.sip.IraSipSettingsStore
import com.iraparthasarathy.sip.IraSipSnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet

object IraPluginHost {
    const val ACCOUNT_ID = "bsnl_ftth_iraps"
    const val ACCOUNT_LABEL = "BSNL Voice"

    lateinit var appContext: Context
        private set
    lateinit var store: IraSipSettingsStore
        private set
    lateinit var engine: IraSipEngine
        private set
    lateinit var phoneAccountHandle: PhoneAccountHandle
        private set

    @Volatile var activeConnection: IraSipConnection? = null
    @Volatile var latestSnapshot: IraSipSnapshot = IraSipSnapshot()

    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val logs = ArrayDeque<String>(180)
    private val uiListeners = CopyOnWriteArraySet<() -> Unit>()
    private var initialized = false
    @Volatile var engineEnabled: Boolean = false
        private set

    private const val PREF_PLUGIN = "ira_telecom_plugin_prefs"
    private const val KEY_ENGINE_ENABLED = "engine_enabled"

    /**
     * Locks all proven BSNL FTTH audio, DSP, DTMF, self-healing, and safety defaults silently
     * under the hood so the UI stays clean and nobody can accidentally break calling.
     */
    fun applyLockedDefaults(cfg: com.iraparthasarathy.sip.IraSipConfig): com.iraparthasarathy.sip.IraSipConfig =
        cfg.copy(
            hostActivityClassName = MainActivity::class.java.name,
            notificationTitle = "BSNL Voice",
            notificationSmallIconResId = R.drawable.ic_stat_bsnl_sip,
            enableAec = true,
            enableNoiseSuppressor = true,
            enableAgc = true,
            enableSoftwareDspFallback = true,
            micGainPercent = 100,
            speakerGainPercent = 100,
            useVoiceCommSource = true,
            urgentAudioPriority = true,
            enableJitterBuffer = true,
            enablePlc = true,
            debugRxCapture = false,
            dtmfMode = com.iraparthasarathy.sip.IraDtmfMode.AUTO,
            autoAnswerIncoming = false,
            blockedNumbers = "",
            homeWifiOnly = false,
            homeWifiGateway = "",
            autoRotateSipPortOnWifiChange = true,
            autoHealEnabled = true,
            fastRc0HealEnabled = true,
            normalizeIndianNumbers = true,
            useForegroundService = true
        )

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        store = IraSipSettingsStore(appContext)
        engine = IraSipEngine(appContext)
        phoneAccountHandle = PhoneAccountHandle(
            ComponentName(appContext, IraConnectionService::class.java),
            ACCOUNT_ID
        )

        engine.addListener(object : IraSipListener {
            override fun onStateChanged(snapshot: IraSipSnapshot) {
                latestSnapshot = snapshot
                activeConnection?.syncFromEngine(snapshot)
                IraDropAlertNotifier.evaluate(appContext, snapshot, engineEnabled)
                IraQuickTileService.requestSync(appContext)
                if (BuildConfig.HAS_FIREBASE) {
                    IraAuthManager.onEngineStateChanged()
                }
                notifyUi()
            }

            override fun onIncomingCall(callerNumber: String) {
                appendLog("[TELECOM] Incoming SIP call from $callerNumber -> notifying TelecomManager")
                try {
                    val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    val extras = Bundle().apply {
                        putParcelable(
                            TelecomManager.EXTRA_INCOMING_CALL_ADDRESS,
                            Uri.fromParts(PhoneAccount.SCHEME_TEL, callerNumber, null)
                        )
                        putString("caller_number", callerNumber)
                    }
                    tm.addNewIncomingCall(phoneAccountHandle, extras)
                } catch (e: Exception) {
                    appendLog("[TELECOM] addNewIncomingCall err: ${e.message}")
                    engine.reject()
                }
            }

            override fun onCallEnded(reason: String) {
                activeConnection?.markDisconnected(reason)
                activeConnection = null
                notifyUi()
            }

            override fun onLog(message: String) {
                appendLog(message)
            }
        })

        registerPhoneAccount()
        val p = appContext.getSharedPreferences(PREF_PLUGIN, Context.MODE_PRIVATE)
        engineEnabled = p.getBoolean(KEY_ENGINE_ENABLED, false)
        val cfg = applyLockedDefaults(store.load())
        store.save(cfg)
        engine.start(cfg)
        if (cfg.recordingAutoDeleteDays > 0) {
            Thread {
                try {
                    val removed = com.iraparthasarathy.sip.IraCallRecorder.purgeOlderThan(appContext, cfg.recordingAutoDeleteDays)
                    if (removed > 0) appendLog("[REC] Auto-deleted $removed recording(s) older than ${cfg.recordingAutoDeleteDays}d")
                } catch (_: Exception) {}
            }.start()
        }
        if (engineEnabled && cfg.isConfigured) {
            engine.register("plugin-startup")
        } else if (!engineEnabled) {
            engine.unregister()
        }
        appendLog("[PLUGIN] Initialized (engineEnabled=$engineEnabled, account=${accountStatusSummary()})")
    }

    fun setEngineEnabled(enabled: Boolean, claimHandoff: Boolean = true) {
        engineEnabled = enabled
        appContext.getSharedPreferences(PREF_PLUGIN, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENGINE_ENABLED, enabled)
            .apply()
        if (enabled) {
            if (claimHandoff && BuildConfig.HAS_FIREBASE) {
                IraAuthManager.claimActiveDevice()
            }
            registerPhoneAccount()
            val cfg = applyLockedDefaults(store.load())
            engine.configure(cfg, reregisterIfRunning = false)
            if (cfg.isConfigured) {
                engine.register("switch-on")
            } else {
                appendLog("[PLUGIN] Engine ON — enter SIP credentials and tap SAVE & REG")
            }
        } else {
            if (claimHandoff && BuildConfig.HAS_FIREBASE) {
                IraAuthManager.releaseActiveDevice()
            }
            engine.unregister()
            IraDropAlertNotifier.dismiss(appContext)
        }
        if (BuildConfig.HAS_FIREBASE) {
            IraAuthManager.onEngineStateChanged()
        }
        IraQuickTileService.requestSync(appContext)
        notifyUi()
    }

    fun turnOffByHandoff(otherDeviceName: String) {
        if (!engineEnabled) return
        appendLog("[HANDOFF] Line moved to $otherDeviceName -> turning OFF cleanly")
        setEngineEnabled(false, claimHandoff = false)
        IraHandoffNotifier.show(appContext, otherDeviceName)
    }

    fun isIgnoringBatteryOptimizations(): Boolean = try {
        val pm = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(appContext.packageName)
    } catch (_: Exception) {
        false
    }

    @android.annotation.SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        try {
            val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(i)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {}
        }
    }

    fun registerPhoneAccount(): Boolean {
        return try {
            val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val saved = store.load()
            val icon = Icon.createWithResource(appContext, R.drawable.ic_bsnl_sip)
            val builder = PhoneAccount.builder(phoneAccountHandle, ACCOUNT_LABEL)
                .setCapabilities(PhoneAccount.CAPABILITY_CALL_PROVIDER)
                .setIcon(icon)
                .setHighlightColor(Color.parseColor("#0EBB4D"))
                .setShortDescription("IraPs SIP • BSNL FTTH")
                .addSupportedUriScheme(PhoneAccount.SCHEME_TEL)
                .addSupportedUriScheme(PhoneAccount.SCHEME_SIP)
            if (saved.username.isNotBlank()) {
                builder.setAddress(Uri.fromParts(PhoneAccount.SCHEME_TEL, saved.username, null))
            }
            tm.registerPhoneAccount(builder.build())
            appendLog("[TELECOM] PhoneAccount registered: $ACCOUNT_LABEL (with icon & address)")
            notifyUi()
            true
        } catch (e: Exception) {
            appendLog("[TELECOM] registerPhoneAccount err: ${e.message}")
            false
        }
    }

    fun isPhoneAccountEnabled(): Boolean {
        return try {
            val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            val acct = tm.getPhoneAccount(phoneAccountHandle)
            acct?.isEnabled == true
        } catch (_: Exception) {
            false
        }
    }

    fun isPhoneAccountRegistered(): Boolean {
        return try {
            val tm = appContext.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            tm.getPhoneAccount(phoneAccountHandle) != null
        } catch (_: Exception) {
            false
        }
    }

    fun accountStatusSummary(): String {
        val reg = isPhoneAccountRegistered()
        val en = isPhoneAccountEnabled()
        return "registered=$reg, enabled=$en"
    }

    fun openCallingAccountsSettings(context: Context) {
        try {
            val i = Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(i)
        } catch (e: Exception) {
            appendLog("[TELECOM] Cannot open Calling Accounts: ${e.message}")
        }
    }

    fun addUiListener(cb: () -> Unit) {
        uiListeners.add(cb)
    }

    fun removeUiListener(cb: () -> Unit) {
        uiListeners.remove(cb)
    }

    fun getLogsText(): String = synchronized(logs) { logs.joinToString("\n") }

    fun clearLogs() {
        synchronized(logs) { logs.clear() }
        notifyUi()
    }

    fun appendLog(line: String) {
        synchronized(logs) {
            if (logs.size >= 180) logs.removeFirst()
            logs.addLast("${timeFmt.format(Date())} $line")
        }
        notifyUi()
    }

    private fun notifyUi() {
        uiListeners.forEach { it.invoke() }
    }

    fun isIdle(): Boolean = latestSnapshot.callState == IraCallState.IDLE
}
