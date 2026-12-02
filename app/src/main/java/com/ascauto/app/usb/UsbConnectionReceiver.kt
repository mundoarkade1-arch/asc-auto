package com.ascauto.app.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import com.ascauto.app.MainActivity
import com.ascauto.app.diagnostics.DiagnosticsStore
import com.ascauto.app.capture.CaptureRepository
import android.os.SystemClock
import org.json.JSONObject
import com.ascauto.app.capture.UsbCaptureCollector
import android.hardware.usb.UsbDevice
import android.os.Build

class UsbConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repository = CaptureRepository(context)
        val session = repository.activeSession()
        val device = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
        }
        if (session != null) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                    UsbCaptureCollector.recordAttached(context, repository, session, device)
                UsbManager.ACTION_USB_DEVICE_DETACHED ->
                    UsbCaptureCollector.recordDetached(context, repository, session, device)
            }
        }
        repository.close()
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
