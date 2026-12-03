package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun hostDeviceWithoutPermissionIsStillVisibleButPermissionIsNotGranted() {
        val device = UsbHostDeviceObservation(
            deviceName = "/dev/bus/usb/001/002",
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0,
            deviceSubclass = 0,
            interfaceCount = 1,
            permissionGranted = false
        )

        val observation = UsbConnectionObservation(
            observedAtMs = 1_000,
            monotonicNanos = 2_000,
            hostDevices = listOf(device),
            accessories = emptyList(),
            powerSource = UsbPowerSource.UNKNOWN,
            chargingState = UsbChargingState.UNKNOWN,
            batteryPluggedRaw = null,
            batteryObservationAvailable = false,
            hostModeSupported = true,
            accessoryModeSupported = true
        )

        assertEquals(UsbConnectionState.HOST_DEVICE_VISIBLE, observation.state)
        assertFalse(observation.hostDevices.single().permissionGranted)
    }
}
