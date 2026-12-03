package com.ascauto.app.reports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ReportExportTest {
    @Test
    fun legacyShareStateIsNotShownAsConfirmed() {
        assertEquals(
            "COMPARTILHAMENTO NAO CONFIRMADO (registro legado)",
            reportHistoryStateLabel("COMPARTILHADO")
        )
        assertEquals("SALVO", reportHistoryStateLabel("SALVO"))
    }

    @Test
    fun suggestedNamesContainDateAndExtension() {
        val zipName = ReportExportManager.suggestedName("ASC-Auto-Homologacao", "zip")
        val txtName = ReportExportManager.suggestedName("ASC-Auto-Diagnostico", "txt")
        assertTrue(zipName.matches(Regex("ASC-Auto-Homologacao-\\d{4}-\\d{2}-\\d{2}\\.zip")))
        assertTrue(txtName.matches(Regex("ASC-Auto-Diagnostico-\\d{4}-\\d{2}-\\d{2}\\.txt")))
    }

    @Test
    fun validZipContainsAllRequiredFiles() {
        val file = File.createTempFile("asc-report-", ".zip")
        ZipOutputStream(file.outputStream()).use { zip ->
            listOf(
                "report.html",
                "events.json",
                "usb_devices.json",
                "session_info.json",
                "diagnostics.txt",
                "errors.txt",
                "README.txt"
            ).forEach {
                zip.putNextEntry(ZipEntry(it))
                zip.write("test".toByteArray())
                zip.closeEntry()
            }
        }
        assertEquals(null, ReportExportManager.validateZip(file))
        file.delete()
    }

    @Test
    fun incompleteZipIsRejected() {
        val file = File.createTempFile("asc-incomplete-", ".zip")
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("events.json"))
            zip.write("test".toByteArray())
            zip.closeEntry()
        }
        assertNotNull(ReportExportManager.validateZip(file))
        file.delete()
    }
}
