package com.miaoulink.ai.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class RecordingRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("miaoulink_local_history", Context.MODE_PRIVATE)
    private val recordingsDirectory = File(appContext.filesDir, "recordings")

    fun recordingsDirectory(): File = recordingsDirectory

    fun load(): List<RecordingEntry> {
        val raw = preferences.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    add(
                        RecordingEntry(
                            id = item.optString("id"),
                            fileName = item.optString("fileName"),
                            timestampMillis = item.optLong("timestampMillis"),
                            kind = item.optString("kind", "uncertain"),
                            rms = item.optDouble("rms", 0.0),
                            zeroCrossingRate = item.optDouble("zeroCrossingRate", 0.0),
                            estimatedPitchHz = if (item.isNull("estimatedPitchHz")) null else item.optInt("estimatedPitchHz"),
                            label = item.optString("label").ifEmpty { null }
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(entries: List<RecordingEntry>) {
        val array = JSONArray()
        entries.sortedByDescending { it.timestampMillis }.take(MAX_HISTORY).forEach { entry ->
            val item = JSONObject().apply {
                put("id", entry.id)
                put("fileName", entry.fileName)
                put("timestampMillis", entry.timestampMillis)
                put("kind", entry.kind)
                put("label", entry.label ?: "")
                put("rms", entry.rms)
                put("zeroCrossingRate", entry.zeroCrossingRate)
                put("estimatedPitchHz", entry.estimatedPitchHz ?: JSONObject.NULL)
            }
            array.put(item)
        }
        preferences.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun audioFile(entry: RecordingEntry): File = File(recordingsDirectory, entry.fileName)

    fun delete(entry: RecordingEntry) {
        audioFile(entry).delete()
    }

    companion object {
        private const val KEY_HISTORY = "recordings_json"
        private const val MAX_HISTORY = 50
    }
}
