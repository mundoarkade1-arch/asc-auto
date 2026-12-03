package com.ascauto.app.reports

data class ReportHistoryEntry(
    val id: String,
    val name: String,
    val type: String,
    val createdAtMs: Long,
    val sizeBytes: Long,
    val state: String,
    val sourcePath: String?,
    val savedUri: String?,
    val mimeType: String
)

internal fun reportHistoryStateLabel(state: String): String =
    if (state == "COMPARTILHADO") "COMPARTILHAMENTO NAO CONFIRMADO (registro legado)" else state
