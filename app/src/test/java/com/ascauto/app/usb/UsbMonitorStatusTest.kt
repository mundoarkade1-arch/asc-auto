package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Test

class UsbMonitorStatusTest {
    @Test
    fun notInitializedReceiverRemainsUnknown() {
        val status = UsbMonitorStatus(receiverRegistered = false)

        assertEquals("NOT_INITIALIZED", status.state)
    }

    @Test
    fun registrationFailureIsExplicit() {
        val status = UsbMonitorStatus(
            receiverRegistered = false,
            initializationError = "SecurityException"
        )

        assertEquals("INITIALIZATION_FAILED", status.state)
    }

    @Test
    fun registeredReceiverIsReportedSeparatelyFromUsbState() {
        val status = UsbMonitorStatus(receiverRegistered = true)

        assertEquals("REGISTERED", status.state)
    }
}
