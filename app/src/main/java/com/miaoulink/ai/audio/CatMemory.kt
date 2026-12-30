package com.miaoulink.ai.audio

import kotlin.math.*

/** Compares a sound with earlier labelled sounds of the same cat. A resemblance, not a translation. */
object CatMemory {
    data class Example(val label: String, val features: DoubleArray)
    data class Guess(val label: String?, val trials: Int, val correct: Int, val baseline: Int)

    fun features(pcm: ByteArray, rate: Int): DoubleArray? {
        val s = AcousticAnalyzer.activeSegment(pcm, rate)
        if (s.size < 2048) return null
        val x = DoubleArray(s.size / 2) { ((s[2 * it + 1].toInt() shl 8) or (s[2 * it].toInt() and 255)) / 32768.0 }
        val bands = doubleArrayOf(150.0, 300.0, 500.0, 750.0, 1100.0, 1600.0, 2400.0, 3600.0).map { hz ->
            val c = 2 * cos(2 * PI * hz / rate)
            var total = 0.0
            for (start in 0..x.size - 512 step 512) {
                var a = 0.0; var b = 0.0
                for (i in start until start + 512) { val n = x[i] + c * a - b; b = a; a = n }
                total += a * a + b * b - c * a * b
            }
            ln(total + 1e-9)
        }
        val mean = bands.average()
        val pitch = AcousticAnalyzer.analyze(pcm, rate).estimatedPitchHz
        return (bands.map { (it - mean) / 4 } +
            listOf(if (pitch == null) 0.0 else ln(pitch / 100.0), ln(x.size.toDouble() / rate))).toDoubleArray()
    }

    private fun nearest(past: List<Example>, f: DoubleArray): String? {
        val near = past.map { e -> e.label to sqrt(f.indices.sumOf { (f[it] - e.features[it]).pow(2) }) }
            .sortedBy { it.second }.take(3)
        if (near.isEmpty() || near[0].second > 2.5) return null
        return near.groupBy { it.first }.maxByOrNull { it.value.size }?.takeIf { it.value.size >= 2 }?.key
    }

    /** [history] is oldest first. Each past sound is predicted only from those before it. */
    fun guess(history: List<Example>, f: DoubleArray): Guess {
        var trials = 0; var correct = 0; var baseline = 0
        for (i in 5 until history.size) {
            val past = history.subList(0, i)
            trials++
            if (nearest(past, history[i].features) == history[i].label) correct++
            val usual = past.groupingBy { it.label }.eachCount().maxByOrNull { it.value }?.key
            if (usual == history[i].label) baseline++
        }
        val reliable = trials >= 10 && correct > baseline
        return Guess(if (reliable) nearest(history, f) else null, trials, correct, baseline)
    }
}
