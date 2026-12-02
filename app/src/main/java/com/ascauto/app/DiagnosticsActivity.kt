package com.ascauto.app

import android.os.Bundle
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.appcompat.app.AppCompatActivity
import com.ascauto.app.databinding.ActivityDiagnosticsBinding
import com.ascauto.app.diagnostics.DiagnosticsStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DiagnosticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.refreshDiagnostics.setOnClickListener { refreshDiagnostics() }
        binding.exportDiagnostics.setOnClickListener { exportDiagnostics() }
        val preferences = getSharedPreferences("asc_usb", MODE_PRIVATE)
        binding.autoStartUsb.isChecked = preferences.getBoolean("auto_start_usb", false)
        binding.autoStartUsb.setOnCheckedChangeListener { _, checked ->
            preferences.edit().putBoolean("auto_start_usb", checked).apply()
        }
        refreshDiagnostics()
    }

    private fun refreshDiagnostics() {
        DiagnosticsStore.clear()
        val usbManager = getSystemService(USB_SERVICE) as UsbManager
        val devices = usbManager.deviceList
        addResult("USB_HOST", packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST),
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST))
                "Host USB suportado pelo Android" else "Host USB indisponivel")
        addResult("USB_DEVICES", true, "${devices.size} dispositivo(s) USB identificado(s)")
        devices.values.forEach { device ->
            val permission = usbManager.hasPermission(device)
            addResult(
                "USB_DEVICE_${device.deviceId}",
                permission,
                "VID=0x${device.vendorId.toString(16).uppercase()} " +
                    "PID=0x${device.productId.toString(16).uppercase()} " +
                    "interfaces=${device.interfaceCount}; permissao=" +
                    if (permission) "concedida" else "pendente"
            )
        }
        addResult("ANDROID_AUTO_INSTALLED", isPackageInstalled("com.google.android.projection.gearhead"),
            if (isPackageInstalled("com.google.android.projection.gearhead"))
                "Android Auto encontrado" else "Android Auto nao instalado ou oculto")
        addResult("NOTIFICATIONS", Build.VERSION.SDK_INT < 33 ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED,
            if (Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED) "Permissao de notificacao concedida"
            else "Permissao de notificacao pendente")
        addResult("UNKNOWN_APP_SOURCES", Build.VERSION.SDK_INT < 26 ||
            packageManager.canRequestPackageInstalls(),
            if (Build.VERSION.SDK_INT < 26 || packageManager.canRequestPackageInstalls())
                "Instalacao desta origem autorizada" else "Autorizacao de instalacao pendente")
        addResult("APP_PACKAGE", true,
            "Pacote $packageName, versao ${packageManager.getPackageInfo(packageName, 0).versionName}")
        binding.diagnosticLog.text = DiagnosticsStore.entries()
    }

    private fun addResult(component: String, ok: Boolean, detail: String) {
        val level = if (ok) "OK" else "ATTENTION"
        DiagnosticsStore.add("$level $component: $detail")
    }

    private fun isPackageInstalled(packageName: String): Boolean = try {
        packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun exportDiagnostics() {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val report = File(cacheDir, "asc-diagnostics-$stamp.txt")
        val header = "ASC Auto technical report\nPackage=$packageName\n" +
            "Android=${Build.VERSION.RELEASE} API=${Build.VERSION.SDK_INT}\n\n"
        report.writeText(header + DiagnosticsStore.entries())
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", report)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ASC Auto - Relatorio tecnico")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Exportar diagnostico"))
    }
}
