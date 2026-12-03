package com.ascauto.app.usb

enum class UsbPermissionResult(val granted: Boolean?) {
    GRANTED(true),
    DENIED(false),
    UNKNOWN(null);

    companion object {
        fun fromPermissionExtra(hasExtra: Boolean, granted: Boolean): UsbPermissionResult =
            when {
                !hasExtra -> UNKNOWN
                granted -> GRANTED
                else -> DENIED
            }
    }
}
