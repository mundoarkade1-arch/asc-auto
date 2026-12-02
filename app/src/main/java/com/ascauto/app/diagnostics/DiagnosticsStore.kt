package com.ascauto.app.diagnostics

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsStore {
    private val entries = mutableListOf<String>()

    @Synchronized
    fun add(message: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        entries += "[$time] $message"
        if (entries.size > 500) entries.removeAt(0)
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    @Synchronized
    fun entries(): String =
        if (entries.isEmpty()) "Nenhum evento registrado." else entries.joinToString("\n")

    @Synchronized
    fun snapshot(): List<String> = entries.toList()
}
