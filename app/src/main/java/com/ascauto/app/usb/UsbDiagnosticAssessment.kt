package com.ascauto.app.usb

import org.json.JSONArray
import org.json.JSONObject

data class UsbDiagnosticFinding(
    val category: String,
    val status: String,
    val description: String,
    val evidence: String,
    val observedAtMs: Long,
    val source: String,
    val confidence: String,
    val recommendation: String
)

object UsbDiagnosticAssessment {
    fun assess(
        observation: UsbConnectionObservation,
        androidAutoStatus: String,
        androidAutoVisible: Boolean,
        ascCommunicationErrorCount: Int
    ): List<UsbDiagnosticFinding> {
        val deviceEvidence = observation.hostDevices.isNotEmpty()
        val accessoryEvidence = observation.accessories.isNotEmpty()
        val usbSignal = observation.hasPublicUsbSignal
        val evidence = buildString {
            append("state=").append(observation.state.name)
            append("; hostDeviceCount=").append(observation.hostDevices.size)
            append("; accessoryCount=").append(observation.accessories.size)
            append("; powerSource=").append(observation.powerSource.name)
        }
        val observedAt = observation.observedAtMs

        return listOf(
            finding(
                "A_PHYSICAL_CONNECTION",
                if (usbSignal) "PUBLIC_USB_SIGNAL_OBSERVED" else "NO_PUBLIC_USB_SIGNAL",
                "Public USB signals are evidence only; no signal is not proof of physical disconnection.",
                evidence,
                observedAt,
                "UsbManager public APIs and BatteryManager.EXTRA_PLUGGED",
                if (deviceEvidence || accessoryEvidence) "HIGH_FOR_ENUMERATED_OBJECT_ONLY"
                else if (observation.powerSource == UsbPowerSource.USB) "MEDIUM_FOR_POWER_ONLY"
                else "LOW_FOR_PHYSICAL_STATE",
                "Do not call the receiver disconnected from an empty Host device list. Inspect the USB role using an authorized system diagnostic."
            ),
            finding(
                "B_USB_CONFIGURATION",
                "NOT_EXPOSED_BY_PUBLIC_API",
                "USB configured/negotiated state is not exposed by the public USB APIs used by this application.",
                "No public app API result for the port configured state.",
                observedAt,
                "Android public SDK API boundary",
                "HIGH_FOR_API_LIMITATION",
                "Use authorized ADB system diagnostics during development; do not read hidden properties in the app."
            ),
            finding(
                "C_PHONE_AS_USB_HOST",
                if (deviceEvidence) "HOST_DEVICE_ENUMERATED" else "NO_HOST_DEVICE_ENUMERATED",
                "UsbManager.getDeviceList enumerates devices attached while the phone acts as USB Host.",
                "hostDeviceCount=${observation.hostDevices.size}",
                observedAt,
                "UsbManager.getDeviceList",
                if (deviceEvidence) "HIGH_FOR_ENUMERATION" else "HIGH_FOR_EMPTY_HOST_LIST_ONLY",
                "If empty, check peripheral/accessory role separately; do not infer no cable."
            ),
            finding(
                "D_PHONE_AS_USB_PERIPHERAL",
                if (accessoryEvidence) "USB_ACCESSORY_API_OBJECT_VISIBLE"
                else "ROLE_NOT_DETERMINABLE",
                "A UsbAccessory object is affirmative AOA accessory evidence. Its absence does not reveal the negotiated USB data role.",
                "accessoryCount=${observation.accessories.size}; public port-role API is unavailable.",
                observedAt,
                "UsbManager.getAccessoryList; USB data role is not exposed by public Android UsbManager",
                if (accessoryEvidence) "HIGH_FOR_ACCESSORY_OBJECT_ONLY"
                else "NOT_DETERMINABLE",
                "Do not infer the phone's USB peripheral role from Host enumeration or feature flags."
            ),
            finding(
                "E_USB_WITHOUT_ANDROID_AUTO",
                if (usbSignal) "USB_SIGNAL_PRESENT_SESSION_UNKNOWN" else "NOT_ASSESSABLE",
                "USB presence and an active Android Auto session are separate states; public app APIs do not expose session establishment.",
                "androidAutoStatus=$androidAutoStatus; packageVisible=$androidAutoVisible; $evidence",
                observedAt,
                "UsbManager/BatteryManager and package lookup only",
                "NOT_DETERMINABLE",
                "Verify Android Auto projection on a compatible receiver; package presence is not a session."
            ),
            finding(
                "F_ANDROID_AUTO_AVAILABLE_WITHOUT_SESSION",
                if (androidAutoVisible) "PACKAGE_VISIBLE_SESSION_UNKNOWN"
                else "PACKAGE_NOT_VISIBLE_OR_QUERY_INCONCLUSIVE",
                "The package query reports availability only. It cannot determine service running state or an active projection session.",
                "androidAutoStatus=$androidAutoStatus; packageVisible=$androidAutoVisible",
                observedAt,
                "PackageManager lookup of the declared Android Auto package",
                "HIGH_FOR_PACKAGE_VISIBILITY_ONLY",
                "Confirm session state only through a real compatible receiver and user-visible Android Auto behavior."
            ),
            finding(
                "G_COMMUNICATION_OR_AUTHENTICATION_FAILURE",
                if (ascCommunicationErrorCount > 0) "ASC_ERROR_RECORDED" else "NOT_TESTED_BY_ASC_AUTO",
                "ASC Auto does not implement Android Auto session, SSL/TLS or authentication; it cannot report their internal failures.",
                "ASC-observed communication/capture errors=$ascCommunicationErrorCount; Android Auto internal logs are unavailable.",
                observedAt,
                "ASC Auto event store; no access to other applications' private logs",
                if (ascCommunicationErrorCount > 0) "HIGH_FOR_ASC_EVENT_ONLY"
                else "NOT_TESTED",
                "Do not attribute historic SSL errors to USB discovery without a timestamped real session and diagnostic evidence."
            ),
            finding(
                "H_OVERALL_KINUP_RESULT",
                "INCONCLUSIVE_FOR_KINUP",
                "The available observations cannot identify the Kinup receiver or prove Android Auto protocol compatibility.",
                evidence,
                observedAt,
                "Combined public USB and package observations",
                "HIGH_THAT_COMPATIBILITY_IS_UNPROVEN",
                "Run a dedicated physical Kinup test with the capture active before cable insertion."
            )
        )
    }

    fun toJson(findings: List<UsbDiagnosticFinding>): JSONArray =
        JSONArray().apply {
            findings.forEach { finding ->
                put(JSONObject()
                    .put("category", finding.category)
                    .put("status", finding.status)
                    .put("description", finding.description)
                    .put("evidence", finding.evidence)
                    .put("observedAtMs", finding.observedAtMs)
                    .put("source", finding.source)
                    .put("confidence", finding.confidence)
                    .put("recommendation", finding.recommendation))
            }
        }

    private fun finding(
        category: String,
        status: String,
        description: String,
        evidence: String,
        observedAtMs: Long,
        source: String,
        confidence: String,
        recommendation: String
    ) = UsbDiagnosticFinding(
        category,
        status,
        description,
        evidence,
        observedAtMs,
        source,
        confidence,
        recommendation
    )
}
