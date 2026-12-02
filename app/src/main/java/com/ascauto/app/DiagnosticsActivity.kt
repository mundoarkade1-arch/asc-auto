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
import android.net.Uri
import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import com.ascauto.app.reports.ReportExportManager
import com.ascauto.app.reports.ReportHistoryStore
import com.ascauto.app.reports.ReportHistoryActivity
import com.ascauto.app.capture.AndroidAutoPackageInspector
import com.ascauto.app.usb.UsbConnectionInspector

class DiagnosticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticsBinding
    private var pendingDiagnosticFile: File? = null

    private val createDiagnosticDocument = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val file = pendingDiagnosticFile
        if (result.resultCode != Activity.RESULT_OK || result.data?.data == null || file == null) {
            binding.diagnosticLog.append("\nEXPORT_CANCELLED: Operacao cancelada pelo usuario.")
            return@registerForActivityResult
        }
        val uri = result.data?.data ?: return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
        }
        val exportResult = ReportExportManager.copyFileToUri(this, file, uri)
        if (exportResult.error != null) {
            binding.diagnosticLog.append("\nEXPORT_ERROR: ${exportResult.error}")
            ReportExportManager.addHistory(
                this, file.name, "Diagnostico", file, "text/plain",
                "ERRO", uri.toString()
            )
        } else {
            binding.diagnosticLog.append(
                "\nEXPORT_SUCCESS: ${file.name}; ${file.length()} bytes; destino=$uri"
            )
            ReportExportManager.addHistory(
                this, file.name, "Diagnostico", file, "text/plain",
                "SALVO", uri.toString()
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.refreshDiagnostics.setOnClickListener { refreshDiagnostics() }
        binding.exportDiagnostics.setOnClickListener { exportDiagnostics() }
        binding.shareDiagnostics.setOnClickListener { shareDiagnostics() }
        binding.historyDiagnostics.setOnClickListener {
            startActivity(Intent(this, ReportHistoryActivity::class.java))
        }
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
        val usbObservation = UsbConnectionInspector.observe(this)
        addResult("USB_HOST_SUPPORT", packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST),
            if (packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST))
                "Host USB suportado pelo Android" else "Host USB indisponivel")
        DiagnosticsStore.add(
            "OBSERVED USB_PUBLIC_STATE: ${usbObservation.state.name}; " +
                "hostDevices=${usbObservation.hostDevices.size}; " +
                "accessories=${usbObservation.accessories.size}; " +
                "powerSource=${usbObservation.powerSource}"
        )
        DiagnosticsStore.add(
            "LIMIT USB_ROLE: papel de dados e estado configurado nao estao expostos " +
                "pelas APIs USB publicas usadas pelo ASC Auto."
        )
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
        val androidAuto = AndroidAutoPackageInspector.inspect(this)
        addResult(
            "ANDROID_AUTO_PACKAGE",
            androidAuto.status == AndroidAutoPackageInspector.Status.INSTALLED_AND_VISIBLE,
            "Status=${androidAuto.status.name}; visivel=${androidAuto.visibleToApp}; " +
                "versao=${androidAuto.versionName ?: "indisponivel"}; ${androidAuto.detail}"
        )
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
        pendingDiagnosticFile = report
        val name = ReportExportManager.suggestedName("ASC-Auto-Diagnostico", "txt")
        val intent = ReportExportManager.createDocumentIntent("text/plain", name)
        createDiagnosticDocument.launch(intent)
    }

    private fun shareDiagnostics() {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val report = File(cacheDir, "asc-diagnostics-$stamp.txt")
        val header = "ASC Auto technical report\nPackage=$packageName\n" +
            "Android=${Build.VERSION.RELEASE} API=${Build.VERSION.SDK_INT}\n\n"
        report.writeText(header + DiagnosticsStore.entries())
        try {
            ReportExportManager.share(this, report, "text/plain")
            ReportExportManager.addHistory(
                this, report.name, "Diagnostico", report, "text/plain", "COMPARTILHADO"
            )
        } catch (error: Exception) {
            binding.diagnosticLog.append("\nSHARE_ERROR: ${error.message}")
            ReportExportManager.addHistory(
                this, report.name, "Diagnostico", report, "text/plain", "ERRO"
            )
        }
    }
}
