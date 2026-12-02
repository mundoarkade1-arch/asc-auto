package com.ascauto.app.usb

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.BatteryManager
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject

object UsbConnectionInspector {
    fun observe(
        context: Context,
        observedAtMs: Long = System.currentTimeMillis(),
        monotonicNanos: Long = SystemClock.elapsedRealtimeNanos()
    ): UsbConnectionObservation {
        val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val hasPluggedState = batteryIntent?.hasExtra(BatteryManager.EXTRA_PLUGGED) == true
        val pluggedRaw = batteryIntent?.takeIf { hasPluggedState }
            ?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val batteryStatus = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        )

        return UsbConnectionObservation(
            observedAtMs = observedAtMs,
            monotonicNanos = monotonicNanos,
            hostDevices = usbManager.deviceList.values
                .sortedBy { it.deviceName }
                .map { device ->
                    UsbHostDeviceObservation(
                        deviceName = device.deviceName,
                        vendorId = device.vendorId,
                        productId = device.productId,
                        deviceClass = device.deviceClass,
                        deviceSubclass = device.deviceSubclass,
                        interfaceCount = device.interfaceCount,
                        permissionGranted = usbManager.hasPermission(device)
                    )
                },
            accessories = usbManager.accessoryList.orEmpty().map { accessory ->
                UsbAccessoryObservation(
                    manufacturer = accessory.manufacturer,
                    model = accessory.model,
                    version = accessory.version,
                    permissionGranted = usbManager.hasPermission(accessory)
                )
            },
            powerSource = powerSource(pluggedRaw),
            chargingState = chargingState(batteryStatus),
            batteryPluggedRaw = pluggedRaw,
            batteryObservationAvailable = hasPluggedState,
            hostModeSupported = context.packageManager.hasSystemFeature(
                "android.hardware.usb.host"
            ),
            accessoryModeSupported = context.packageManager.hasSystemFeature(
                "android.hardware.usb.accessory"
            )
        )
    }

    fun toJson(observation: UsbConnectionObservation, trigger: String): JSONObject {
        val hostDevices = JSONArray()
        observation.hostDevices.forEach { device ->
            hostDevices.put(JSONObject()
                .put("deviceName", device.deviceName)
                .put("vendorId", device.vendorId)
                .put("vendorIdHex", "0x%04X".format(device.vendorId))
                .put("productId", device.productId)
                .put("productIdHex", "0x%04X".format(device.productId))
                .put("deviceClass", device.deviceClass)
                .put("deviceSubclass", device.deviceSubclass)
                .put("interfaceCount", device.interfaceCount)
                .put("permissionGranted", device.permissionGranted))
        }
        val accessories = JSONArray()
        observation.accessories.forEach { accessory ->
            accessories.put(JSONObject()
                .put("manufacturer", accessory.manufacturer ?: JSONObject.NULL)
                .put("model", accessory.model ?: JSONObject.NULL)
                .put("version", accessory.version ?: JSONObject.NULL)
                .put("permissionGranted", accessory.permissionGranted))
        }
        return JSONObject()
            .put("observedAtMs", observation.observedAtMs)
            .put("monotonicNanos", observation.monotonicNanos)
            .put("trigger", trigger)
            .put("state", observation.state.name)
            .put("title", observation.state.title)
            .put("description", observation.state.description)
            .put("confidence", observation.state.confidence)
            .put("recommendation", observation.state.recommendation)
            .put("hostDeviceCount", observation.hostDevices.size)
            .put("hostDevices", hostDevices)
            .put("accessoryCount", observation.accessories.size)
            .put("accessories", accessories)
            .put("powerSource", observation.powerSource.name)
            .put("chargingState", observation.chargingState.name)
            .put("batteryPluggedRaw", observation.batteryPluggedRaw ?: JSONObject.NULL)
            .put("batteryObservationAvailable", observation.batteryObservationAvailable)
            .put("hostModeSupported", observation.hostModeSupported)
            .put("accessoryModeSupported", observation.accessoryModeSupported)
            .put("usbDataRole", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
            .put("usbConfigurationState", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
            .put("usbLinkSpeed", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
            .put("controllerState", "NOT_EXPOSED_BY_PUBLIC_ANDROID_USB_API")
            .put("powerNegotiation", "BATTERY_SOURCE_ONLY; PD_DETAILS_NOT_EXPOSED")
            .put("usbStateBroadcast", "NOT_USED_AS_A_PUBLIC_API")
            .put("source", JSONArray()
                .put("UsbManager.getDeviceList")
                .put("UsbManager.getAccessoryList")
                .put("Intent.ACTION_BATTERY_CHANGED / BatteryManager.EXTRA_PLUGGED"))
    }

    private fun powerSource(plugged: Int?): UsbPowerSource = when (plugged) {
        null -> UsbPowerSource.UNKNOWN
        0 -> UsbPowerSource.UNPLUGGED
        BatteryManager.BATTERY_PLUGGED_USB -> UsbPowerSource.USB
        BatteryManager.BATTERY_PLUGGED_AC -> UsbPowerSource.AC
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> UsbPowerSource.WIRELESS
        BatteryManager.BATTERY_PLUGGED_DOCK -> UsbPowerSource.DOCK
        else -> UsbPowerSource.OTHER
    }

    private fun chargingState(status: Int?): UsbChargingState = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> UsbChargingState.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> UsbChargingState.DISCHARGING
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> UsbChargingState.NOT_CHARGING
        BatteryManager.BATTERY_STATUS_FULL -> UsbChargingState.FULL
        else -> UsbChargingState.UNKNOWN
    }
}
