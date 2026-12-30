package com.miaoulink.ai.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.io.File

data class CaptureResult(
    val file: File,
    val report: AcousticReport
)

class AudioCapture(private val recordingsDirectory: File) {
    fun capture(seconds: Int = 6): CaptureResult {
        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBufferBytes = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
        if (minBufferBytes <= 0) throw IllegalStateException("Audio input is not supported on this device.")

        val bufferSamples = maxOf(minBufferBytes / 2, 2_048)
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            encoding,
            bufferSamples * 2
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Audio recorder could not be initialized.")
        }

        val pcm = ByteArrayOutputStream(sampleRate * seconds * 2)
        val buffer = ShortArray(2_048)
        val targetSamples = sampleRate * seconds
        var capturedSamples = 0
        var started = false

        try {
            recorder.startRecording()
            started = true
            while (capturedSamples < targetSamples) {
                val requested = minOf(buffer.size, targetSamples - capturedSamples)
                val count = recorder.read(buffer, 0, requested, AudioRecord.READ_BLOCKING)
                if (count < 0) throw IllegalStateException("Microphone read failed: $count")
                if (count == 0) continue
                for (i in 0 until count) {
                    val value = buffer[i].toInt()
                    pcm.write(value and 0xff)
                    pcm.write((value shr 8) and 0xff)
                }
                capturedSamples += count
            }
        } finally {
            if (started) {
                try { recorder.stop() } catch (_: IllegalStateException) { }
            }
            recorder.release()
        }

        val bytes = pcm.toByteArray()
        if (bytes.isEmpty()) throw IllegalStateException("No audio was captured.")
        if (!recordingsDirectory.exists() && !recordingsDirectory.mkdirs()) {
            throw IllegalStateException("Could not create the recordings folder.")
        }
        val file = File(recordingsDirectory, "miaou_${System.currentTimeMillis()}.wav")
        WavFile.writeMonoPcm16(file, bytes, sampleRate)
        return CaptureResult(file, AcousticAnalyzer.analyze(bytes, sampleRate))
    }
}
