package com.miaoulink.ai.audio

import android.content.Context
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates short, low-amplitude synthetic cues. These are not cat sounds and
 * must never be presented as a translation or as scientifically validated signals.
 */
object CatCueGenerator {
    private const val SAMPLE_RATE = 22_050
    private const val AMPLITUDE = 0.075

    fun generate(context: Context, cue: String): File {
        val pcm = ByteArrayOutputStream()
        when (cue) {
            "food" -> {
                appendTone(pcm, 500.0, 850.0, 350)
                appendSilence(pcm, 150)
                appendTone(pcm, 850.0, 600.0, 350)
            }
            "play" -> {
                appendTone(pcm, 620.0, 690.0, 130)
                appendSilence(pcm, 100)
                appendTone(pcm, 740.0, 810.0, 130)
                appendSilence(pcm, 180)
                appendTone(pcm, 620.0, 690.0, 130)
            }
            "attention" -> {
                appendTone(pcm, 480.0, 520.0, 150)
                appendSilence(pcm, 130)
                appendTone(pcm, 480.0, 520.0, 150)
            }
            "calm" -> appendTone(pcm, 420.0, 310.0, 520)
            else -> throw IllegalArgumentException("Unknown cue: $cue")
        }

        val directory = File(context.cacheDir, "generated_cues")
        if (!directory.exists()) directory.mkdirs()
        val file = File(directory, "${cue}_${System.currentTimeMillis()}.wav")
        WavFile.writeMonoPcm16(file, pcm.toByteArray(), SAMPLE_RATE)
        return file
    }

    private fun appendTone(output: ByteArrayOutputStream, startHz: Double, endHz: Double, durationMs: Int) {
        val count = SAMPLE_RATE * durationMs / 1_000
        val durationSeconds = durationMs / 1_000.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val sweep = (endHz - startHz) / durationSeconds
            val phase = 2.0 * PI * (startHz * t + 0.5 * sweep * t * t)
            val fadeIn = min(1.0, i / 180.0)
            val fadeOut = min(1.0, (count - 1 - i) / 300.0)
            val envelope = min(fadeIn, fadeOut).coerceAtLeast(0.0)
            val sample = ((sin(phase) + 0.5 * sin(2 * phase) + 0.25 * sin(3 * phase)) / 1.75 * AMPLITUDE * envelope * Short.MAX_VALUE).toInt()
            output.write(sample and 0xff)
            output.write((sample shr 8) and 0xff)
        }
    }

    private fun appendSilence(output: ByteArrayOutputStream, durationMs: Int) {
        val bytes = SAMPLE_RATE * durationMs / 1_000 * 2
        repeat(bytes) { output.write(0) }
    }
}
