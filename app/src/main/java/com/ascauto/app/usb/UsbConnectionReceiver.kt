package com.ascauto.app.usb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import com.ascauto.app.MainActivity
import com.ascauto.app.capture.CaptureRepository
import com.ascauto.app.capture.CaptureService
import com.ascauto.app.capture.UsbCaptureCollector
import com.ascauto.app.diagnostics.DiagnosticsStore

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
        val accessory = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_ACCESSORY, UsbAccessory::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<UsbAccessory>(UsbManager.EXTRA_ACCESSORY)
        }
        if (session != null) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED ->
                    UsbCaptureCollector.recordAttached(context, repository, session, device)
                UsbManager.ACTION_USB_DEVICE_DETACHED ->
                    UsbCaptureCollector.recordDetached(context, repository, session, device)
            UsbManager.ACTION_USB_ACCESSORY_ATTACHED ->
                UsbCaptureCollector.recordAccessoryAttached(
                    context, repository, session, accessory
                )
            UsbManager.ACTION_USB_ACCESSORY_DETACHED ->
                UsbCaptureCollector.recordAccessoryDetached(
                    context, repository, session, accessory
                )
            }
            if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED ||
            intent.action == UsbManager.ACTION_USB_ACCESSORY_ATTACHED
            ) {
                context.startForegroundService(
                    Intent(context, CaptureService::class.java)
                        .setAction(CaptureService.ACTION_START)
                )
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
                            .setAction(intent.action)
                            .putExtra(UsbManager.EXTRA_DEVICE, device)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    DiagnosticsStore.add("USB_HOST_DEVICE_ATTACHED: ASC Auto iniciado automaticamente")
                } else {
                    DiagnosticsStore.add("USB_HOST_DEVICE_ATTACHED: inicializacao automatica desativada")
                }
            UsbManager.ACTION_USB_DEVICE_DETACHED ->
                DiagnosticsStore.add("USB_HOST_DEVICE_DETACHED")
            UsbManager.ACTION_USB_ACCESSORY_ATTACHED ->
                DiagnosticsStore.add("USB_ACCESSORY_ATTACHED")
            UsbManager.ACTION_USB_ACCESSORY_DETACHED ->
                DiagnosticsStore.add("USB_ACCESSORY_DETACHED")
        }
    }
}
