package com.example.diagnostics

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure local PCM audio synthesizer using Android AudioTrack:
 * - 165 Hz Speaker Water-Eject acoustic pulse wave (modulated low-frequency excursion)
 * - Pure Sine Wave frequency tests (100 Hz / 440 Hz / 1 kHz / 4 kHz / 8 kHz)
 * - Left / Stereo / Right channel balance testing
 * Zero external media files, zero network calls, zero permissions required.
 */
object HardwareLabAudioEngine {

    enum class ChannelMode(val label: String) {
        LEFT("Left"),
        STEREO("Stereo"),
        RIGHT("Right")
    }

    private const val SAMPLE_RATE = 44_100

    /**
     * Generates a 16-bit stereo PCM buffer for a sine tone (or 165 Hz pulsing water-eject tone).
     * Pure-JVM testable without Android audio hardware.
     */
    fun generatePcmStereoChunk(
        frequencyHz: Double,
        sampleCount: Int,
        startSampleIndex: Long,
        channelMode: ChannelMode,
        pulseModulationHz: Double = 0.0,
        amplitude: Double = 0.65
    ): ShortArray {
        val out = ShortArray(sampleCount * 2)
        val twoPiOverRate = 2.0 * PI / SAMPLE_RATE
        for (i in 0 until sampleCount) {
            val t = startSampleIndex + i
            val carrier = sin(twoPiOverRate * frequencyHz * t)
            val env = if (pulseModulationHz > 0.0) {
                0.55 + 0.45 * sin(twoPiOverRate * pulseModulationHz * t)
            } else {
                1.0
            }
            val sample = (carrier * env * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
            val left = if (channelMode == ChannelMode.RIGHT) 0.toShort() else sample
            val right = if (channelMode == ChannelMode.LEFT) 0.toShort() else sample
            out[i * 2] = left
            out[i * 2 + 1] = right
        }
        return out
    }

    /**
     * Plays a continuous tone (or 165 Hz water-eject pulse) until cancelled or [durationMs] elapses.
     */
    suspend fun playTone(
        frequencyHz: Double,
        durationMs: Long,
        channelMode: ChannelMode = ChannelMode.STEREO,
        pulseModulationHz: Double = 0.0,
        onProgress: (Float) -> Unit = {}
    ) = withContext(Dispatchers.Default) {
        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(minBufBytes * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val totalSamples = (SAMPLE_RATE * durationMs) / 1000L
        val chunkSamples = 2048
        var writtenSamples = 0L

        try {
            audioTrack.play()
            while (currentCoroutineContext().isActive && writtenSamples < totalSamples) {
                val remaining = (totalSamples - writtenSamples).toInt().coerceAtMost(chunkSamples)
                val chunk = generatePcmStereoChunk(
                    frequencyHz = frequencyHz,
                    sampleCount = remaining,
                    startSampleIndex = writtenSamples,
                    channelMode = channelMode,
                    pulseModulationHz = pulseModulationHz
                )
                val written = audioTrack.write(chunk, 0, chunk.size)
                if (written <= 0) break
                writtenSamples += remaining
                onProgress((writtenSamples.toFloat() / totalSamples.toFloat()).coerceIn(0f, 1f))
            }
        } catch (_: Exception) {
            // Gracefully handle audio focus / hardware unavailability
        } finally {
            try {
                audioTrack.stop()
            } catch (_: Exception) {
            }
            try {
                audioTrack.release()
            } catch (_: Exception) {
            }
        }
    }
}
