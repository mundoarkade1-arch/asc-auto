package com.ascauto.app.capture

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.hardware.usb.UsbManager
import com.ascauto.app.usb.UsbConnectionInspector
import com.ascauto.app.usb.UsbConnectionState
import com.ascauto.app.usb.UsbPermissionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONObject
import java.io.File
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

        assertEquals(3, repository.eventCount(finished.id))
        val export = CaptureReportExporter.export(context, repository, finished)
        assertTrue(export.error == null)
        val file = export.file!!
        assertTrue(file.exists())
        assertTrue(file.length() > 0)

        ZipFile(file).use { zip ->
            assertTrue(zip.getEntry("report.html") != null)
            assertTrue(zip.getEntry("events.json") != null)
            assertTrue(zip.getEntry("usb_devices.json") != null)
            assertTrue(zip.getEntry("usb_state.json") != null)
            assertTrue(zip.getEntry("diagnosis.json") != null)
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
            eventType = "USB_STATE_SNAPSHOT",
            detailsJson = "{}"
        )
        val first = repository.recordEventDeduplicated(event, 1_000)
        val duplicate = repository.recordEventDeduplicated(event, 1_000)
        assertTrue(first > 0)
        assertEquals(-1, duplicate)
        assertEquals(2, repository.eventCount(session.id))
        repository.close()
        repository = CaptureRepository(context)
        assertEquals(2, repository.eventCount(session.id))
    }

    @Test
    fun exportFailureIsReturnedInsteadOfReportedAsSuccess() {
        val session = repository.startSession(30_000, 300)
        val blockedCache = File(context.cacheDir, "blocked-cache-${System.nanoTime()}")
        blockedCache.writeText("not a directory")
        val failingContext = object : ContextWrapper(context) {
            override fun getCacheDir(): File = blockedCache
        }

        val result = CaptureReportExporter.export(failingContext, repository, session)

        assertNull(result.file)
        assertNotNull(result.error)
        blockedCache.delete()
    }

    @Test
    fun deniedAndMissingPermissionResultsRemainDistinct() {
        val session = repository.startSession(40_000, 400)
        UsbCaptureCollector.recordPermissionResult(
            context, repository, session, null, UsbPermissionResult.DENIED
        )
        UsbCaptureCollector.recordPermissionResult(
            context, repository, session, null, UsbPermissionResult.UNKNOWN
        )

        val permissionEvents = repository.events(session.id)
            .filter { it.component == "USB_PERMISSION" }

        assertEquals(
            listOf("USB_PERMISSION_DENIED", "USB_PERMISSION_RESULT_UNKNOWN"),
            permissionEvents.map { it.eventType }
        )
        assertEquals(false, JSONObject(permissionEvents[0].detailsJson).getBoolean("granted"))
        assertTrue(JSONObject(permissionEvents[1].detailsJson).isNull("granted"))
    }

    @Test
    fun publicUsbSnapshotMatchesHostEnumerationWithoutInferringPortRole() {
        val manager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val observation = UsbConnectionInspector.observe(context)

        assertEquals(manager.deviceList.size, observation.hostDevices.size)
        assertTrue(observation.state in UsbConnectionState.entries)
        assertEquals("NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API",
            UsbConnectionInspector.toJson(observation, "INSTRUMENTED_TEST")
                .getString("usbDataRole"))
        val snapshot = UsbConnectionInspector.toJson(observation, "INSTRUMENTED_TEST")
        assertEquals(
            "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API",
            snapshot.getString("usbConfigurationState")
        )
        assertEquals("NOT_USED_AS_A_PUBLIC_API", snapshot.getString("usbStateBroadcast"))
    }
}
