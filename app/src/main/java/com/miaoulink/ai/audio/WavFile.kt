package com.miaoulink.ai.audio

import java.io.File
import java.io.FileOutputStream

object WavFile {
    fun writeMonoPcm16(file: File, pcmBytes: ByteArray, sampleRate: Int) {
        val dataSize = pcmBytes.size
        FileOutputStream(file).use { output ->
            output.writeAscii("RIFF")
            output.writeIntLe(dataSize + 36)
            output.writeAscii("WAVE")
            output.writeAscii("fmt ")
            output.writeIntLe(16)
            output.writeShortLe(1) // PCM
            output.writeShortLe(1) // mono
            output.writeIntLe(sampleRate)
            output.writeIntLe(sampleRate * 2) // byte rate
            output.writeShortLe(2) // block align
            output.writeShortLe(16) // bits per sample
            output.writeAscii("data")
            output.writeIntLe(dataSize)
            output.write(pcmBytes)
            output.flush()
        }
    }

    private fun FileOutputStream.writeAscii(value: String) {
        write(value.toByteArray(Charsets.US_ASCII))
    }

    private fun FileOutputStream.writeShortLe(value: Int) {
        write(value and 0xff)
        write((value ushr 8) and 0xff)
    }

    private fun FileOutputStream.writeIntLe(value: Int) {
        write(value and 0xff)
        write((value ushr 8) and 0xff)
        write((value ushr 16) and 0xff)
        write((value ushr 24) and 0xff)
    }
}
