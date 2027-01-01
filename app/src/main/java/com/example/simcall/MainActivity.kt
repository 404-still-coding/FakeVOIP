package com.example.simcall

import android.app.Activity
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var audioManager: AudioManager
    private lateinit var callButton: Button
    private lateinit var statusText: TextView

    private var inCall = false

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
        audioManager = getSystemService(AudioManager::class.java)

        callButton.setOnClickListener {
            if (inCall) hangUp() else startCall()
        }
    }

    private fun startCall() {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        inCall = true
        updateStatus()
    }

    private fun hangUp() {
        audioManager.mode = AudioManager.MODE_NORMAL
        inCall = false
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        handler.post(statusTicker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(statusTicker)
    }

    override fun onDestroy() {
        if (inCall) hangUp()
        super.onDestroy()
    }

    private fun updateStatus() {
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
