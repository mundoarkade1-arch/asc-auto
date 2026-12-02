package com.ascauto.app.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsStoreTest {
    @Test
    fun clearsAndSnapshotsEntries() {
        DiagnosticsStore.clear()
        assertTrue(DiagnosticsStore.entries().contains("Nenhum evento"))

        DiagnosticsStore.add("OK USB_HOST: Host suportado")
        DiagnosticsStore.add("ATTENTION USB_PERMISSION: Permissao pendente")
        val snapshot = DiagnosticsStore.snapshot()

        assertTrue(snapshot.any { it.contains("USB_HOST") })
        assertTrue(snapshot.any { it.contains("USB_PERMISSION") })

        DiagnosticsStore.clear()
        assertFalse(DiagnosticsStore.entries().contains("USB_HOST"))
    }
}
