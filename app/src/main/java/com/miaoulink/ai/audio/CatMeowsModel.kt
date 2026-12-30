package com.miaoulink.ai.audio

import kotlin.math.*

/** Linear model trained on CatMeows (Ludovico et al.), NON-COMMERCIAL use only. */
class CatMeowsModel(csv: String) {
    private val w = csv.trim().lines().map { l -> l.split(",").map { it.toDouble() } }
    private val edges = DoubleArray(28) { 700 * (10.0.pow(it * 2146.0 / 27 / 2595) - 1) }

    /** 0 = brushing, 1 = waiting for food, 2 = isolation. [pcm] is 16-bit mono at 8 kHz. */
    fun predict(pcm: ByteArray): Int? {
        val x = DoubleArray(pcm.size / 2) { ((pcm[2 * it + 1].toInt() shl 8) or (pcm[2 * it].toInt() and 255)) / 32768.0 }
        val peak = x.maxOfOrNull { abs(it) } ?: return null
        if (peak == 0.0 || x.size <= 640) return null
        var frames = (0 until x.size - 512 step 128).map { s ->
            DoubleArray(512) { x[s + it] / peak * (0.5 - 0.5 * cos(2 * PI * it / 511)) }
        }
        val energy = frames.map { f -> f.sumOf { it * it } }
        frames = frames.filterIndexed { i, _ -> energy[i] > energy.max() * 0.06 }
        val c = frames.map { frame ->
            val (re, im) = fft(frame, DoubleArray(512))
            val bands = DoubleArray(26) { b ->
                var sum = 0.0
                for (k in 0..256) {
                    val hz = k * 8000.0 / 512
                    val h = max(0.0, min((hz - edges[b]) / (edges[b + 1] - edges[b]), (edges[b + 2] - hz) / (edges[b + 2] - edges[b + 1])))
                    sum += h * (re[k] * re[k] + im[k] * im[k])
                }
                ln(sum + 1e-8)
            }
            DoubleArray(13) { n ->
                sqrt((if (n == 0) 1.0 else 2.0) / 26) * bands.indices.sumOf { bands[it] * cos(PI * n * (2 * it + 1) / 52) }
            }
        }
        fun sd(v: List<Double>): Double { val m = v.average(); return sqrt(v.sumOf { (it - m) * (it - m) } / v.size) }
        if (c.size < 2) return null
        val f = List(13) { n -> c.sumOf { it[n] } / c.size } +
            List(13) { n -> sd(c.map { it[n] }) } +
            List(13) { n -> sd((1 until c.size).map { c[it][n] - c[it - 1][n] }) } +
            (c.size * 0.016)
        val scores = (2..4).map { r -> w[r].last() + f.indices.sumOf { w[r][it] * (f[it] - w[0][it]) / w[1][it] } }
        return scores.indices.maxByOrNull { scores[it] }
    }

    private fun fft(re: DoubleArray, im: DoubleArray): Pair<DoubleArray, DoubleArray> {
        val n = re.size
        if (n == 1) return re to im
        val (er, ei) = fft(DoubleArray(n / 2) { re[2 * it] }, DoubleArray(n / 2) { im[2 * it] })
        val (or, oi) = fft(DoubleArray(n / 2) { re[2 * it + 1] }, DoubleArray(n / 2) { im[2 * it + 1] })
        val outR = DoubleArray(n); val outI = DoubleArray(n)
        for (k in 0 until n / 2) {
            val a = -2 * PI * k / n
            val tr = cos(a) * or[k] - sin(a) * oi[k]; val ti = sin(a) * or[k] + cos(a) * oi[k]
            outR[k] = er[k] + tr; outI[k] = ei[k] + ti
            outR[k + n / 2] = er[k] - tr; outI[k + n / 2] = ei[k] - ti
        }
        return outR to outI
    }
}
