package com.ascauto.app.usb

import org.junit.Assert.assertEquals
import org.junit.Test

class UsbConnectionStateTest {
    @Test
    fun statesRemainDistinct() {
        assertEquals(UsbConnectionState.DISCONNECTED, UsbConnectionState.valueOf("DISCONNECTED"))
        assertEquals(5, UsbConnectionState.entries.size)
    }
}
