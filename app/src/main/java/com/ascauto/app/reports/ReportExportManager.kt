package com.ascauto.app.reports

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

object ReportExportManager {
    data class ExportResult(
        val file: File? = null,
        val error: String? = null
    )

    fun createDiagnosticFile(context: Context, content: String): ExportResult {
        return try {
            val dir = File(context.cacheDir, "reports")
            dir.mkdirs()
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(dir, "ASC-Auto-Diagnostico-$stamp.txt")
            file.writeText(content)
            ExportResult(file)
        } catch (error: Exception) {
            ExportResult(error = "${error.javaClass.simpleName}: ${error.message ?: "Falha ao gerar TXT"}")
        }
    }

    fun validateZip(file: File): String? {
        if (!file.exists()) return "Arquivo ZIP ausente"
        if (file.length() == 0L) return "Arquivo ZIP vazio"
        return try {
            ZipFile(file).use { zip ->
                val required = setOf(
                    "report.html",
                    "events.json",
                    "usb_devices.json",
                    "session_info.json",
                    "diagnostics.txt",
                    "errors.txt",
                    "README.txt"
                )
                val names = zip.entries().toList().map { it.name }.toSet()
                val missing = required - names
                if (missing.isNotEmpty()) return "ZIP incompleto: ${missing.joinToString()}"
                zip.entries().asSequence().forEach { entry: ZipEntry ->
                    if (entry.size < 0) return "Entrada ZIP invalida: ${entry.name}"
                }
            }
            null
        } catch (error: Exception) {
            "Falha ao validar ZIP: ${error.javaClass.simpleName}"
        }
    }

    fun copyFileToUri(context: Context, file: File, uri: Uri): ExportResult {
        return try {
            context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                file.inputStream().use { input ->
                    input.copyTo(output)
                }
                output.flush()
            } ?: return ExportResult(error = "O Android nao abriu o destino selecionado")

            val savedSize = try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: file.length()
            } catch (_: Exception) {
                file.length()
            }
            if (savedSize <= 0) return ExportResult(error = "Arquivo salvo com tamanho invalido")
            ExportResult(file)
        } catch (error: Exception) {
            ExportResult(error = "${error.javaClass.simpleName}: ${error.message ?: "Falha ao gravar"}")
        }
    }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun share(context: Context, file: File, mimeType: String) {
        val uri = getShareUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = android.content.ClipData.newRawUri(file.name, uri)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar ${file.name}")
        val resolvers = context.packageManager.queryIntentActivities(chooser,
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        if (resolvers.isEmpty()) {
            throw IllegalStateException("Nenhum aplicativo instalado pode receber este arquivo")
        }
        context.startActivity(chooser)
    }

    fun shareMultiple(context: Context, files: List<File>) {
        val uris = ArrayList<Uri>()
        files.forEach { uris += getShareUri(context, it) }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "*/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar relatórios ASC Auto")
        val resolvers = context.packageManager.queryIntentActivities(chooser,
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        if (resolvers.isEmpty()) {
            throw IllegalStateException("Nenhum aplicativo instalado pode receber estes arquivos")
        }
        context.startActivity(chooser)
    }

    fun createDocumentIntent(mimeType: String, suggestedName: String): Intent {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, suggestedName)
        }
        try {
            val downloadUri = DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:Download"
            )
            intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, downloadUri)
        } catch (_: Exception) {
        }
        return intent
    }

    fun suggestedName(prefix: String, extension: String): String =
        "$prefix-${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}.$extension"

    fun addHistory(context: Context, name: String, type: String, file: File?,
                   mimeType: String, state: String, savedUri: String? = null): ReportHistoryEntry {
        val entry = ReportHistoryEntry(
            id = UUID.randomUUID().toString(),
            name = name,
            type = type,
            createdAtMs = System.currentTimeMillis(),
            sizeBytes = file?.length() ?: 0L,
            state = state,
            sourcePath = file?.absolutePath,
            savedUri = savedUri,
            mimeType = mimeType
        )
        ReportHistoryStore(context).add(entry)
        return entry
    }
}
