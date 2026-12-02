package com.ascauto.app.update

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ascauto.app.databinding.ActivityUpdateBinding
import java.io.File
import java.util.concurrent.Executors

class UpdateActivity : AppCompatActivity() {
    private lateinit var binding: ActivityUpdateBinding
    private val executor = Executors.newSingleThreadExecutor()
    private var availableMetadata: UpdateMetadata? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val packageInfo = packageManager.getPackageInfo(packageName, 0)
        val installedCode = if (Build.VERSION.SDK_INT >= 28) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }
        val installedName = packageInfo.versionName ?: "desconhecida"
        binding.currentVersion.text =
            "Versao instalada: $installedName (code $installedCode)"

        binding.checkForUpdates.setOnClickListener { checkUpdates(installedCode) }
        binding.downloadAndInstall.setOnClickListener { downloadAndInstall() }

        val preferences = getSharedPreferences("asc_update", MODE_PRIVATE)
        val lastCheck = preferences.getLong("last_check", 0)
        val availableName = preferences.getString("available_name", null)
        if (availableName != null) {
            binding.latestVersion.text = "Versao mais recente: $availableName"
        }
        if (lastCheck > 0) {
            binding.updateStatus.text =
                "Ultima verificacao registrada no dispositivo"
        }
        checkUpdates(installedCode)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun checkUpdates(installedCode: Long) {
        binding.updateStatus.text = "Verificando atualizacoes..."
        binding.updateProgress.visibility = android.view.View.GONE
        binding.downloadAndInstall.isEnabled = false
        executor.execute {
            when (val result = UpdateChecker.check(installedCode.toInt())) {
                is UpdateChecker.Result.Available -> runOnUiThread {
                    availableMetadata = result.metadata
                    binding.latestVersion.text =
                        "Versao mais recente: ${result.metadata.versionName} (code ${result.metadata.versionCode})"
                    binding.updateStatus.text = "Nova versao disponivel"
                    binding.releaseNotes.text =
                        result.metadata.releaseNotes.ifBlank { "Sem notas de versao." }
                    binding.downloadAndInstall.isEnabled = true
                    saveCheckResult(result.metadata)
                }
                is UpdateChecker.Result.UpToDate -> runOnUiThread {
                    availableMetadata = null
                    binding.latestVersion.text = "Versao mais recente: ja atualizada"
                    binding.updateStatus.text = "Aplicativo atualizado"
                    binding.releaseNotes.text = ""
                    saveCheckResult(null)
                }
                is UpdateChecker.Result.Failure -> runOnUiThread {
                    availableMetadata = null
                    binding.updateStatus.text = "Erro ao verificar: ${result.message}"
                    binding.releaseNotes.text = ""
                }
            }
        }
    }

    private fun saveCheckResult(metadata: UpdateMetadata?) {
        val preferences = getSharedPreferences("asc_update", MODE_PRIVATE)
        preferences.edit()
            .putLong("last_check", System.currentTimeMillis())
            .apply {
                if (metadata == null) {
                    remove("available_name")
                    remove("available_code")
                } else {
                    putInt("available_code", metadata.versionCode)
                    putString("available_name", metadata.versionName)
                }
            }.apply()
    }

    private fun downloadAndInstall() {
        val metadata = availableMetadata ?: return
        binding.updateStatus.text = "Baixando atualizacao..."
        binding.updateProgress.visibility = android.view.View.VISIBLE
        binding.updateProgress.progress = 0
        binding.downloadAndInstall.isEnabled = false

        executor.execute {
            val directory = File(cacheDir, "updates")
            directory.mkdirs()
            val file = File(directory, "asc-auto-${metadata.versionName}.apk")
            val result = UpdateDownloader.download(metadata, file) { progress ->
                runOnUiThread { binding.updateProgress.progress = progress }
            }
            if (result.error != null) {
                runOnUiThread {
                    binding.updateStatus.text = "Erro ao baixar: ${result.error}"
                    binding.downloadAndInstall.isEnabled = true
                }
                return@execute
            }
            val downloadedFile = result.file
            if (downloadedFile == null) {
                runOnUiThread {
                    binding.updateStatus.text = "Arquivo invalido"
                    binding.downloadAndInstall.isEnabled = true
                }
                return@execute
            }
            runOnUiThread {
                binding.updateStatus.text = "Verificando integridade..."
            }
            val validation = UpdateInstaller.validateApk(this, downloadedFile, metadata)
            runOnUiThread {
                when (validation) {
                    is UpdateInstaller.Validation.Valid -> {
                        binding.updateStatus.text = "Aguardando instalacao"
                        binding.updateProgress.visibility = android.view.View.GONE
                        if (!UpdateInstaller.canInstall(this)) {
                            binding.updateStatus.text =
                                "Aguardando autorizacao para instalar fontes desconhecidas"
                            UpdateInstaller.openInstallSettings(this)
                        } else {
                            UpdateInstaller.launchInstaller(this, downloadedFile)
                        }
                    }
                    is UpdateInstaller.Validation.Invalid -> {
                        downloadedFile.delete()
                        binding.updateStatus.text =
                            "Arquivo invalido: ${validation.message}"
                        binding.downloadAndInstall.isEnabled = true
                        binding.updateProgress.visibility = android.view.View.GONE
                    }
                }
            }
        }
    }
}
