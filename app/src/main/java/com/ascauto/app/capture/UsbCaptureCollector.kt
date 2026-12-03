package com.ascauto.app.capture

import android.content.Context
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.SystemClock
import com.ascauto.app.usb.UsbPermissionResult
import org.json.JSONArray
import org.json.JSONObject

object UsbCaptureCollector {
    fun recordVisibleDeviceSnapshot(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        device: UsbDevice
    ) {
        val now = System.currentTimeMillis()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val permissionGranted = usbManager.hasPermission(device)
        val descriptor = describeDevice(device, permissionGranted)
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = now,
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB",
            severity = "INFO",
            eventType = "USB_HOST_DEVICE_VISIBLE_AT_SNAPSHOT",
            detailsJson = JSONObject()
                .put("deviceName", device.deviceName)
                .put("permissionGranted", permissionGranted)
                .put("descriptor", descriptor)
                .toString()
        ))
        repository.recordDevice(
            session.id, now, device.deviceName,
            device.vendorId, device.productId, device.deviceClass,
            device.deviceSubclass, device.interfaceCount, descriptor
        )
        recordDescriptorErrors(repository, session, device.deviceName, descriptor)
    }

    fun recordAccessorySnapshot(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        accessory: UsbAccessory
    ) {
        recordAccessory(
            context, repository, session, accessory,
            eventType = "USB_ACCESSORY_VISIBLE_AT_SNAPSHOT",
            severity = "INFO"
        )
    }

    fun recordAccessoryAttached(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        accessory: UsbAccessory?
    ) {
        if (accessory == null) {
            recordAccessoryEvent(
                repository, session, "USB_ACCESSORY_ATTACHED", null, "WARNING"
            )
        } else {
            recordAccessory(
                context, repository, session, accessory,
                eventType = "USB_ACCESSORY_ATTACHED",
                severity = "INFO"
            )
        }
    }

    fun recordAccessoryDetached(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        accessory: UsbAccessory?
    ) {
        if (accessory == null) {
            recordAccessoryEvent(
                repository, session, "USB_ACCESSORY_DETACHED", null, "WARNING"
            )
        } else {
            recordAccessoryEvent(
                repository, session, "USB_ACCESSORY_DETACHED", accessory, "WARNING"
            )
        }
    }

    private fun recordAccessory(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        accessory: UsbAccessory,
        eventType: String,
        severity: String
    ) {
        val now = System.currentTimeMillis()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val descriptor = describeAccessory(accessory, usbManager.hasPermission(accessory))
        recordAccessoryEvent(repository, session, eventType, accessory, severity, descriptor)
        repository.recordDevice(
            session.id,
            now,
            "USB_ACCESSORY",
            null,
            null,
            null,
            null,
            null,
            descriptor
        )
    }

    private fun recordAccessoryEvent(
        repository: CaptureRepository,
        session: CaptureSession,
        eventType: String,
        accessory: UsbAccessory?,
        severity: String,
        descriptor: JSONObject = accessory?.let {
            describeAccessory(it, permissionGranted = null)
        } ?: JSONObject()
    ) {
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB_ACCESSORY",
            severity = severity,
            eventType = eventType,
            detailsJson = descriptor.toString()
        ))
    }

    private fun describeAccessory(
        accessory: UsbAccessory,
        permissionGranted: Boolean?
    ): JSONObject = JSONObject()
        .put("deviceType", "USB_ACCESSORY")
        .put("manufacturer", accessory.manufacturer ?: JSONObject.NULL)
        .put("model", accessory.model ?: JSONObject.NULL)
        .put("version", accessory.version ?: JSONObject.NULL)
        .put("permissionGranted", permissionGranted ?: JSONObject.NULL)

    fun recordAttached(context: Context, repository: CaptureRepository, session: CaptureSession,
                       device: UsbDevice?, extraPermission: Boolean? = null) {
        val now = System.currentTimeMillis()
        val monotonic = SystemClock.elapsedRealtimeNanos()
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val permission = device?.let { usbManager.hasPermission(it) }
        val deviceJson = device?.let { describeDevice(it, permission == true) }
            ?: JSONObject().put("device", null)
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("hasPermission", permission)
            .put("descriptor", deviceJson)
            .put("reportedExtraPermission", extraPermission)
        repository.recordEventDeduplicated(CaptureEvent(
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
            recordDescriptorErrors(repository, session, device.deviceName, deviceJson)
        }
    }

    fun recordDetached(context: Context, repository: CaptureRepository, session: CaptureSession,
                       device: UsbDevice?) {
        val now = System.currentTimeMillis()
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("vendorId", device?.vendorId)
            .put("productId", device?.productId)
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id, wallTimeMs = now, monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB", severity = "WARNING", eventType = "USB_DEVICE_DETACHED",
            detailsJson = details.toString()
        ))
    }

    fun recordPermission(context: Context, repository: CaptureRepository, session: CaptureSession,
                         device: UsbDevice?, granted: Boolean) {
        recordPermissionResult(
            context,
            repository,
            session,
            device,
            if (granted) UsbPermissionResult.GRANTED else UsbPermissionResult.DENIED
        )
    }

    fun recordPermissionResult(
        context: Context,
        repository: CaptureRepository,
        session: CaptureSession,
        device: UsbDevice?,
        result: UsbPermissionResult
    ) {
        val now = System.currentTimeMillis()
        val details = JSONObject()
            .put("deviceName", device?.deviceName)
            .put("vendorId", device?.vendorId)
            .put("productId", device?.productId)
            .put("granted", result.granted ?: JSONObject.NULL)
        val eventType = when (result) {
            UsbPermissionResult.GRANTED -> "USB_PERMISSION_GRANTED"
            UsbPermissionResult.DENIED -> "USB_PERMISSION_DENIED"
            UsbPermissionResult.UNKNOWN -> "USB_PERMISSION_RESULT_UNKNOWN"
        }
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id, wallTimeMs = now, monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB_PERMISSION",
            severity = if (result == UsbPermissionResult.DENIED) "WARNING" else "INFO",
            eventType = eventType,
            detailsJson = details.toString()
        ))
    }

    fun recordPermissionRequested(context: Context, repository: CaptureRepository,
                                  session: CaptureSession, device: UsbDevice) {
        val now = System.currentTimeMillis()
        val details = JSONObject()
            .put("deviceName", device.deviceName)
            .put("vendorId", device.vendorId)
            .put("productId", device.productId)
            .put("requested", true)
        repository.recordEventDeduplicated(CaptureEvent(
            sessionId = session.id, wallTimeMs = now,
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB_PERMISSION", severity = "INFO",
            eventType = "USB_PERMISSION_REQUESTED", detailsJson = details.toString()
        ))
    }

    fun describeDevice(device: UsbDevice, hasPermission: Boolean = true): JSONObject {
        val root = JSONObject()
        val descriptorErrors = JSONArray()
        root.put("deviceName", device.deviceName)
        root.put("serialNumber", JSONObject.NULL)
        root.put(
            "manufacturerName",
            if (hasPermission) device.manufacturerName ?: JSONObject.NULL else JSONObject.NULL
        )
        root.put(
            "productName",
            if (hasPermission) device.productName ?: JSONObject.NULL else JSONObject.NULL
        )
        root.put("stringDescriptorsAvailable", hasPermission)
        root.put("version", device.version)
        root.put("vendorIdHex", "0x%04X".format(device.vendorId))
        root.put("productIdHex", "0x%04X".format(device.productId))
        root.put("vendorId", device.vendorId)
        root.put("productId", device.productId)
        root.put("deviceClass", device.deviceClass)
        root.put("deviceSubclass", device.deviceSubclass)
        root.put("deviceProtocol", device.deviceProtocol)
        root.put("interfaceCount", device.interfaceCount)
        val configurationCount = try {
            device.configurationCount
        } catch (error: RuntimeException) {
            descriptorErrors.put("configurationCount:${error.javaClass.simpleName}")
            null
        }
        root.put("configurationCount", configurationCount ?: JSONObject.NULL)
        val configurations = JSONArray()
        for (configurationIndex in 0 until (configurationCount ?: 0)) {
            val configuration = try {
                device.getConfiguration(configurationIndex)
            } catch (error: RuntimeException) {
                descriptorErrors.put(
                    "configuration[$configurationIndex]:${error.javaClass.simpleName}"
                )
                null
            }
            if (configuration != null) {
                configurations.put(JSONObject()
                    .put("id", configuration.id)
                    .put("name", configuration.name ?: JSONObject.NULL)
                    .put("interfaceCount", configuration.interfaceCount)
                    .put("isSelfPowered", configuration.isSelfPowered)
                    .put("isRemoteWakeup", configuration.isRemoteWakeup))
            }
        }
        root.put("configurations", configurations)
        val interfaces = JSONArray()
        for (interfaceIndex in 0 until device.interfaceCount) {
            try {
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
            } catch (error: RuntimeException) {
                descriptorErrors.put(
                    "interface[$interfaceIndex]:${error.javaClass.simpleName}"
                )
            }
        }
        root.put("interfaces", interfaces)
        if (descriptorErrors.length() > 0) {
            root.put("descriptorErrors", descriptorErrors)
        }
        return root
    }

    private fun recordDescriptorErrors(
        repository: CaptureRepository,
        session: CaptureSession,
        deviceName: String,
        descriptor: JSONObject
    ) {
        val errors = descriptor.optJSONArray("descriptorErrors") ?: return
        if (errors.length() == 0) return
        repository.recordEvent(CaptureEvent(
            sessionId = session.id,
            wallTimeMs = System.currentTimeMillis(),
            monotonicNs = SystemClock.elapsedRealtimeNanos(),
            component = "USB",
            severity = "ERROR",
            eventType = "USB_DESCRIPTOR_READ_FAILED",
            detailsJson = JSONObject()
                .put("deviceName", deviceName)
                .put("descriptorErrors", errors)
                .toString()
        ))
    }

    fun endpointTypeName(type: Int): String = when (type) {
        0 -> "CONTROL"
        1 -> "ISOCHRONOUS"
        2 -> "BULK"
        3 -> "INTERRUPT"
        else -> "UNKNOWN"
    }
}
