package com.ascauto.app.capture

import android.content.Context
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import com.ascauto.app.usb.UsbConnectionInspector
import com.ascauto.app.usb.UsbDiagnosticAssessment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object CaptureReportExporter {
    data class ExportResult(val file: File? = null, val error: String? = null)

    fun export(context: Context, repository: CaptureRepository, session: CaptureSession): ExportResult {
        return try {
            val dir = File(context.cacheDir, "homologation-reports")
            dir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(dir, "asc-homologation-${session.id}-${stamp}.zip")

            val events = repository.events(session.id)
            val orderedEvents = events.sorted()
            val eventArray = JSONArray()
            orderedEvents.forEach {
                eventArray.put(JSONObject()
                    .put("id", it.id)
                    .put("sessionId", it.sessionId)
                    .put("wallTimeMs", it.wallTimeMs)
                    .put("wallTimeIso", iso(it.wallTimeMs))
                    .put("monotonicNanos", it.monotonicNs)
                    .put("component", it.component)
                    .put("severity", it.severity)
                    .put("eventType", it.eventType)
                    .put("details", JSONObject(it.detailsJson)))
            }

            val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
            val usbObservation = UsbConnectionInspector.observe(context)
            val usbStateJson = UsbConnectionInspector.toJson(usbObservation, "REPORT_EXPORT")
            val devices = JSONArray()
            val persistedDevices = try {
                JSONArray(repository.deviceDescriptors(session.id))
            } catch (_: Exception) {
                JSONArray()
            }
            persistedDevices.let { persisted ->
                for (index in 0 until persisted.length()) devices.put(persisted.get(index))
            }
            usbManager.deviceList.values.forEach { device ->
                val permissionGranted = usbManager.hasPermission(device)
                val live = UsbCaptureCollector.describeDevice(device, permissionGranted)
                    .put("hasPermission", permissionGranted)
                    .put("observationSource", "LIVE_DEVICE_LIST")
                devices.put(live)
            }

            val sessionInfo = JSONObject()
                .put("sessionId", session.id)
                .put("startedAtMs", session.startedAtMs)
                .put("startedAtIso", iso(session.startedAtMs))
                .put("endedAtMs", session.endedAtMs ?: JSONObject.NULL)
                .put("state", session.state)
                .put("durationMs", durationMs(session))
                .put("eventCount", orderedEvents.size)
                .put("deviceModel", Build.MODEL)
                .put("deviceManufacturer", Build.MANUFACTURER)
                .put("androidRelease", Build.VERSION.RELEASE)
                .put("apiLevel", Build.VERSION.SDK_INT)
                .put("appPackage", context.packageName)
                .put("appVersion", context.packageManager.getPackageInfo(context.packageName, 0).versionName)
            val androidAuto = AndroidAutoPackageInspector.inspect(context)
            val usbCommunicationErrors = orderedEvents.count {
                it.severity.equals("ERROR", true) &&
                    it.component in setOf("USB", "USB_STATE", "USB_ACCESSORY", "USB_PERMISSION")
            }
            val diagnosisFindings = UsbDiagnosticAssessment.assess(
                observation = usbObservation,
                androidAutoStatus = androidAuto.status.name,
                androidAutoVisible = androidAuto.visibleToApp,
                ascCommunicationErrorCount = usbCommunicationErrors
            )
            sessionInfo
                .put("usbConnectionState", usbStateJson)
                .put("usbDataRole", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
                .put("usbConfigurationState", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
                .put("androidAutoSessionEstablishment", "NOT_EXPOSED_BY_PUBLIC_API")
                .put("androidAutoStatus", androidAuto.status.name)
                .put("androidAutoVisibleToApp", androidAuto.visibleToApp)
                .put("androidAutoDetail", androidAuto.detail)
                .put("androidAutoVersionName", androidAuto.versionName ?: JSONObject.NULL)
                .put("androidAutoVersionCode", androidAuto.versionCode ?: JSONObject.NULL)
                .put("androidAutoInstalledLegacy",
                    androidAuto.status == AndroidAutoPackageInspector.Status.INSTALLED_AND_VISIBLE)
                .put("homologationSummary", JSONObject()
                    .put("usbCaptureTest", "EXECUTADO")
                    .put("usbCaptureResult",
                        if (usbObservation.hostDevices.isNotEmpty() ||
                            usbObservation.accessories.isNotEmpty())
                            "OBJETO_USB_PUBLICO_OBSERVADO"
                        else "INCONCLUSIVO_SEM_OBJETO_HOST_ACCESSORY")
                    .put("kinupConnectionTest", "NAO_REALIZADO")
                    .put("kinupCompatibility", "INCONCLUSIVA")
                    .put("androidAutoPackageTest", androidAuto.status.name)
                    .put("androidAutoProtocolTest", "NAO_REALIZADO"))
                .put("collectionLimitations", JSONArray()
                    .put("Common applications do not have unrestricted Logcat access.")
                    .put("Android Auto internal SSL/authentication state is not exposed by public APIs.")
                    .put("Kinup receiver compatibility can only be proven by a physical USB test.")
                    .put("No secret, private key or personal credential is collected."))

            val diagnostics = buildString {
                appendLine("ASC Auto - Technical Homologation Report")
                appendLine("Package: ${context.packageName}")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                appendLine("Session: ${session.id}")
                appendLine("Started: ${iso(session.startedAtMs)}")
                appendLine("Ended: ${session.endedAtMs?.let(::iso) ?: "not finished"}")
                appendLine("Duration: ${durationMs(session)} ms")
                appendLine("Events: ${orderedEvents.size}")
                appendLine("USB diagnostic state: ${usbObservation.state.name}")
                appendLine("USB diagnostic summary: ${usbObservation.state.description}")
                appendLine("USB Host devices enumerated: ${usbObservation.hostDevices.size}")
                appendLine("USB accessories visible: ${usbObservation.accessories.size}")
                appendLine("Battery power source: ${usbObservation.powerSource}")
                appendLine("USB data role/configuration: not exposed by public Android USB APIs")
                appendLine("USB Host feature: ${context.packageManager.hasSystemFeature("android.hardware.usb.host")}")
                appendLine("USB Accessory feature: ${context.packageManager.hasSystemFeature("android.hardware.usb.accessory")}")
                appendLine("Android Auto package status: ${androidAuto.status.name}")
                appendLine("Android Auto visible to app: ${androidAuto.visibleToApp}")
                appendLine("Android Auto package version: ${androidAuto.versionName ?: "not available"}")
                appendLine("Android Auto detail: ${androidAuto.detail}")
                appendLine("Android Auto session state: not exposed by public APIs")
                appendLine("Kinup compatibility: inconclusive; physical receiver test not performed by this app")
                diagnosisFindings.forEach {
                    appendLine(
                        "Finding ${it.category}: ${it.status}; ${it.confidence}; " +
                            "source=${it.source}; evidence=${it.evidence}; " +
                            "recommendation=${it.recommendation}"
                    )
                }
            }

            val errors = buildString {
                val failures = orderedEvents.filter {
                    it.severity.equals("ERROR", true) ||
                        it.severity.equals("WARNING", true) ||
                        it.eventType.contains("DENIED") ||
                        it.eventType.contains("FAILED") ||
                        it.eventType.contains("EXCEPTION")
                }
                if (failures.isEmpty()) appendLine("No errors or warnings recorded.")
                failures.forEach {
                    appendLine("[${iso(it.wallTimeMs)}] ${it.component}/${it.eventType}: ${it.detailsJson}")
                }
            }

            val readme = """
ASC Auto USB Homologation Capture

Files:
- report.html: visual summary
- events.json: ordered USB and application events
- usb_devices.json: descriptors observed by Android public APIs
- usb_state.json: public USB, power-source, and enumeration snapshot
- diagnosis.json: findings with evidence, timestamp, source, confidence and next action
- session_info.json: device, app and session metadata
- diagnostics.txt: technical summary
- errors.txt: warnings and failures
- README.txt: this interpretation guide

Interpretation:
- wallTimeIso is the phone wall clock.
- monotonicNanos is retained for event ordering during the capture.
- "observed" means the Android API returned the value.
- "inferred" means a cautious interpretation, not proof.
- "not accessible" means Android or the app API does not expose the data.
- An empty UsbManager Host list does not prove that the phone is physically disconnected.
- BatteryManager reports power source, not USB data role or negotiated configuration.
- Android Auto package visibility does not prove that a projection session is active.

The report intentionally does not contain private keys, passwords or tokens.
""".trimIndent()

            val html = reportHtml(session, orderedEvents, usbObservation)

            ZipOutputStream(file.outputStream().buffered()).use { zip ->
                writeZip(zip, "report.html", html)
                writeZip(zip, "events.json", eventArray.toString(2))
                writeZip(zip, "usb_devices.json", devices.toString(2))
                writeZip(zip, "usb_state.json", usbStateJson.toString(2))
                writeZip(zip, "diagnosis.json", UsbDiagnosticAssessment.toJson(diagnosisFindings).toString(2))
                writeZip(zip, "session_info.json", sessionInfo.toString(2))
                writeZip(zip, "diagnostics.txt", diagnostics)
                writeZip(zip, "errors.txt", errors)
                writeZip(zip, "README.txt", readme)
            }
            ExportResult(file)
        } catch (error: Exception) {
            ExportResult(error = "${error.javaClass.simpleName}: ${error.message ?: "Export failed"}")
        }
    }

    fun durationMs(session: CaptureSession): Long {
        val end = session.endedAtMs
            ?: if (session.state == "PAUSED") session.pausedAtMs ?: System.currentTimeMillis()
            else System.currentTimeMillis()
        return (end - session.startedAtMs - session.accumulatedPausedMs).coerceAtLeast(0)
    }

    private fun isPackagePresent(context: Context, packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }

    private fun writeZip(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun iso(timeMs: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)
            .format(Date(timeMs))

    private fun reportHtml(
        session: CaptureSession,
        events: List<CaptureEvent>,
        usbObservation: com.ascauto.app.usb.UsbConnectionObservation
    ): String {
        val rows = events.joinToString("") { event ->
            "<tr><td>${escape(iso(event.wallTimeMs))}</td><td>${escape(event.component)}</td>" +
                "<td>${escape(event.severity)}</td><td>${escape(event.eventType)}</td>" +
                "<td>${escape(event.detailsJson)}</td></tr>"
        }
        return """
<!doctype html><html><meta charset="utf-8"><title>ASC Homologacao</title>
<style>body{background:#101317;color:#eef2f7;font-family:sans-serif;padding:24px}table{width:100%;border-collapse:collapse}th,td{border:1px solid #303840;padding:8px;text-align:left}th{background:#1b2026}.warning{color:#f0b35a}</style>
<h1>ASC Auto - Captura USB ${session.id}</h1>
<p>Inicio: ${escape(iso(session.startedAtMs))}</p>
<p>Estado: ${escape(session.state)}</p>
<p>Eventos: ${events.size}</p>
<p>Diagnostico USB: ${escape(usbObservation.state.title)}</p>
<p>${escape(usbObservation.state.description)}</p>
<p>Objetos Host visiveis: ${usbObservation.hostDevices.size}; accessories: ${usbObservation.accessories.size}; fonte de energia: ${usbObservation.powerSource}</p>
<p>O papel USB de dados/configuracao e a sessao Android Auto nao sao expostos por APIs publicas usadas pelo ASC Auto.</p>
<table><tr><th>Horario</th><th>Componente</th><th>Severidade</th><th>Evento</th><th>Detalhes</th></tr>$rows</table>
</html>
""".trimIndent()
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
