package com.ascauto.app.reports

import android.content.Context
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ReportExportInstrumentedTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun fileProviderAcceptsCacheRootDiagnosticFile() {
        val file = File(context.cacheDir, "asc-diagnostics-test.txt")
        file.writeText("diagnostic report")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        assertEquals("content", uri.scheme)
        assertTrue(uri.toString().contains(context.packageName))
        file.delete()
    }

    @Test
    fun historyPersistsAcrossStoreInstances() {
        val preferences = context.getSharedPreferences("asc_report_history", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        val store = ReportHistoryStore(context)
        val file = File(context.cacheDir, "history-test.txt")
        file.writeText("history")
        val entry = ReportExportManager.addHistory(
            context, file.name, "Diagnostico", file, "text/plain", "SALVO"
        )
        val reloaded = ReportHistoryStore(context).entries()
        assertTrue(reloaded.any { it.id == entry.id })
        store.updateState(entry.id, "COMPARTILHADO")
        assertEquals("COMPARTILHADO",
            ReportHistoryStore(context).entries().first { it.id == entry.id }.state)
        file.delete()
    }
}
