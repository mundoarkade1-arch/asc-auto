package com.ascauto.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ascauto.app.databinding.ActivityMainBinding
import com.ascauto.app.diagnostics.DiagnosticsStore
import com.ascauto.app.usb.UsbDeviceFormatter

class MainActivity : AppCompatActivity() {
    companion object {
        const val ACTION_USB_PERMISSION = "com.ascauto.app.USB_PERMISSION"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var usbManager: UsbManager

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED,
                ACTION_USB_PERMISSION -> refreshUsbState()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        usbManager = getSystemService(USB_SERVICE) as UsbManager

        binding.scanUsb.setOnClickListener { scanUsbDevices() }
        binding.openDiagnostics.setOnClickListener {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshUsbState()
    }

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        super.onDestroy()
    }

    private fun scanUsbDevices() {
        val devices = usbManager.deviceList
        DiagnosticsStore.clear()
        DiagnosticsStore.add("USB scan: ${devices.size} device(s)")
        if (devices.isEmpty()) {
            binding.connectionStatus.text = "Nenhum dispositivo"
            binding.deviceDetails.text = "Nenhum dispositivo USB identificado."
            DiagnosticsStore.add("Nenhum dispositivo USB encontrado")
            return
        }

        val descriptions = mutableListOf<String>()
        devices.values.forEach { device ->
            val description = UsbDeviceFormatter.format(device)
            descriptions += description
            DiagnosticsStore.add(description)
            if (!usbManager.hasPermission(device)) {
                requestPermission(device)
            }
        }
        binding.connectionStatus.text = "${devices.size} dispositivo(s)"
        binding.deviceDetails.text = descriptions.joinToString("\n\n")
    }

    private fun requestPermission(device: UsbDevice) {
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val permissionIntent = PendingIntent.getBroadcast(
            this,
            0,
            Intent(ACTION_USB_PERMISSION).setPackage(packageName),
            flags
        )
        usbManager.requestPermission(device, permissionIntent)
        DiagnosticsStore.add("Solicitando permissao USB para VID=${device.vendorId} PID=${device.productId}")
    }

    private fun refreshUsbState() {
        val devices = usbManager.deviceList
        if (devices.isEmpty()) {
            binding.connectionStatus.text = "Nenhum dispositivo"
            binding.deviceDetails.text = "Aguardando dispositivo USB..."
            return
        }

        val details = devices.values.joinToString("\n\n") { device ->
            val permission = if (usbManager.hasPermission(device)) "permitido" else "aguardando"
            "${UsbDeviceFormatter.format(device)}\nPermissao: $permission"
        }
        binding.connectionStatus.text =
            if (devices.values.any { usbManager.hasPermission(it) }) "Permissao concedida" else "Permissao pendente"
        binding.deviceDetails.text = details
    }
}
