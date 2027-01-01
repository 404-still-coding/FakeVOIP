package com.example.simcall

import android.app.Activity
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var audioManager: AudioManager
    private lateinit var callButton: Button
    private lateinit var statusText: TextView

    private var focusRequest: AudioFocusRequest? = null
    private var silenceTrack: AudioTrack? = null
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
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener { }
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)

        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION

        silenceTrack = buildSilenceTrack(attributes)?.apply { play() }
        inCall = true
        updateStatus()
    }

    private fun buildSilenceTrack(attributes: AudioAttributes): AudioTrack? {
        val sampleRate = 16000
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBytes <= 0) return null
        val bufferBytes = maxOf(minBytes, sampleRate * 2 / 10)
        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(ByteArray(bufferBytes), 0, bufferBytes)
        track.setLoopPoints(0, bufferBytes / 2, -1)
        return track
    }

    private fun hangUp() {
        silenceTrack?.let {
            it.stop()
            it.release()
        }
        silenceTrack = null
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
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
