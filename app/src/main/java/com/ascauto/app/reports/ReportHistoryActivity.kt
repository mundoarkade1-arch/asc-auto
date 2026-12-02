package com.ascauto.app.reports

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReportHistoryActivity : AppCompatActivity() {
    private lateinit var list: LinearLayout
    private lateinit var store: ReportHistoryStore
    private var pendingEntry: ReportHistoryEntry? = null

    private val saveAgain = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val entry = pendingEntry
        if (result.resultCode != Activity.RESULT_OK || result.data?.data == null || entry == null) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        val source = entry.sourcePath?.let(::File)
        if (source == null || !source.exists()) {
            store.updateState(entry.id, "ARQUIVO_INDISPONIVEL", uri.toString())
            refresh()
            return@registerForActivityResult
        }
        val export = ReportExportManager.copyFileToUri(this, source, uri)
        store.updateState(entry.id,
            if (export.error == null) "SALVO" else "ERRO",
            uri.toString())
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ReportHistoryStore(this)
        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            setBackgroundColor(0xFF101317.toInt())
        }
        setContentView(list)
        refresh()
    }

    private fun refresh() {
        list.removeAllViews()
        val title = TextView(this).apply {
            text = "HISTORICO DE RELATORIOS"
            textSize = 24f
            setTextColor(0xFFF4F7FB.toInt())
        }
        list.addView(title)

        val entries = store.entries()
        if (entries.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Nenhum relatorio gerado."
                setTextColor(0xFFC8D0DA.toInt())
                setPadding(0, 24, 0, 0)
            })
            return
        }
        entries.forEach { entry -> list.addView(entryRow(entry)) }
    }

    private fun entryRow(entry: ReportHistoryEntry): LinearLayout {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(entry.createdAtMs))
        val source = entry.sourcePath?.let(::File)
        val available = source?.exists() == true
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF161A1F.toInt())
        }
        row.addView(TextView(this).apply {
            text = "${entry.name}\n${entry.type} | $date | ${entry.sizeBytes} bytes"
            setTextColor(0xFFF4F7FB.toInt())
        })
        row.addView(TextView(this).apply {
            text = "Estado: ${entry.state}${if (!available) " - arquivo indisponivel" else ""}"
            setTextColor(if (available) 0xFFC8D0DA.toInt() else 0xFFF0B35A.toInt())
        })
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
        }
        if (available) {
            actions.addView(actionButton("Compartilhar") {
                try {
                    ReportExportManager.share(this, source!!, entry.mimeType)
                } catch (error: Exception) {
                    store.updateState(entry.id, "ERRO")
                    refresh()
                }
            })
            actions.addView(actionButton("Salvar novamente") {
                pendingEntry = entry
                val intent = ReportExportManager.createDocumentIntent(
                    entry.mimeType,
                    ReportExportManager.suggestedName(
                        entry.name.substringBeforeLast('.'),
                        entry.name.substringAfterLast('.', "txt")
                    )
                )
                saveAgain.launch(intent)
            })
            actions.addView(actionButton("Abrir") {
                val uri = ReportExportManager.getShareUri(this, source!!)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, entry.mimeType)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Abrir ${entry.name}"))
            })
        } else if (entry.savedUri != null) {
            actions.addView(actionButton("Abrir destino salvo") {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(entry.savedUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Abrir ${entry.name}"))
            })
        }
        row.addView(actions)
        list.addView(row)
        return row
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setOnClickListener { action() }
        }
}
