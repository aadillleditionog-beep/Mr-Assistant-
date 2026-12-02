package com.example.voice

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Deterministic real-audio envelope processor driving MrOrb.
 * Strictly derived from supplied PCM samples or SpeechRecognizer dB values — zero randomness.
 */
class AudioEnvelopeProcessor(
    private val attackAlpha: Float = 0.42f,
    private val releaseAlpha: Float = 0.16f,
    private val noiseFloorDb: Float = -2.0f,
    private val peakDb: Float = 10.0f
) {
    private var smoothedLevel: Float = 0f

    fun reset() {
        smoothedLevel = 0f
    }

    /**
     * Converts Android SpeechRecognizer.onRmsChanged(rmsdB) into a smoothed 0..1 level.
     */
    fun processRecognizerRmsDb(rmsdB: Float, sensitivity: Float = 1.0f): Float {
        val normalized = ((rmsdB - noiseFloorDb) / (peakDb - noiseFloorDb)).coerceIn(0f, 1f)
        return smooth((normalized * sensitivity).coerceIn(0f, 1f))
    }

    /**
     * Computes true RMS energy from 16-bit signed little-endian PCM bytes and returns 0..1 amplitude.
     */
    fun processPcm16(bytes: ByteArray, length: Int = bytes.size, sensitivity: Float = 1.0f): Float {
        val sampleCount = (length / 2).coerceAtMost(bytes.size / 2)
        if (sampleCount <= 0) return smooth(0f)

        var sumSquares = 0.0
        for (i in 0 until sampleCount) {
            val lo = bytes[i * 2].toInt() and 0xFF
            val hi = bytes[i * 2 + 1].toInt()
            val sample = (hi shl 8) or lo
            val normalizedSample = sample.toDouble() / 32768.0
            sumSquares += normalizedSample * normalizedSample
        }
        val rms = sqrt(sumSquares / sampleCount.toDouble()).toFloat()
        val db = if (rms > 1e-5f) (20f * log10(rms.toDouble())).toFloat() else -60f
        // Map typical spoken audio (-42 dB .. -6 dB) to 0..1
        val normalized = ((db + 42f) / 36f).coerceIn(0f, 1f)
        return smooth((normalized * sensitivity).coerceIn(0f, 1f))
    }

    /**
     * Fallback approximate envelope derived from spoken character range progress (clearly labeled).
     */
    fun processApproximateRangeStep(wordLength: Int, sensitivity: Float = 1.0f): Float {
        val target = ((abs(wordLength).coerceIn(1, 12) / 12f) * 0.65f + 0.25f) * sensitivity
        return smooth(target.coerceIn(0f, 1f))
    }

    private fun smooth(target: Float): Float {
        val alpha = if (target > smoothedLevel) attackAlpha else releaseAlpha
        smoothedLevel += alpha * (target - smoothedLevel)
        return smoothedLevel.coerceIn(0f, 1f)
    }
}
