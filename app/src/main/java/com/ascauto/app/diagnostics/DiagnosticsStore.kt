package com.ascauto.app.diagnostics

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import org.json.JSONArray
import org.json.JSONException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsStore {
    private const val PREFERENCES_NAME = "asc_diagnostics"
    private const val ENTRIES_KEY = "entries"
    private const val MAX_ENTRIES = 500
    private const val PERSISTENCE_ERROR =
        "[PERSISTENCE_ERROR] Diagnostic history could not be saved."
    private val entries = mutableListOf<String>()
    private var preferences: SharedPreferences? = null

    @Synchronized
    fun initialize(context: Context) {
        preferences = context.applicationContext.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        )
        entries.clear()
        val saved = preferences?.getString(ENTRIES_KEY, null) ?: return
        try {
            val array = JSONArray(saved)
            for (index in 0 until array.length()) {
                entries += array.getString(index)
            }
        } catch (error: JSONException) {
            Log.e("DiagnosticsStore", "Stored diagnostic history is unreadable.", error)
            entries += "[PERSISTENCE_ERROR] Stored diagnostic history is unreadable."
        }
        trimEntries()
    }

    @Synchronized
    fun add(message: String) {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        entries += "[$time] $message"
        trimEntries()
        persist()
    }

    @Synchronized
    fun clear() {
        entries.clear()
        persist()
    }

    @Synchronized
    fun entries(): String =
        if (entries.isEmpty()) "Nenhum evento registrado." else entries.joinToString("\n")

    @Synchronized
    fun snapshot(): List<String> = entries.toList()

    private fun trimEntries() {
        while (entries.size > MAX_ENTRIES) entries.removeAt(0)
    }

    private fun persist() {
        val store = preferences ?: return
        val saved = JSONArray().apply {
            entries.forEach(::put)
        }.toString()
        if (!store.edit().putString(ENTRIES_KEY, saved).commit()) {
            Log.e("DiagnosticsStore", "Failed to persist diagnostic history.")
            if (PERSISTENCE_ERROR !in entries) {
                entries += PERSISTENCE_ERROR
                trimEntries()
            }
        }
    }
}
