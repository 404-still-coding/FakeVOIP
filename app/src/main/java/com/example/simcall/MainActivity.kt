package com.example.simcall

import android.app.Activity
import android.content.ComponentName
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var telecomManager: TelecomManager
    private lateinit var audioManager: AudioManager
    private lateinit var phoneAccountHandle: PhoneAccountHandle
    private lateinit var callButton: Button
    private lateinit var statusText: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val statusTicker = object : Runnable {
        override fun run() {
            updateStatus()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        callButton = findViewById(R.id.call_button)
        statusText = findViewById(R.id.status_text)

        telecomManager = getSystemService(TelecomManager::class.java)
        audioManager = getSystemService(AudioManager::class.java)

        phoneAccountHandle = PhoneAccountHandle(
            ComponentName(this, SimConnectionService::class.java),
            "sim-call-account"
        )
        val phoneAccount = PhoneAccount.builder(phoneAccountHandle, "SimCall")
            .setCapabilities(PhoneAccount.CAPABILITY_SELF_MANAGED)
            .build()
        telecomManager.registerPhoneAccount(phoneAccount)

        callButton.setOnClickListener {
            if (SimConnectionService.activeConnection == null) {
                startCall()
            } else {
                SimConnectionService.hangUp()
            }
        }
    }

    private fun startCall() {
        val extras = Bundle().apply {
            putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, phoneAccountHandle)
        }
        try {
            telecomManager.placeCall(Uri.fromParts("tel", "simcall", null), extras)
        } catch (e: SecurityException) {
            statusText.text = "placeCall failed: ${e.message}"
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(statusTicker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(statusTicker)
    }

    private fun updateStatus() {
        val inCall = SimConnectionService.activeConnection != null
        callButton.text = if (inCall) "Hang up" else "Start call"
        val modeName = when (audioManager.mode) {
            AudioManager.MODE_IN_COMMUNICATION -> "MODE_IN_COMMUNICATION (VoIP call pipeline)"
            AudioManager.MODE_IN_CALL -> "MODE_IN_CALL (cellular call)"
            AudioManager.MODE_RINGTONE -> "MODE_RINGTONE"
            else -> "MODE_NORMAL"
        }
        statusText.text = "Call: ${if (inCall) "ACTIVE" else "idle"}\nAudio mode: $modeName"
    }
}
