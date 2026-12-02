package com.ascauto.app.usb

import android.hardware.usb.UsbDevice

object UsbDeviceFormatter {
    fun format(device: UsbDevice): String =
        "Dispositivo: ${device.deviceName}\n" +
            "Fabricante ID: ${hex(device.vendorId)}\n" +
            "Produto ID: ${hex(device.productId)}\n" +
            "Classe: ${device.deviceClass}, Interfaces: ${device.interfaceCount}"

    private fun hex(value: Int): String = "0x%04X".format(value)
}
