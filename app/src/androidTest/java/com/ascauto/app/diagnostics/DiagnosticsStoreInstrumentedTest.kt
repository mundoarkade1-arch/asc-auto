package com.ascauto.app.diagnostics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticsStoreInstrumentedTest {
    @Test
    fun diagnosticHistorySurvivesStoreReinitialization() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteSharedPreferences("asc_diagnostics")
        DiagnosticsStore.initialize(context)
        DiagnosticsStore.clear()
        DiagnosticsStore.add("USB_STATE_CHANGED: test persistence")

        DiagnosticsStore.initialize(context)

        assertTrue(DiagnosticsStore.entries().contains("USB_STATE_CHANGED: test persistence"))
        DiagnosticsStore.clear()
    }
}
