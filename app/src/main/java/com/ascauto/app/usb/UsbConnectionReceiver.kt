package com.ascauto.app.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import com.ascauto.app.diagnostics.DiagnosticsStore

class UsbConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                DiagnosticsStore.add("USB_DEVICE_ATTACHED")
            UsbManager.ACTION_USB_DEVICE_DETACHED ->
                DiagnosticsStore.add("USB_DEVICE_DETACHED")
        }
    }
}
