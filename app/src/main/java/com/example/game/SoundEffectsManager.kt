package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var enabled: Boolean = true

    fun playShoot() {
        if (!enabled) return
        playSweep(startHz = 320f, endHz = 680f, durationMs = 70, volume = 0.20f)
    }

    fun playBounce() {
        if (!enabled) return
        playSweep(startHz = 520f, endHz = 380f, durationMs = 45, volume = 0.14f)
    }

    fun playPop(combo: Int = 1) {
        if (!enabled) return
        val pitchBoost = 1f + ((combo - 1).coerceIn(0, 6) * 0.11f)
        playSweep(startHz = 440f * pitchBoost, endHz = 920f * pitchBoost, durationMs = 85, volume = 0.26f)
    }

    fun playBomb() {
        if (!enabled) return
        playSweep(startHz = 180f, endHz = 55f, durationMs = 200, volume = 0.32f)
    }

    fun playColorBomb() {
        if (!enabled) return
        scope.launch {
            playToneAsync(587.33f, 70, 0.24f)
            playToneAsync(880.0f, 80, 0.26f)
            playToneAsync(1174.66f, 160, 0.28f)
        }
    }

    fun playWin() {
        if (!enabled) return
        scope.launch {
            playToneAsync(523.25f, 85, 0.24f)
            playToneAsync(659.25f, 85, 0.24f)
            playToneAsync(783.99f, 85, 0.24f)
            playToneAsync(1046.50f, 210, 0.26f)
        }
    }

    fun playGameOver() {
        if (!enabled) return
        scope.launch {
            playToneAsync(392.0f, 110, 0.22f)
            playToneAsync(329.63f, 110, 0.22f)
            playToneAsync(261.63f, 220, 0.24f)
        }
    }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val numSamples = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(numSamples)
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / numSamples
                    val freq = startHz + (endHz - startHz) * t
                    val env = exp(-4.5f * t)
                    phase += 2.0 * PI * freq / sampleRate
                    val sample = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                    buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playBuffer(buffer)
            }
        }
    }

    private suspend fun playToneAsync(freqHz: Float, durationMs: Int, volume: Float) {
        runCatching {
            val numSamples = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(numSamples)
            for (i in 0 until numSamples) {
                val t = i.toFloat() / numSamples
                val env = exp(-3.5f * t)
                val angle = 2.0 * PI * freqHz * i / sampleRate
                val sample = (sin(angle) * env * volume * Short.MAX_VALUE).toInt()
                buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playBuffer(buffer)
        }
    }

    private suspend fun playBuffer(buffer: ShortArray) {
        val byteSize = buffer.size * 2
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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(byteSize)
            .build()

        track.write(buffer, 0, buffer.size)
        track.play()
        val sleepMs = (buffer.size * 1000L) / sampleRate + 25L
        delay(sleepMs)
        track.stop()
        track.release()
    }
}
