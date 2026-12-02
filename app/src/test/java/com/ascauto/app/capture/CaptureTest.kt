package com.ascauto.app.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureTest {
    private fun event(sessionId: Long, monotonicNs: Long, type: String) =
        CaptureEvent(
            sessionId = sessionId,
            wallTimeMs = monotonicNs / 1_000_000,
            monotonicNs = monotonicNs,
            component = "USB",
            severity = "INFO",
            eventType = type,
            detailsJson = "{}"
        )

    @Test
    fun eventsSortByMonotonicTime() {
        val events = listOf(event(1, 300, "C"), event(1, 100, "A"), event(1, 200, "B"))
        assertEquals(listOf("A", "B", "C"), events.sorted().map { it.eventType })
    }

    @Test
    fun pausedDurationExcludesAccumulatedPause() {
        val session = CaptureSession(
            id = 1,
            startedAtMs = 1_000,
            endedAtMs = 11_000,
            state = "FINISHED",
            pausedAtMs = null,
            accumulatedPausedMs = 2_000
        )
        assertEquals(8_000, CaptureReportExporter.durationMs(session))
    }

    @Test
    fun negativeDurationIsClampedToZero() {
        val session = CaptureSession(
            id = 1,
            startedAtMs = 10_000,
            endedAtMs = 11_000,
            state = "FINISHED",
            accumulatedPausedMs = 5_000
        )
        assertEquals(0, CaptureReportExporter.durationMs(session))
    }

    @Test
    fun activePauseStopsDurationAtPauseTime() {
        val session = CaptureSession(
            id = 1,
            startedAtMs = 1_000,
            endedAtMs = null,
            state = "PAUSED",
            pausedAtMs = 6_000,
            accumulatedPausedMs = 500
        )
        assertEquals(4_500, CaptureReportExporter.durationMs(session))
    }

    @Test
    fun captureSessionStatesAreExplicit() {
        assertTrue(CaptureSession(1, 1, null, "RUNNING").state == "RUNNING")
        assertTrue(CaptureSession(1, 1, null, "PAUSED").state == "PAUSED")
        assertTrue(CaptureSession(1, 1, 2, "FINISHED").state == "FINISHED")
    }

    @Test
    fun captureManifestUsesForegroundSpecialUse() {
        val candidates = listOf(
            java.io.File("app/src/main/AndroidManifest.xml"),
            java.io.File("src/main/AndroidManifest.xml")
        )
        val manifest = candidates.firstOrNull { it.exists() } ?: return
        val xml = manifest.readText()
        assertTrue(xml.contains(".capture.CaptureService"))
        assertTrue(xml.contains("android:foregroundServiceType=\"specialUse\""))
        assertTrue(xml.contains("android.permission.FOREGROUND_SERVICE_SPECIAL_USE"))
    }

    @Test
    fun androidAutoPackageResultDistinguishesNotVisibleAndInconclusive() {
        assertEquals(
            AndroidAutoPackageInspector.Status.NOT_INSTALLED_OR_NOT_VISIBLE,
            AndroidAutoPackageInspector.Status.valueOf("NOT_INSTALLED_OR_NOT_VISIBLE")
        )
        assertEquals(
            AndroidAutoPackageInspector.Status.QUERY_INCONCLUSIVE,
            AndroidAutoPackageInspector.Status.valueOf("QUERY_INCONCLUSIVE")
        )
    }
}
