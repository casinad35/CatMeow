package com.miaoulink.ai.data

data class RecordingEntry(
    val id: String,
    val fileName: String,
    val timestampMillis: Long,
    val kind: String,
    val rms: Double,
    val zeroCrossingRate: Double,
    val estimatedPitchHz: Int?,
    val label: String? = null
)
