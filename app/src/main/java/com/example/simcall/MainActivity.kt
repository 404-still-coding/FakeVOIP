package com.example.simcall

import android.app.Activity
import android.content.res.ColorStateList
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.ImageButton
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var audioManager: AudioManager
    private lateinit var callButton: ImageButton
    private lateinit var statusPill: TextView
    private lateinit var actionLabel: TextView
    private lateinit var durationText: TextView
    private lateinit var modeValue: TextView

    private var silenceTrack: AudioTrack? = null
    private var inCall = false
    private var callStartMs = 0L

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
        statusPill = findViewById(R.id.status_text)
        actionLabel = findViewById(R.id.action_label)
        durationText = findViewById(R.id.duration_text)
        modeValue = findViewById(R.id.mode_value)
        audioManager = getSystemService(AudioManager::class.java)

        callButton.setOnClickListener {
            if (inCall) hangUp() else startCall()
        }
    }

    private fun startCall() {
        if (silenceTrack == null) {
            silenceTrack = buildSilenceTrack()
        }
        if (silenceTrack == null) {
            statusPill.text = "AUDIO ERROR"
            statusPill.setTextColor(getColor(R.color.red))
            return
        }
        silenceTrack?.play()
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        callStartMs = SystemClock.elapsedRealtime()
        inCall = true
        updateStatus()
    }

    private fun buildSilenceTrack(): AudioTrack? {
        return try {
            val sampleRate = 48000
            val minBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBytes <= 0) return null
            val bufferBytes = maxOf(minBytes, sampleRate * 2 / 10)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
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
            track
        } catch (e: Exception) {
            null
        }
    }

    private fun hangUp() {
        audioManager.mode = AudioManager.MODE_NORMAL
        silenceTrack?.let {
            it.stop()
            it.release()
        }
        silenceTrack = null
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
        if (inCall) {
            callButton.backgroundTintList = ColorStateList.valueOf(getColor(R.color.red))
            callButton.setImageResource(R.drawable.ic_call_end)
            callButton.contentDescription = "Hang up"
            actionLabel.text = "Hang up"
            statusPill.text = "IN CALL"
            statusPill.setTextColor(getColor(R.color.green))
            val seconds = (SystemClock.elapsedRealtime() - callStartMs) / 1000
            durationText.text = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
        } else {
            callButton.backgroundTintList = ColorStateList.valueOf(getColor(R.color.green))
            callButton.setImageResource(R.drawable.ic_call)
            callButton.contentDescription = "Start call"
            actionLabel.text = "Start call"
            statusPill.text = "IDLE"
            statusPill.setTextColor(getColor(R.color.text_muted))
            durationText.text = "00:00"
        }
        val mode = audioManager.mode
        modeValue.text = when (mode) {
            AudioManager.MODE_IN_COMMUNICATION -> "MODE_IN_COMMUNICATION"
            AudioManager.MODE_IN_CALL -> "MODE_IN_CALL"
            AudioManager.MODE_RINGTONE -> "MODE_RINGTONE"
            else -> "MODE_NORMAL"
        }
        modeValue.setTextColor(
            getColor(if (mode == AudioManager.MODE_IN_COMMUNICATION) R.color.green else R.color.text_muted)
        )
    }
}
