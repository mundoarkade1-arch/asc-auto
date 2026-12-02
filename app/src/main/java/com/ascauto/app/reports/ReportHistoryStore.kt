package com.ascauto.app.reports

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ReportHistoryStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "asc_report_history",
        Context.MODE_PRIVATE
    )

    fun entries(): List<ReportHistoryEntry> {
        val text = preferences.getString("entries", "[]") ?: "[]"
        val result = mutableListOf<ReportHistoryEntry>()
        val array = try {
            JSONArray(text)
        } catch (_: Exception) {
            JSONArray()
        }
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            result += ReportHistoryEntry(
                id = item.optString("id"),
                name = item.optString("name"),
                type = item.optString("type"),
                createdAtMs = item.optLong("createdAtMs"),
                sizeBytes = item.optLong("sizeBytes"),
                state = item.optString("state"),
                sourcePath = item.optString("sourcePath").ifBlank { null },
                savedUri = item.optString("savedUri").ifBlank { null },
                mimeType = item.optString("mimeType")
            )
        }
        return result.sortedByDescending { it.createdAtMs }
    }

    fun add(entry: ReportHistoryEntry) {
        val items = JSONArray()
        items.put(toJson(entry))
        entries().take(49).forEach { items.put(toJson(it)) }
        preferences.edit().putString("entries", items.toString()).apply()
    }

    fun updateState(entryId: String, state: String, savedUri: String? = null) {
        val updated = entries().map { entry ->
            if (entry.id == entryId) entry.copy(
                state = state,
                savedUri = savedUri ?: entry.savedUri
            ) else entry
        }
        val array = JSONArray()
        updated.forEach { array.put(toJson(it)) }
        preferences.edit().putString("entries", array.toString()).apply()
    }

    private fun toJson(entry: ReportHistoryEntry): JSONObject =
        JSONObject()
            .put("id", entry.id)
            .put("name", entry.name)
            .put("type", entry.type)
            .put("createdAtMs", entry.createdAtMs)
            .put("sizeBytes", entry.sizeBytes)
            .put("state", entry.state)
            .put("sourcePath", entry.sourcePath)
            .put("savedUri", entry.savedUri)
            .put("mimeType", entry.mimeType)
}
