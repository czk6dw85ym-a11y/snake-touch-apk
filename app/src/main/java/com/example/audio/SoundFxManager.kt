package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Synthesizes procedural retro arcade sound effects on-the-fly using AudioTrack.
 * Includes distinct low-frequency thuds, sub-bass clicks, and deep power-up cues for enhanced stimulation.
 */
class SoundFxManager {

    var isSoundEnabled: Boolean = true

    private val sampleRate = 22050
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playEat() {
        if (!isSoundEnabled) return
        scope.launch {
            // Low-frequency tactile click combined with pleasant apple chime
            playLowFrequencyClick(freq = 110.0, durationMs = 60, volume = 0.6f)
            playToneSweep(startFreq = 440.0, endFreq = 720.0, durationMs = 50, volume = 0.45f)
        }
    }

    fun playGoldenApple() {
        if (!isSoundEnabled) return
        scope.launch {
            playLowFrequencyClick(freq = 82.41, durationMs = 90, volume = 0.65f) // Deep sub-bass thud
            playNoteSequence(listOf(220.0, 440.0, 659.25, 880.0), durationMs = 40, volume = 0.6f)
        }
    }

    fun playPowerup() {
        if (!isSoundEnabled) return
        scope.launch {
            // Distinct low-frequency resonant thud paired with power-up chime
            playLowFrequencyClick(freq = 98.0, durationMs = 80, volume = 0.7f)
            playNoteSequence(listOf(330.0, 493.88, 659.25, 987.77), durationMs = 45, volume = 0.55f)
        }
    }

    fun playTurn() {
        if (!isSoundEnabled) return
        scope.launch {
            playToneSweep(startFreq = 261.63, endFreq = 349.23, durationMs = 25, volume = 0.25f)
        }
    }

    fun playBoost() {
        if (!isSoundEnabled) return
        scope.launch {
            playLowFrequencyClick(freq = 146.83, durationMs = 40, volume = 0.4f)
        }
    }

    fun playBomb() {
        if (!isSoundEnabled) return
        scope.launch {
            playLowFrequencyClick(freq = 65.41, durationMs = 180, volume = 0.8f) // Heavy sub-bass explosion
            playNoise(durationMs = 150, volume = 0.7f)
        }
    }

    fun playGameOver() {
        if (!isSoundEnabled) return
        scope.launch {
            playLowFrequencyClick(freq = 55.0, durationMs = 250, volume = 0.85f)
            playNoteSequence(listOf(329.63, 261.63, 196.00, 130.81), durationMs = 110, volume = 0.65f)
        }
    }

    /**
     * Synthesizes a distinct low-frequency click / sub-bass thud for enhanced stimulation.
     */
    private fun playLowFrequencyClick(freq: Double, durationMs: Int, volume: Float) {
        try {
            val numSamples = (sampleRate * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val angularFreq = 2.0 * Math.PI * freq / sampleRate
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val envelope = (1.0 - progress) * (1.0 - progress) // exponential decay for snappy click
                val sample = sin(i * angularFreq) * Short.MAX_VALUE * volume * envelope
                buffer[i] = sample.toInt().toShort()
            }
            writeAudio(buffer)
        } catch (_: Exception) {}
    }

    private fun playTone(freq: Double, durationMs: Int, volume: Float) {
        try {
            val numSamples = (sampleRate * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val angularFreq = 2.0 * Math.PI * freq / sampleRate
            for (i in 0 until numSamples) {
                val envelope = (1.0 - (i.toDouble() / numSamples))
                buffer[i] = (sin(i * angularFreq) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
            }
            writeAudio(buffer)
        } catch (_: Exception) {}
    }

    private fun playToneSweep(startFreq: Double, endFreq: Double, durationMs: Int, volume: Float) {
        try {
            val numSamples = (sampleRate * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            var currentPhase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * t
                val phaseInc = 2.0 * Math.PI * currentFreq / sampleRate
                currentPhase += phaseInc
                val envelope = (1.0 - t)
                buffer[i] = (sin(currentPhase) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
            }
            writeAudio(buffer)
        } catch (_: Exception) {}
    }

    private fun playNoteSequence(frequencies: List<Double>, durationMs: Int, volume: Float) {
        try {
            val totalSamples = (sampleRate * durationMs / 1000) * frequencies.size
            val buffer = ShortArray(totalSamples)
            var offset = 0
            val samplesPerNote = sampleRate * durationMs / 1000

            frequencies.forEach { freq ->
                val angularFreq = 2.0 * Math.PI * freq / sampleRate
                for (i in 0 until samplesPerNote) {
                    val envelope = 1.0 - (i.toDouble() / samplesPerNote * 0.4)
                    buffer[offset + i] = (sin(i * angularFreq) * Short.MAX_VALUE * volume * envelope).toInt().toShort()
                }
                offset += samplesPerNote
            }
            writeAudio(buffer)
        } catch (_: Exception) {}
    }

    private fun playNoise(durationMs: Int, volume: Float) {
        try {
            val numSamples = (sampleRate * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val random = java.util.Random()
            for (i in 0 until numSamples) {
                val envelope = (1.0 - (i.toDouble() / numSamples))
                val sample = (random.nextFloat() * 2f - 1f) * Short.MAX_VALUE * volume * envelope
                buffer[i] = sample.toInt().toShort()
            }
            writeAudio(buffer)
        } catch (_: Exception) {}
    }

    private fun writeAudio(buffer: ShortArray) {
        val audioTrack = AudioTrack.Builder()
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

        audioTrack.write(buffer, 0, buffer.size)
        audioTrack.play()
        audioTrack.setNotificationMarkerPosition(buffer.size)
        audioTrack.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(track: AudioTrack) {
                track.release()
            }
            override fun onPeriodicNotification(track: AudioTrack) {}
        })
    }
}
