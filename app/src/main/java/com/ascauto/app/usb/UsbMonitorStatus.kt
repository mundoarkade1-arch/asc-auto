package com.ascauto.app.usb

import org.json.JSONObject

data class UsbMonitorStatus(
    val receiverRegistered: Boolean,
    val initializationError: String? = null
) {
    val state: String
        get() = when {
            receiverRegistered -> "REGISTERED"
            initializationError != null -> "INITIALIZATION_FAILED"
            else -> "NOT_INITIALIZED"
        }

    fun toJson(): JSONObject = JSONObject()
        .put("receiverState", state)
        .put("receiverRegistered", receiverRegistered)
        .put("initializationError", initializationError ?: JSONObject.NULL)
}
