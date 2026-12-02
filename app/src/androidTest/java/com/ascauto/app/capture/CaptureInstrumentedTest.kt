package com.ascauto.app.capture

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.zip.ZipFile

@RunWith(AndroidJUnit4::class)
class CaptureInstrumentedTest {
    private lateinit var context: Context
    private lateinit var repository: CaptureRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("asc_homologation_capture.db")
        repository = CaptureRepository(context)
    }

    @Test
    fun persistsPauseResumeAndExportsZip() {
        val session = repository.startSession(10_000, 100)
        assertEquals("RUNNING", repository.activeSession()?.state)

        val eventId = repository.recordEvent(
            CaptureEvent(
                sessionId = session.id,
                wallTimeMs = 10_100,
                monotonicNs = 110,
                component = "USB",
                severity = "INFO",
                eventType = "USB_DEVICE_ATTACHED",
                detailsJson = "{}"
            )
        )
        assertTrue(eventId > 0)

        repository.pauseSession(session, 11_000)
        assertEquals("PAUSED", repository.activeSession()?.state)
        val paused = repository.activeSession()!!
        repository.resumeSession(paused, 13_000)
        assertEquals("RUNNING", repository.activeSession()?.state)

        val running = repository.activeSession()!!
        repository.finishSession(running, 15_000)
        val finished = repository.latestFinishedOrActive()!!

        assertEquals(2, repository.eventCount(finished.id))
        val export = CaptureReportExporter.export(context, repository, finished)
        assertTrue(export.error == null)
        val file = export.file!!
        assertTrue(file.exists())
        assertTrue(file.length() > 0)

        ZipFile(file).use { zip ->
            assertTrue(zip.getEntry("report.html") != null)
            assertTrue(zip.getEntry("events.json") != null)
            assertTrue(zip.getEntry("usb_devices.json") != null)
            assertTrue(zip.getEntry("session_info.json") != null)
            assertTrue(zip.getEntry("diagnostics.txt") != null)
            assertTrue(zip.getEntry("errors.txt") != null)
            assertTrue(zip.getEntry("README.txt") != null)
        }
    }

    @Test
    fun sessionCanStartWithoutDevicesAndDedupeEvents() {
        val session = repository.startSession(20_000, 200)
        val event = CaptureEvent(
            sessionId = session.id,
            wallTimeMs = 20_100,
            monotonicNs = 210,
            component = "USB",
            severity = "INFO",
            eventType = "USB_NO_DEVICES_VISIBLE",
            detailsJson = "{}"
        )
        val first = repository.recordEventDeduplicated(event, 1_000)
        val duplicate = repository.recordEventDeduplicated(event, 1_000)
        assertTrue(first > 0)
        assertEquals(-1, duplicate)
        assertEquals(2, repository.eventCount(session.id))
    }
}
