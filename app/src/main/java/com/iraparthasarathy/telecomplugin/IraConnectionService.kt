package com.iraparthasarathy.telecomplugin

import android.net.Uri
import android.telecom.CallAudioState
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.DisconnectCause
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import com.iraparthasarathy.sip.IraCallState
import com.iraparthasarathy.sip.IraSipSnapshot

/**
 * Android Telecom ConnectionService that exposes BSNL FTTH SIP calling
 * to ANY Telecom-based default dialer (Google Phone, LineageOS Dialer, one-dialer, etc.).
 */
class IraConnectionService : ConnectionService() {

    override fun onCreate() {
        super.onCreate()
        IraPluginHost.init(applicationContext)
    }

    override fun onCreateOutgoingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest
    ): Connection {
        val rawNumber = request.address?.schemeSpecificPart?.trim().orEmpty()
        IraPluginHost.appendLog("[TELECOM] onCreateOutgoingConnection -> $rawNumber")

        if (!IraPluginHost.engineEnabled) {
            IraPluginHost.appendLog("[TELECOM] Rejected outgoing call: Engine is switched OFF")
            return Connection.createFailedConnection(
                DisconnectCause(DisconnectCause.ERROR, "BSNL SIP is switched OFF")
            )
        }

        if (!IraPluginHost.engine.getConfig().isConfigured) {
            IraPluginHost.appendLog("[TELECOM] Rejected outgoing call: SIP credentials not configured")
            return Connection.createFailedConnection(
                DisconnectCause(DisconnectCause.ERROR, "Configure BSNL SIP credentials first")
            )
        }

        if (rawNumber.isEmpty()) {
            return Connection.createFailedConnection(
                DisconnectCause(DisconnectCause.ERROR, "Empty number")
            )
        }

        val conn = IraSipConnection(isIncoming = false, number = rawNumber)
        conn.setAddress(Uri.fromParts(PhoneAccount.SCHEME_TEL, rawNumber, null), TelecomManager.PRESENTATION_ALLOWED)
        conn.setCallerDisplayName(rawNumber, TelecomManager.PRESENTATION_ALLOWED)
        conn.setDialing()
        IraPluginHost.activeConnection = conn
        IraPluginHost.engine.call(rawNumber)
        return conn
    }

    override fun onCreateOutgoingConnectionFailed(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ) {
        IraPluginHost.appendLog("[TELECOM] onCreateOutgoingConnectionFailed: ${request?.address}")
    }

    override fun onCreateIncomingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest
    ): Connection {
        val number = request.extras?.getString("caller_number")
            ?: request.address?.schemeSpecificPart
            ?: "Unknown"
        IraPluginHost.appendLog("[TELECOM] onCreateIncomingConnection <- $number")

        val conn = IraSipConnection(isIncoming = true, number = number)
        conn.setAddress(Uri.fromParts(PhoneAccount.SCHEME_TEL, number, null), TelecomManager.PRESENTATION_ALLOWED)
        conn.setCallerDisplayName(number, TelecomManager.PRESENTATION_ALLOWED)
        conn.setRinging()
        IraPluginHost.activeConnection = conn
        return conn
    }

    override fun onCreateIncomingConnectionFailed(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest?
    ) {
        IraPluginHost.appendLog("[TELECOM] onCreateIncomingConnectionFailed")
        IraPluginHost.engine.reject()
    }
}

class IraSipConnection(
    private val isIncoming: Boolean,
    private val number: String
) : Connection() {

    init {
        connectionCapabilities = CAPABILITY_MUTE or CAPABILITY_HOLD or CAPABILITY_SUPPORT_HOLD
        audioModeIsVoip = true
        setInitializing()
    }

    override fun onAnswer() {
        IraPluginHost.appendLog("[TELECOM] onAnswer ($number)")
        IraPluginHost.engine.answer()
        setActive()
    }

    override fun onReject() {
        IraPluginHost.appendLog("[TELECOM] onReject ($number)")
        IraPluginHost.engine.reject()
        markDisconnected("rejected", DisconnectCause.REJECTED)
    }

    override fun onDisconnect() {
        IraPluginHost.appendLog("[TELECOM] onDisconnect ($number)")
        IraPluginHost.engine.hangup()
        markDisconnected("local-hangup", DisconnectCause.LOCAL)
    }

    override fun onAbort() {
        IraPluginHost.appendLog("[TELECOM] onAbort ($number)")
        IraPluginHost.engine.hangup()
        markDisconnected("aborted", DisconnectCause.CANCELED)
    }

    override fun onPlayDtmfTone(c: Char) {
        IraPluginHost.appendLog("[TELECOM] onPlayDtmfTone('$c')")
        IraPluginHost.engine.playDtmf(c)
    }

    override fun onStopDtmfTone() {
        IraPluginHost.appendLog("[TELECOM] onStopDtmfTone()")
        IraPluginHost.engine.stopDtmf()
    }

    override fun onHold() {
        IraPluginHost.appendLog("[TELECOM] onHold ($number)")
        IraPluginHost.engine.setHold(true)
        setOnHold()
    }

    override fun onUnhold() {
        IraPluginHost.appendLog("[TELECOM] onUnhold ($number)")
        IraPluginHost.engine.setHold(false)
        setActive()
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(state: CallAudioState?) {
        if (state == null) return
        IraPluginHost.engine.setMuted(state.isMuted)
        val wantSpeaker = (state.route == CallAudioState.ROUTE_SPEAKER)
        if (IraPluginHost.engine.snapshot().speakerOn != wantSpeaker) {
            IraPluginHost.engine.setSpeaker(wantSpeaker)
        }
    }

    fun syncFromEngine(snap: IraSipSnapshot) {
        when (snap.callState) {
            IraCallState.DIALING, IraCallState.TRYING, IraCallState.EARLY_MEDIA, IraCallState.RINGING_OUT -> {
                if (!isIncoming && state != STATE_DIALING) setDialing()
            }
            IraCallState.CONNECTED -> {
                if (snap.onHold) {
                    if (state != STATE_HOLDING) setOnHold()
                } else if (state != STATE_ACTIVE) {
                    setActive()
                    IraPluginHost.appendLog("[TELECOM] Connection -> ACTIVE ($number)")
                }
            }
            IraCallState.RINGING_IN -> {
                if (isIncoming && state != STATE_RINGING) setRinging()
            }
            IraCallState.IDLE -> {}
        }
    }

    fun markDisconnected(reason: String, causeCode: Int = DisconnectCause.REMOTE) {
        if (state != STATE_DISCONNECTED) {
            val code = when {
                reason.contains("fail-") -> DisconnectCause.ERROR
                reason == "hangup" -> DisconnectCause.LOCAL
                reason == "rejected" -> DisconnectCause.REJECTED
                reason == "aborted" -> DisconnectCause.CANCELED
                else -> causeCode
            }
            setDisconnected(DisconnectCause(code, reason))
            destroy()
            IraPluginHost.appendLog("[TELECOM] Connection -> DISCONNECTED ($reason)")
        }
    }
}
