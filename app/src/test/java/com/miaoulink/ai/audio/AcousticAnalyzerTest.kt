package com.miaoulink.ai.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class AcousticAnalyzerTest {
    @Test
    fun detectsStableTonalSignal() {
        val report = AcousticAnalyzer.analyze(createPcm(frequencyHz = 440.0), 16_000)
        assertEquals("tonal", report.kind)
        assertNotNull(report.estimatedPitchHz)
        assertTrue(kotlin.math.abs(report.estimatedPitchHz!! - 440) < 30)
    }

    @Test
    fun detectsLowPeriodicSignalAsLowContinuous() {
        val report = AcousticAnalyzer.analyze(createPcm(frequencyHz = 100.0), 16_000)
        assertEquals("low_continuous", report.kind)
        assertEquals(100, report.estimatedPitchHz ?: -1)
    }

    @Test
    fun classifiesBroadbandNoiseWithoutClaimingAnIntent() {
        val report = AcousticAnalyzer.analyze(createPcm(noise = true), 16_000)
        assertEquals("broadband", report.kind)
        assertTrue(report.estimatedPitchHz == null)
    }

    @Test
    fun classifiesSilenceAsQuiet() {
        val report = AcousticAnalyzer.analyze(createPcm(), 16_000)
        assertEquals("quiet", report.kind)
    }

    private fun createPcm(
        frequencyHz: Double? = null,
        seconds: Double = 1.0,
        noise: Boolean = false
    ): ByteArray {
        val sampleRate = 16_000
        val count = (sampleRate * seconds).toInt()
        val output = ByteArray(count * 2)
        val random = Random(42)
        for (i in 0 until count) {
            val sample = when {
                noise -> (random.nextDouble(-0.3, 0.3) * Short.MAX_VALUE).toInt()
                frequencyHz != null -> (sin(2.0 * PI * frequencyHz * i / sampleRate) * 8_000).toInt()
                else -> 0
            }.toShort().toInt()
            output[i * 2] = (sample and 0xff).toByte()
            output[i * 2 + 1] = ((sample shr 8) and 0xff).toByte()
        }
        return output
    }
}
