package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbDiagnosticAssessmentTest {
    private fun observation(
        hostDevices: List<UsbHostDeviceObservation> = emptyList(),
        accessories: List<UsbAccessoryObservation> = emptyList(),
        powerSource: UsbPowerSource = UsbPowerSource.AC
    ) = UsbConnectionObservation(
        observedAtMs = 1_000,
        monotonicNanos = 2_000,
        hostDevices = hostDevices,
        accessories = accessories,
        powerSource = powerSource,
        chargingState = UsbChargingState.CHARGING,
        batteryPluggedRaw = 1,
        batteryObservationAvailable = true,
        hostModeSupported = true,
        accessoryModeSupported = true
    )

    @Test
    fun reportExplainsWhatPublicApisCannotDetermine() {
        val findings = UsbDiagnosticAssessment.assess(
            observation = observation(),
            androidAutoStatus = "INSTALLED_AND_VISIBLE",
            androidAutoVisible = true,
            ascCommunicationErrorCount = 0
        ).associateBy { it.category }

        assertEquals(8, findings.size)
        assertEquals("NOT_EXPOSED_BY_PUBLIC_API", findings.getValue("B_USB_CONFIGURATION").status)
        assertEquals("ROLE_NOT_DETERMINABLE", findings.getValue("D_PHONE_AS_USB_PERIPHERAL").status)
        assertEquals(
            "PACKAGE_VISIBLE_SESSION_UNKNOWN",
            findings.getValue("F_ANDROID_AUTO_AVAILABLE_WITHOUT_SESSION").status
        )
        assertEquals("NOT_TESTED_BY_ASC_AUTO", findings.getValue(
            "G_COMMUNICATION_OR_AUTHENTICATION_FAILURE"
        ).status)
        assertEquals("INCONCLUSIVE_FOR_KINUP", findings.getValue("H_OVERALL_KINUP_RESULT").status)
    }

    @Test
    fun noUsbObjectsAndAcPowerAreNotPhysicalDisconnectEvidence() {
        val finding = UsbDiagnosticAssessment.assess(
            observation = observation(),
            androidAutoStatus = "INSTALLED_AND_VISIBLE",
            androidAutoVisible = true,
            ascCommunicationErrorCount = 0
        ).first()

        assertEquals("NO_PUBLIC_USB_SIGNAL", finding.status)
        assertTrue(finding.confidence.contains("LOW"))
        assertTrue(finding.description.contains("not proof"))
    }

}
