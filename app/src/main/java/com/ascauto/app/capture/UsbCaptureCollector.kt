package com.ascauto.app.capture

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

object UsbCaptureCollector {
    fun recordAttached(context: Context, repository: CaptureRepository, session: CaptureSession,
                       device: UsbDevice?, extraPermission: Boolean? = null) {
        val now = System.currentTimeMillis()
        val monotonic = SystemClock.elapsedRealtimeNanos()
        val deviceJson = device?.let { describeDevice(it) } ?: JSONObject().put("device", null)
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val permission = device?.let { usbManager.hasPermission(it) }
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("hasPermission", permission)
            .put("descriptor", deviceJson)
            .put("reportedExtraPermission", extraPermission)
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = now, monotonicNs = monotonic,
            component = "USB", severity = "INFO", eventType = "USB_DEVICE_ATTACHED",
            detailsJson = details.toString()
        ))
        if (device != null) {
            repository.recordDevice(
                session.id, now, device.deviceName,
                device.vendorId, device.productId, device.deviceClass,
                device.deviceSubclass, device.interfaceCount, deviceJson
            )
        }
    }

    fun recordDetached(context: Context, repository: CaptureRepository, session: CaptureSession,
                       device: UsbDevice?) {
        val now = System.currentTimeMillis()
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("vendorId", device?.vendorId)
            .put("productId", device?.productId)
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = now, monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB", severity = "WARNING", eventType = "USB_DEVICE_DETACHED",
            detailsJson = details.toString()
        ))
    }

    fun recordPermission(context: Context, repository: CaptureRepository, session: CaptureSession,
                         device: UsbDevice?, granted: Boolean) {
        val now = System.currentTimeMillis()
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("vendorId", device?.vendorId)
            .put("productId", device?.productId)
            .put("granted", granted)
        repository.recordEvent(CaptureEvent(
            sessionId = session.id, wallTimeMs = now, monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB_PERMISSION", severity = if (granted) "INFO" else "WARNING",
            eventType = if (granted) "USB_PERMISSION_GRANTED" else "USB_PERMISSION_DENIED",
            detailsJson = details.toString()
        ))
    }

    fun describeDevice(device: UsbDevice): JSONObject {
        val root = JSONObject()
        root.put("deviceName", device.deviceName)
        root.put("manufacturerName", device.manufacturerName)
        root.put("productName", device.productName)
        root.put("serialNumberPresent", !device.serialNumber.isNullOrBlank())
        root.put("serialNumber", JSONObject.NULL)
        root.put("version", device.version)
        root.put("vendorIdHex", "0x%04X".format(device.vendorId))
        root.put("productIdHex", "0x%04X".format(device.productId))
        root.put("vendorId", device.vendorId)
        root.put("productId", device.productId)
        root.put("deviceClass", device.deviceClass)
        root.put("deviceSubclass", device.deviceSubclass)
        root.put("deviceProtocol", device.deviceProtocol)
        root.put("interfaceCount", device.interfaceCount)
        val interfaces = JSONArray()
        for (interfaceIndex in 0 until device.interfaceCount) {
            val usbInterface = device.getInterface(interfaceIndex)
            val interfaceJson = JSONObject()
                .put("id", usbInterface.id)
                .put("alternateSetting", usbInterface.alternateSetting)
                .put("interfaceClass", usbInterface.interfaceClass)
                .put("interfaceSubclass", usbInterface.interfaceSubclass)
                .put("interfaceProtocol", usbInterface.interfaceProtocol)
                .put("endpointCount", usbInterface.endpointCount)
            val endpoints = JSONArray()
            for (endpointIndex in 0 until usbInterface.endpointCount) {
                val endpoint = usbInterface.getEndpoint(endpointIndex)
                endpoints.put(JSONObject()
                    .put("address", endpoint.address)
                    .put("number", endpoint.endpointNumber)
                    .put("direction", if (endpoint.direction == 128) "IN" else "OUT")
                    .put("type", endpointTypeName(endpoint.type))
                    .put("maximumPacketSize", endpoint.maxPacketSize)
                    .put("interval", endpoint.interval))
            }
            interfaceJson.put("endpoints", endpoints)
            interfaces.put(interfaceJson)
        }
        root.put("interfaces", interfaces)
        return root
    }

    fun endpointTypeName(type: Int): String = when (type) {
        0 -> "CONTROL"
        1 -> "ISOCHRONOUS"
        2 -> "BULK"
        3 -> "INTERRUPT"
        else -> "UNKNOWN"
    }
}
