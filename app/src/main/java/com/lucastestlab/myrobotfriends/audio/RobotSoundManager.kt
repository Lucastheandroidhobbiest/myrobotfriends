package com.lucastestlab.myrobotfriends.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

class RobotSoundManager {
    var soundEnabled: Boolean = true

    private val sampleRate = 44100
    private val scope = CoroutineScope(Dispatchers.Default)
    private var motorHumTrack: AudioTrack? = null
    private var isMotorHumPlaying = false

    fun playBleep() {
        if (!soundEnabled) return
        scope.launch {
            val audioData = generateToneSlide(800f, 1200f, 0.08f)
            playTone(audioData)
        }
    }

    fun playHappySqueak() {
        if (!soundEnabled) return
        scope.launch {
            val audioData = generateToneSlide(400f, 900f, 0.15f)
            playTone(audioData)
        }
    }

    fun playSadWhine() {
        if (!soundEnabled) return
        scope.launch {
            val audioData = generateToneSlide(600f, 200f, 0.22f)
            playTone(audioData)
        }
    }

    fun playChime(freq: Float) {
        if (!soundEnabled) return
        scope.launch {
            val audioData = generatePureTone(freq, 0.18f)
            playTone(audioData)
        }
    }

    fun playFanfare() {
        if (!soundEnabled) return
        scope.launch {
            val note1 = generatePureTone(523.25f, 0.10f) // C5
            val note2 = generatePureTone(659.25f, 0.10f) // E5
            val note3 = generatePureTone(783.99f, 0.25f) // G5
            playTone(note1)
            delay(100)
            playTone(note2)
            delay(100)
            playTone(note3)
        }
    }

    fun playMotorHum() {
        if (!soundEnabled || isMotorHumPlaying) return
        isMotorHumPlaying = true
        scope.launch {
            try {
                val numSamples = (sampleRate * 0.3f).toInt()
                val buffer = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val freq = 120.0 + 15.0 * sin(2.0 * Math.PI * 8.0 * t)
                    val sample = (sin(2.0 * Math.PI * freq * t) * 8000.0).toInt().toShort()
                    buffer[i] = sample
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.setLoopPoints(0, numSamples, -1)
                track.play()
                motorHumTrack = track
            } catch (_: Exception) {
                isMotorHumPlaying = false
            }
        }
    }

    fun stopMotorHum() {
        isMotorHumPlaying = false
        motorHumTrack?.apply {
            try {
                stop()
                release()
            } catch (_: Exception) {}
        }
        motorHumTrack = null
    }

    private fun generatePureTone(freq: Float, durationSec: Float): ShortArray {
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val fadeOut = 1.0 - (i.toDouble() / numSamples)
            val sample = (sin(2.0 * Math.PI * freq * t) * 20000.0 * fadeOut).toInt().toShort()
            buffer[i] = sample
        }
        return buffer
    }

    private fun generateToneSlide(startFreq: Float, endFreq: Float, durationSec: Float): ShortArray {
        val numSamples = (sampleRate * durationSec).toInt()
        val buffer = ShortArray(numSamples)
        var currentPhase = 0.0
        for (i in 0 until numSamples) {
            val progress = i.toDouble() / numSamples
            val currentFreq = startFreq + (endFreq - startFreq) * progress
            val deltaPhase = 2.0 * Math.PI * currentFreq / sampleRate
            currentPhase += deltaPhase
            val fadeOut = sin(progress * Math.PI)
            val sample = (sin(currentPhase) * 22000.0 * fadeOut).toInt().toShort()
            buffer[i] = sample
        }
        return buffer
    }

    private fun playTone(buffer: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()

            scope.launch {
                val durationMs = (buffer.size.toFloat() / sampleRate * 1000).toLong() + 50
                delay(durationMs)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    fun release() {
        stopMotorHum()
    }
}
