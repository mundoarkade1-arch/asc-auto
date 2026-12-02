package com.ascauto.app.usb

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.ascauto.app.diagnostics.DiagnosticsStore

object UsbConnectionManager {
    data class Inspection(
        val interfaces: Int,
        val endpoints: Int,
        val bulkIn: Int,
        val bulkOut: Int,
        val opened: Boolean,
        val message: String
    )

    fun inspect(context: Context, device: UsbDevice): Inspection {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        if (!usbManager.hasPermission(device)) {
            return Inspection(device.interfaceCount, 0, 0, 0, false,
                "Permissao USB pendente")
        }
        val connection = usbManager.openDevice(device)
        if (connection == null) {
            DiagnosticsStore.add("USB_OPEN_FAILED device=${device.deviceId}")
            return Inspection(device.interfaceCount, 0, 0, 0, false,
                "Falha ao abrir dispositivo USB")
        }
        return try {
            var endpointCount = 0
            var bulkIn = 0
            var bulkOut = 0
            for (interfaceIndex in 0 until device.interfaceCount) {
                val usbInterface = device.getInterface(interfaceIndex)
                for (endpointIndex in 0 until usbInterface.endpointCount) {
                    val endpoint = usbInterface.getEndpoint(endpointIndex)
                    endpointCount++
                    if (endpoint.type == android.hardware.usb.UsbConstants.USB_ENDPOINT_XFER_BULK) {
                        if (endpoint.direction == android.hardware.usb.UsbConstants.USB_DIR_IN) bulkIn++
                        if (endpoint.direction == android.hardware.usb.UsbConstants.USB_DIR_OUT) bulkOut++
                    }
                }
            }
            val message =
                "Dispositivo aberto; interfaces=${device.interfaceCount}; endpoints=$endpointCount; bulkIn=$bulkIn; bulkOut=$bulkOut"
            DiagnosticsStore.add("USB_OPEN_SUCCESS $message")
            Inspection(device.interfaceCount, endpointCount, bulkIn, bulkOut, true, message)
        } catch (error: Exception) {
            DiagnosticsStore.add("USB_INSPECT_EXCEPTION ${error.javaClass.simpleName}")
            Inspection(device.interfaceCount, 0, 0, 0, false,
                "Erro ao inspecionar interfaces: ${error.javaClass.simpleName}")
        } finally {
            connection.close()
        }
    }
}
