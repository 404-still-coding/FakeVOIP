package com.example.simcall

import android.net.Uri
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.DisconnectCause
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager

class SimConnectionService : ConnectionService() {

    companion object {
        @Volatile
        var activeConnection: SimConnection? = null

        fun hangUp() {
            activeConnection?.endCall()
        }
    }

    override fun onCreateOutgoingConnection(
        connectionManagerPhoneAccount: PhoneAccountHandle?,
        request: ConnectionRequest
    ): Connection {
        val connection = SimConnection()
        activeConnection = connection
        connection.setInitialized()
        connection.setActive()
        return connection
    }

    class SimConnection : Connection() {

        init {
            connectionProperties = PROPERTY_SELF_MANAGED
            setAudioModeIsVoip(true)
            setAddress(
                Uri.fromParts("tel", "simcall", null),
                TelecomManager.PRESENTATION_ALLOWED
            )
            setCallerDisplayName("SimCall", TelecomManager.PRESENTATION_ALLOWED)
        }

        fun endCall() {
            setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
            destroy()
        }

        override fun onDisconnect() {
            endCall()
        }

        override fun onAbort() {
            setDisconnected(DisconnectCause(DisconnectCause.CANCELED))
            destroy()
        }

        override fun onStateChanged(state: Int) {
            if (state == STATE_DISCONNECTED && activeConnection === this) {
                activeConnection = null
            }
        }
    }
}
