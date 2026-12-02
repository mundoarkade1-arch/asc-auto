package com.ascauto.app.capture

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.ascauto.app.databinding.ActivityHomologationCaptureBinding

class HomologationCaptureActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomologationCaptureBinding
    private lateinit var repository: CaptureRepository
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
        handler.removeCallbacks(refresh)
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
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
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "ASC Auto - Captura USB de homologacao")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        binding.captureAlert.text = "Relatorio pronto. Escolha para onde compartilhar."
        startActivity(Intent.createChooser(intent, "Exportar captura USB"))
    }

    private fun refreshStatus() {
        val session = repository.latestFinishedOrActive()
        val usbManager = getSystemService(USB_SERVICE) as UsbManager
        val devices = usbManager.deviceList
        binding.usbStatus.text = if (devices.isEmpty()) "USB: nenhum dispositivo"
        else "USB: ${devices.size} dispositivo(s)"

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

    private fun formatDuration(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d:%02d".format(hours, minutes, seconds)
    }
}
