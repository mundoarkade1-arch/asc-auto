package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbConnectionStateTest {
    @Test
    fun hostEnumerationIdentifiesOnlyHostModeDevices() {
        assertEquals(
            UsbConnectionState.HOST_DEVICE_VISIBLE,
            UsbConnectionState.classify(1, 0, UsbPowerSource.AC, true)
        )
    }

    @Test
    fun accessoryObjectIsDistinctFromHostDevice() {
        assertEquals(
            UsbConnectionState.ACCESSORY_MODE_VISIBLE,
            UsbConnectionState.classify(0, 1, UsbPowerSource.AC, true)
        )
    }

    @Test
    fun usbPowerAloneDoesNotClaimDataConnectionOrRole() {
        val state = UsbConnectionState.classify(0, 0, UsbPowerSource.USB, true)

        assertEquals(UsbConnectionState.USB_POWER_PRESENT_ROLE_UNKNOWN, state)
        assertTrue(state.description.contains("nao prova"))
    }

    @Test
    fun emptyHostListWithAcPowerDoesNotClaimPhysicalDisconnection() {
        assertEquals(
            UsbConnectionState.NO_HOST_OR_ACCESSORY_VISIBLE,
            UsbConnectionState.classify(0, 0, UsbPowerSource.AC, true)
        )
    }

    @Test
    fun missingBatteryObservationIsReportedAsIncomplete() {
        assertEquals(
            UsbConnectionState.PUBLIC_OBSERVATION_INCOMPLETE,
            UsbConnectionState.classify(0, 0, UsbPowerSource.UNKNOWN, false)
        )
    }

    @Test
    fun hostObjectTakesPrecedenceWhenMultiplePublicObjectsExist() {
        assertEquals(
            UsbConnectionState.HOST_DEVICE_VISIBLE,
            UsbConnectionState.classify(1, 1, UsbPowerSource.USB, true)
        )
    }
}
