package com.iraparthasarathy.telecomplugin

import com.iraparthasarathy.telecomplugin.localization.K
import com.iraparthasarathy.telecomplugin.localization.trStatic
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.app.NotificationCompat
import com.iraparthasarathy.sip.IraRegState
import com.iraparthasarathy.sip.IraSipSnapshot

/**
 * 1-tap Android Quick Settings Tile ("BSNL Voice") so switching between two phones
 * (single-active-SIP-session rule) takes a single swipe + tap.
 */
class IraQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        IraPluginHost.init(applicationContext)
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        IraPluginHost.init(applicationContext)
        val next = !IraPluginHost.engineEnabled
        IraPluginHost.setEngineEnabled(next)
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val enabled = IraPluginHost.engineEnabled
        val snap = IraPluginHost.latestSnapshot
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = K.appName.trStatic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !enabled -> K.off.trStatic()
                snap.regState == IraRegState.REGISTERED -> "200 OK"
                else -> snap.regMessage
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestSync(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, IraQuickTileService::class.java)
                )
            } catch (_: Exception) {}
        }
    }
}

/**
 * Auto-starts the SIP engine after reboot when enabled, and handles the silent-drop
 * alert notification's "Re-register" button.
 */
class IraBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED, "android.intent.action.QUICKBOOT_POWERON" -> {
                IraPluginHost.init(context.applicationContext)
                if (BuildConfig.HAS_FIREBASE) {
                    IraAuthManager.onBoot(context.applicationContext)
                }
                IraQuickTileService.requestSync(context.applicationContext)
            }
            ACTION_REREGISTER -> {
                IraPluginHost.init(context.applicationContext)
                IraDropAlertNotifier.dismiss(context.applicationContext)
                if (IraPluginHost.engineEnabled) {
                    IraPluginHost.engine.register("drop-alert-action")
                }
            }
        }
    }

    companion object {
        const val ACTION_REREGISTER = "com.iraps.bsnl.kural.ACTION_REREGISTER"
    }
}

object IraHandoffNotifier {
    private const val CHANNEL_ID = "ira_bsnl_handoff"
    private const val NOTIF_ID = 9003

    fun show(context: Context, otherDeviceName: String) {
        post(context, K.handoffNotificationText.trStatic(otherDeviceName))
    }

    fun showRemoteEnabled(context: Context, byName: String) {
        post(context, K.remoteEnabledNotificationText.trStatic(byName))
    }

    fun showTurnedOff(context: Context, byName: String) {
        post(context, K.remoteTurnedOffNotificationText.trStatic(byName))
    }

    private fun post(context: Context, text: String) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Device handoff", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val openPi = PendingIntent.getActivity(
                context, 20,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bsnl_sip)
                .setColor(0xFF0EBB4D.toInt())
                .setContentTitle(K.appName.trStatic())
                .setContentText(text)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .build()
            nm.notify(NOTIF_ID, n)
        } catch (_: Exception) {}
    }
}

/**
 * Posts a single low-noise notification if SIP registration stays down > 60s
 * while Wi-Fi is up and the engine is switched ON; auto-dismisses on 200 OK.
 */
object IraDropAlertNotifier {
    private const val CHANNEL_ID = "ira_bsnl_drop_alert"
    private const val NOTIF_ID = 9002
    private const val DROP_THRESHOLD_MS = 60_000L

    @Volatile private var downSinceMs = 0L
    @Volatile private var alerted = false
    @Volatile private var everRegisteredOnWifi = false

    fun evaluate(context: Context, snap: IraSipSnapshot, engineEnabled: Boolean) {
        val enabled = engineEnabled && IraPluginHost.store.load().dropAlertEnabled
        if (snap.wifiStatus.contains("LOST")) {
            everRegisteredOnWifi = false
            downSinceMs = 0L
            if (alerted) dismiss(context)
            return
        }
        if (snap.regState == IraRegState.REGISTERED) {
            everRegisteredOnWifi = true
            downSinceMs = 0L
            if (alerted) dismiss(context)
            return
        }
        if (!enabled) {
            downSinceMs = 0L
            if (alerted) dismiss(context)
            return
        }
        // Only alert on auth/server errors or when a previously working home Wi-Fi registration drops;
        // avoids false alerts when connected to another home/office Wi-Fi without BSNL's voice VLAN.
        val isRealDrop = snap.regState == IraRegState.AUTH_FAILED ||
            (snap.regState == IraRegState.ERROR && (everRegisteredOnWifi || snap.regMessage != "REG TIMEOUT"))
        if (!isRealDrop) return
        val now = System.currentTimeMillis()
        if (downSinceMs == 0L) {
            downSinceMs = now
            return
        }
        if (!alerted && now - downSinceMs >= DROP_THRESHOLD_MS) {
            alerted = true
            show(context, snap.regMessage)
        }
    }

    private fun show(context: Context, statusMsg: String) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "SIP Drop Alert", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            val openPi = PendingIntent.getActivity(
                context, 10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val reregPi = PendingIntent.getBroadcast(
                context, 11,
                Intent(context, IraBootReceiver::class.java).setAction(IraBootReceiver.ACTION_REREGISTER),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bsnl_sip)
                .setColor(0xFF0EBB4D.toInt())
                .setContentTitle("BSNL Voice offline")
                .setContentText("SIP registration dropped ($statusMsg)")
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(android.R.drawable.ic_popup_sync, "Re-register", reregPi)
                .build()
            nm.notify(NOTIF_ID, n)
        } catch (_: Exception) {}
    }

    fun dismiss(context: Context) {
        alerted = false
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIF_ID)
        } catch (_: Exception) {}
    }
}
