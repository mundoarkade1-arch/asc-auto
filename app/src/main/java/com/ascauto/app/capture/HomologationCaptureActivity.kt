package com.ascauto.app.capture

import android.Manifest
import android.content.Context
import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.app.Activity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ascauto.app.databinding.ActivityHomologationCaptureBinding
import com.ascauto.app.reports.ReportExportManager
import com.ascauto.app.reports.ReportHistoryActivity
import com.ascauto.app.usb.UsbConnectionInspector
import com.ascauto.app.usb.UsbConnectionObservation

class HomologationCaptureActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomologationCaptureBinding
    private lateinit var repository: CaptureRepository
    private var pendingZipFile: java.io.File? = null
    private var usbObservation: UsbConnectionObservation? = null
    private var usbStateReceiverRegistered = false
    private val usbStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            updateUsbObservation()
            refreshStatus()
        }
    }

    private val createZipDocument = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val file = pendingZipFile
        if (result.resultCode != Activity.RESULT_OK || result.data?.data == null || file == null) {
            binding.captureAlert.text = "Cancelado. Nenhum arquivo foi salvo."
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
        val export = ReportExportManager.copyFileToUri(this, file, uri)
        if (export.error != null) {
            binding.captureAlert.text = "Erro ao salvar: ${export.error}"
            ReportExportManager.addHistory(
                this, file.name, "ZIP", file, "application/zip", "ERRO", uri.toString()
            )
        } else {
            binding.captureAlert.text =
                "Sucesso: ${file.name}; ${file.length()} bytes; destino=$uri"
            ReportExportManager.addHistory(
                this, file.name, "ZIP", file, "application/zip", "SALVO", uri.toString()
            )
        }
    }
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            refreshStatus()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomologationCaptureBinding.inflate(layoutInflater)
        setContentView(binding.root)
        repository = CaptureRepository(this)

        binding.startCapture.setOnClickListener { startCapture() }
        binding.pauseCapture.setOnClickListener { togglePause() }
        binding.finishCapture.setOnClickListener { finishCapture() }
        binding.exportCapture.setOnClickListener { exportCapture() }
        binding.shareCapture.setOnClickListener { shareCapture() }
        binding.historyCapture.setOnClickListener {
            startActivity(Intent(this, ReportHistoryActivity::class.java))
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3102)
        }
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_ATTACHED)
            addAction(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            this, usbStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        usbStateReceiverRegistered = true
        updateUsbObservation()
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        if (usbStateReceiverRegistered) {
            unregisterReceiver(usbStateReceiver)
            usbStateReceiverRegistered = false
        }
        super.onPause()
    }

    override fun onDestroy() {
        repository.close()
        super.onDestroy()
    }

    private fun startCapture() {
        val intent = Intent(this, CaptureService::class.java).setAction(CaptureService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        binding.captureStatus.text = "Captura em andamento"
        binding.captureAlert.text =
            "Conecte o cabo da Kinup agora. Os eventos observados pelo Android serao registrados."
        refreshStatus()
    }

    private fun togglePause() {
        val session = repository.activeSession() ?: return
        val action = if (session.state == "PAUSED") {
            binding.pauseCapture.text = "Pausar"
            CaptureService.ACTION_RESUME
        } else {
            binding.pauseCapture.text = "Retomar"
            CaptureService.ACTION_PAUSE
        }
        startService(Intent(this, CaptureService::class.java).setAction(action))
    }

    private fun finishCapture() {
        val session = repository.activeSession()
        if (session == null) {
            binding.captureStatus.text = "Captura parada"
            binding.captureAlert.text = "Nao existe uma captura em andamento."
            return
        }
        startService(Intent(this, CaptureService::class.java).setAction(CaptureService.ACTION_FINISH))
        binding.captureStatus.text = "Captura finalizada"
        binding.captureAlert.text = "Captura finalizada. Use Exportar ZIP para compartilhar."
    }

    private fun exportCapture() {
        val session = repository.latestFinishedOrActive()
        if (session == null) {
            binding.captureAlert.text = "Inicie uma captura antes de exportar."
            return
        }
        binding.captureAlert.text = "Gerando ZIP completo..."
        val result = CaptureReportExporter.export(this, repository, session)
        if (result.error != null) {
            binding.captureAlert.text = "Erro na exportacao: ${result.error}"
            return
        }
        val file = result.file ?: return
        val validationError = ReportExportManager.validateZip(file)
        if (validationError != null) {
            binding.captureAlert.text = "Arquivo invalido: $validationError"
            ReportExportManager.addHistory(
                this, file.name, "ZIP", file, "application/zip", "ERRO"
            )
            return
        }
        pendingZipFile = file
        val name = ReportExportManager.suggestedName("ASC-Auto-Homologacao", "zip")
        createZipDocument.launch(
            ReportExportManager.createDocumentIntent("application/zip", name)
        )
    }

    private fun shareCapture() {
        val session = repository.latestFinishedOrActive()
        if (session == null) {
            binding.captureAlert.text = "Inicie e finalize uma captura antes de compartilhar."
            return
        }
        val result = CaptureReportExporter.export(this, repository, session)
        val file = result.file
        if (result.error != null || file == null) {
            binding.captureAlert.text = "Erro ao gerar o ZIP: ${result.error ?: "arquivo ausente"}"
            return
        }
        val validationError = ReportExportManager.validateZip(file)
        if (validationError != null) {
            binding.captureAlert.text = "Arquivo invalido: $validationError"
            return
        }
        try {
            ReportExportManager.share(this, file, "application/zip")
            ReportExportManager.addHistory(
                this, file.name, "ZIP", file, "application/zip", "SELETOR_ABERTO"
            )
            binding.captureAlert.text = "Escolha o aplicativo para compartilhar."
        } catch (error: Exception) {
            binding.captureAlert.text = "Erro ao compartilhar: ${error.message}"
            ReportExportManager.addHistory(
                this, file.name, "ZIP", file, "application/zip", "ERRO"
            )
        }
    }

    private fun refreshStatus() {
        val session = repository.latestFinishedOrActive()
        val observation = usbObservation ?: UsbConnectionInspector.observe(this).also {
            usbObservation = it
        }
        binding.usbStatus.text = "USB: ${observation.state.title}"
        binding.usbGuidance.text =
            "${observation.state.description} ${observation.state.recommendation}"

        if (session == null) {
            binding.captureStatus.text = "Captura parada"
            binding.captureDuration.text = "Duracao: 00:00:00"
            binding.eventCount.text = "Eventos: 0"
            binding.pauseCapture.isEnabled = false
            binding.finishCapture.isEnabled = false
            binding.startCapture.isEnabled = true
            binding.exportCapture.isEnabled = false
            binding.captureLog.text = "Nenhum evento."
            return
        }

        val active = session.endedAtMs == null
        binding.captureStatus.text = when (session.state) {
            "PAUSED" -> "Captura pausada"
            "FINISHED" -> "Captura finalizada"
            "RUNNING" -> "Captura em andamento"
            else -> "Captura parada"
        }
        val duration = CaptureReportExporter.durationMs(session)
        binding.captureDuration.text = "Duracao: ${formatDuration(duration)}"
        val events = repository.events(session.id)
        binding.eventCount.text = "Eventos: ${events.size}"
        binding.lastEvent.text = "Ultimo evento: " +
            (events.lastOrNull()?.let { "${it.eventType} - ${it.component}" } ?: "nenhum")
        binding.captureLog.text = if (events.isEmpty()) "Nenhum evento."
        else events.takeLast(20).joinToString("\n") {
            "${it.eventType} | ${it.component} | ${it.severity}"
        }
        binding.pauseCapture.isEnabled = active
        binding.finishCapture.isEnabled = active
        binding.startCapture.isEnabled = !active
        binding.exportCapture.isEnabled = !events.isEmpty()
        binding.pauseCapture.text = if (session.state == "PAUSED") "Retomar" else "Pausar"
    }

    private fun updateUsbObservation() {
        usbObservation = UsbConnectionInspector.observe(this)
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }
}
