package com.miaoulink.ai.audio

import kotlin.math.sqrt

/**
 * A deliberately small, transparent acoustic feature extractor.
 * It does not infer a cat's intention, emotion, or a sentence in "cat language".
 */
data class AcousticReport(
    val kind: String,
    val rms: Double,
    val zeroCrossingRate: Double,
    val estimatedPitchHz: Int?
)

object AcousticAnalyzer {
    /** Longest audible passage (20 ms frames, gaps up to 100 ms), or an empty array. */
    fun activeSegment(pcm: ByteArray, sampleRate: Int): ByteArray {
        val size = sampleRate / 50 * 2
        val levels = (0 until pcm.size / size).map { f ->
            var sum = 0.0
            for (i in f * size until (f + 1) * size step 2) {
                val v = ((pcm[i + 1].toInt() shl 8) or (pcm[i].toInt() and 255)) / 32768.0
                sum += v * v
            }
            sqrt(sum / (size / 2))
        }
        val threshold = maxOf(0.008, (levels.maxOrNull() ?: 0.0) * 0.25)
        var start = -1; var last = -1; var from = 0; var to = 0
        for ((i, level) in levels.withIndex()) {
            if (level < threshold) continue
            if (start < 0 || i - last > 6) start = i
            last = i
            if (i + 1 - start > to - from) { from = start; to = i + 1 }
        }
        return pcm.copyOfRange(from * size, to * size)
    }

    fun analyze(recording: ByteArray, sampleRate: Int): AcousticReport {
        val pcm16LittleEndian = activeSegment(recording, sampleRate)
        if (pcm16LittleEndian.size < 4) {
            if (recording.size >= 4) return AcousticReport("quiet", 0.0, 0.0, null)
            return AcousticReport("uncertain", 0.0, 0.0, null)
        }

        val sampleCount = pcm16LittleEndian.size / 2
        val samples = ShortArray(sampleCount)
        var squareSum = 0.0
        var crossings = 0
        var previous = 0
        var peak = 0

        for (i in 0 until sampleCount) {
            val lo = pcm16LittleEndian[i * 2].toInt() and 0xff
            val hi = pcm16LittleEndian[i * 2 + 1].toInt()
            val value = ((hi shl 8) or lo).toShort()
            samples[i] = value
            val normalized = value.toDouble() / Short.MAX_VALUE.toDouble()
            squareSum += normalized * normalized
            peak = maxOf(peak, kotlin.math.abs(value.toInt()))
            if (i > 0 && ((value >= 0 && previous < 0) || (value < 0 && previous >= 0))) {
                crossings++
            }
            previous = value.toInt()
        }

        val rms = sqrt(squareSum / sampleCount.toDouble())
        val zcr = crossings.toDouble() / sampleCount.toDouble()
        val pitch = estimatePitch(samples, sampleRate)

        val kind = when {
            peak < 180 -> "quiet"
            pitch != null && pitch < 150 && zcr < 0.16 -> "low_continuous"
            pitch != null && pitch in 150..1_600 -> "tonal"
            zcr > 0.18 -> "broadband"
            else -> "uncertain"
        }

        return AcousticReport(kind, rms, zcr, pitch)
    }

    /** Returns a rough pitch estimate only when periodicity is sufficiently visible. */
    private fun estimatePitch(samples: ShortArray, sampleRate: Int): Int? {
        val windowSize = minOf(samples.size, 4_096)
        if (windowSize < 1_024) return null
        val start = (samples.size - windowSize) / 2
        val values = DoubleArray(windowSize) { samples[start + it].toDouble() / 32_768.0 }
        val mean = values.average()
        for (i in values.indices) values[i] -= mean

        var energy = 0.0
        for (v in values) energy += v * v
        if (energy < 0.0001) return null

        val minLag = (sampleRate / 1_600).coerceAtLeast(1)
        val maxLag = minOf(sampleRate / 25, windowSize / 2)
        val correlations = DoubleArray(maxLag + 2)
        var globalPeak = 0.0

        for (lag in minLag..maxLag) {
            var cross = 0.0
            var leftEnergy = 0.0
            var rightEnergy = 0.0
            val limit = windowSize - lag
            var i = 0
            while (i < limit) {
                val left = values[i]
                val right = values[i + lag]
                cross += left * right
                leftEnergy += left * left
                rightEnergy += right * right
                i++
            }
            val denominator = sqrt(leftEnergy * rightEnergy)
            val correlation = if (denominator > 0.0) cross / denominator else 0.0
            correlations[lag] = correlation
            if (correlation > globalPeak) globalPeak = correlation
        }

        if (globalPeak < 0.40) return null

        // Select the earliest strong local maximum. Choosing only the global
        // maximum can mistake an integer multiple of the true period for the
        // fundamental frequency (a common octave/subharmonic error).
        var selectedLag = -1
        val requiredPeak = maxOf(0.50, globalPeak * 0.82)
        for (lag in (minLag + 1) until maxLag) {
            val current = correlations[lag]
            if (current >= requiredPeak && current >= correlations[lag - 1] && current >= correlations[lag + 1]) {
                selectedLag = lag
                break
            }
        }
        if (selectedLag <= 0) return null
        val frequency = sampleRate.toDouble() / selectedLag.toDouble()
        return frequency.takeIf { it in 25.0..1_600.0 }?.toInt()
    }
}
