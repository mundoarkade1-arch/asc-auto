package com.ascauto.app.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import com.ascauto.app.MainActivity
import com.ascauto.app.diagnostics.DiagnosticsStore

class UsbConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                if (context.getSharedPreferences("asc_usb", Context.MODE_PRIVATE)
                        .getBoolean("auto_start_usb", false)
                ) {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    DiagnosticsStore.add("USB_DEVICE_ATTACHED: ASC Auto iniciado automaticamente")
                } else {
                    DiagnosticsStore.add("USB_DEVICE_ATTACHED: inicializacao automatica desativada")
                }
            UsbManager.ACTION_USB_DEVICE_DETACHED ->
                DiagnosticsStore.add("USB_DEVICE_DETACHED")
        }
    }
}
