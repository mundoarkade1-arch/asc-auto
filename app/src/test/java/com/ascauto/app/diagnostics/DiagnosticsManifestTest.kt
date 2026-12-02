package com.ascauto.app.diagnostics

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DiagnosticsManifestTest {
    @Test
    fun diagnosticsActivityIsDeclared() {
        val manifest = listOf(
            File("app/src/main/AndroidManifest.xml"),
            File("src/main/AndroidManifest.xml"),
            File("../app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        assertTrue(manifest != null)
        val xml = manifest!!.readText()
        assertTrue(xml.contains("android:name=\".DiagnosticsActivity\""))
        assertTrue(xml.contains("android:exported=\"false\""))
    }
}
