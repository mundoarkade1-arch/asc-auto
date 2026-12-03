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
import android.content.pm.PackageManager
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.ascauto.app.databinding.ActivityMainBinding
import com.ascauto.app.diagnostics.DiagnosticsStore
import com.ascauto.app.usb.UsbDeviceFormatter
import com.ascauto.app.update.UpdateActivity
import com.ascauto.app.update.UpdateChecker
import com.ascauto.app.usb.UsbConnectionManager
import com.ascauto.app.usb.UsbConnectionInspector
import com.ascauto.app.usb.UsbPermissionResult
import com.ascauto.app.capture.CaptureRepository
import com.ascauto.app.capture.UsbCaptureCollector
import com.ascauto.app.capture.CaptureService
import com.ascauto.app.capture.HomologationCaptureActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    companion object {
        const val ACTION_USB_PERMISSION = "com.ascauto.app.USB_PERMISSION"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var usbManager: UsbManager
    private val updateExecutor = Executors.newSingleThreadExecutor()

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED,
                UsbManager.ACTION_USB_ACCESSORY_ATTACHED,
                UsbManager.ACTION_USB_ACCESSORY_DETACHED,
                Intent.ACTION_BATTERY_CHANGED,
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> refreshUsbState()
                ACTION_USB_PERMISSION,
                CaptureService.ACTION_USB_PERMISSION -> {
                    recordUsbPermissionResult(intent)
                    refreshUsbState()
                }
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
        binding.openUpdates.setOnClickListener {
            startActivity(Intent(this, UpdateActivity::class.java))
        }
        binding.openCapture.setOnClickListener {
            startActivity(Intent(this, HomologationCaptureActivity::class.java))
        }

        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(ACTION_USB_PERMISSION)
            addAction(CaptureService.ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshUsbState()
        handleUsbIntent(intent)
        createNotificationChannel()
        checkForUpdateInBackground()
    }

    override fun onDestroy() {
        unregisterReceiver(usbReceiver)
        updateExecutor.shutdown()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        checkForUpdateInBackground()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUsbIntent(intent)
        refreshUsbState()
    }

    private fun handleUsbIntent(intent: Intent?) {
        if (intent?.action != UsbManager.ACTION_USB_DEVICE_ATTACHED) return
        val device = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
        } ?: return
        val captureRepository = CaptureRepository(this)
        try {
            val session = captureRepository.activeSession()
            if (session != null) {
                UsbCaptureCollector.recordAttached(this, captureRepository, session, device)
                val serviceIntent = Intent(this, CaptureService::class.java)
                    .setAction(CaptureService.ACTION_START)
                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            } else {
                DiagnosticsStore.add(
                    "USB_HOST_DEVICE_ATTACHED: nenhum capture session ativo para registrar."
                )
            }
        } finally {
            captureRepository.close()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "asc_updates",
                "Atualizacoes ASC",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos de novas versoes do ASC Auto"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun checkForUpdateInBackground() {
        val preferences = getSharedPreferences("asc_update", MODE_PRIVATE)
        val lastCheck = preferences.getLong("last_check", 0)
        val minimumInterval = 6 * 60 * 60 * 1000L
        if (System.currentTimeMillis() - lastCheck < minimumInterval) return

        updateExecutor.execute {
            val installedCode = if (Build.VERSION.SDK_INT >= 28) {
                packageManager.getPackageInfo(packageName, 0).longVersionCode
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).versionCode.toLong()
            }
            when (val result = UpdateChecker.check(installedCode.toInt())) {
                is UpdateChecker.Result.Available -> {
                    preferences.edit()
                        .putLong("last_check", System.currentTimeMillis())
                        .putInt("available_code", result.metadata.versionCode)
                        .putString("available_name", result.metadata.versionName)
                        .apply()
                    runOnUiThread { showUpdateNotification(result.metadata.versionName) }
                }
                is UpdateChecker.Result.UpToDate,
                is UpdateChecker.Result.Failure -> {
                    preferences.edit().putLong("last_check", System.currentTimeMillis()).apply()
                }
            }
        }
    }

    private fun showUpdateNotification(versionName: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(this, UpdateActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            200,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val notification = NotificationCompat.Builder(this, "asc_updates")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Nova versao ASC Auto")
            .setContentText("Versao $versionName disponivel")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(this).notify(1001, notification)
    }

    private fun scanUsbDevices() {
        val devices = usbManager.deviceList
        DiagnosticsStore.add("USB Host scan: ${devices.size} device(s)")
        if (devices.isEmpty()) {
            val observation = UsbConnectionInspector.observe(this)
            binding.connectionStatus.text = observation.state.title
            binding.deviceDetails.text = observationSummary(observation)
            DiagnosticsStore.add(
                "OBSERVED USB_STATE: ${observation.state.name}; " +
                    "hostDevices=0; accessories=${observation.accessories.size}; " +
                    "powerSource=${observation.powerSource}"
            )
            return
        }

        val descriptions = mutableListOf<String>()
        devices.values.forEach { device ->
            val description = UsbDeviceFormatter.format(device)
            descriptions += description
            DiagnosticsStore.add(description)
            if (!usbManager.hasPermission(device)) {
                requestPermission(device)
            } else {
                val inspection = UsbConnectionManager.inspect(this, device)
                descriptions[descriptions.lastIndex] =
                    "${descriptions.last()}\n${inspection.message}"
            }
        }
        binding.connectionStatus.text = "${devices.size} dispositivo(s)"
        binding.deviceDetails.text = descriptions.joinToString("\n\n")
    }

    private fun requestPermission(device: UsbDevice) {
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val captureRepository = CaptureRepository(this)
        captureRepository.activeSession()?.let {
            UsbCaptureCollector.recordPermissionRequested(this, captureRepository, it, device)
        }
        captureRepository.close()
        val permissionIntent = PendingIntent.getBroadcast(
            this,
            0,
            Intent(CaptureService.ACTION_USB_PERMISSION).setPackage(packageName),
            flags
        )
        usbManager.requestPermission(device, permissionIntent)
        DiagnosticsStore.add("Solicitando permissao USB para VID=${device.vendorId} PID=${device.productId}")
    }

    private fun recordUsbPermissionResult(intent: Intent) {
        val device = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<UsbDevice>(UsbManager.EXTRA_DEVICE)
        }
        val result = UsbPermissionResult.fromPermissionExtra(
            intent.hasExtra(UsbManager.EXTRA_PERMISSION_GRANTED),
            intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
        )
        val deviceDetails = device?.let {
            "device=${it.deviceName}; VID=0x${it.vendorId.toString(16).uppercase()}; " +
                "PID=0x${it.productId.toString(16).uppercase()}"
        } ?: "device=unknown"
        DiagnosticsStore.add("USB_PERMISSION_${result.name}: $deviceDetails")
    }

    private fun refreshUsbState() {
        val devices = usbManager.deviceList
        val observation = UsbConnectionInspector.observe(this)
        if (devices.isEmpty()) {
            binding.connectionStatus.text = observation.state.title
            binding.deviceDetails.text = observationSummary(observation)
            return
        }

        val details = devices.values.joinToString("\n\n") { device ->
            val permission = if (usbManager.hasPermission(device)) "permitido" else "aguardando"
            val inspection = if (usbManager.hasPermission(device)) {
                "\n${UsbConnectionManager.inspect(this, device).message}"
            } else ""
            "${UsbDeviceFormatter.format(device)}\nPermissao: $permission$inspection"
        }
        binding.connectionStatus.text =
            if (devices.values.any { usbManager.hasPermission(it) }) "Permissao concedida" else "Permissao pendente"
        binding.deviceDetails.text = details
    }

    private fun observationSummary(
        observation: com.ascauto.app.usb.UsbConnectionObservation
    ): String = buildString {
        append(observation.state.description)
        append("\n\nHost devices: ").append(observation.hostDevices.size)
        append("\nUSB accessories: ").append(observation.accessories.size)
        append("\nFonte de energia: ").append(observation.powerSource)
        append("\nEstado de dados/configuracao: nao exposto pelas APIs publicas do Android.")
        append("\n\n").append(observation.state.recommendation)
        observation.accessories.forEach {
            append("\n\nAccessory: ")
                .append(it.manufacturer ?: "fabricante indisponivel")
                .append(" / ")
                .append(it.model ?: "modelo indisponivel")
        }
    }
}
