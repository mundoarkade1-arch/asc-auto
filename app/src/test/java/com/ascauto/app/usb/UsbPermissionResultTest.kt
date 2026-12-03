package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Test

class UsbPermissionResultTest {
    @Test
    fun missingPermissionExtraIsUnknownRatherThanDenied() {
        assertEquals(
            UsbPermissionResult.UNKNOWN,
            UsbPermissionResult.fromPermissionExtra(hasExtra = false, granted = false)
        )
    }

    @Test
    fun explicitPermissionResultsRemainDistinct() {
        assertEquals(
            UsbPermissionResult.GRANTED,
            UsbPermissionResult.fromPermissionExtra(hasExtra = true, granted = true)
        )
        assertEquals(
            UsbPermissionResult.DENIED,
            UsbPermissionResult.fromPermissionExtra(hasExtra = true, granted = false)
        )
    }
}
