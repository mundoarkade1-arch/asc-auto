package com.ascauto.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.ascauto.app.databinding.ActivityDiagnosticsBinding
import com.ascauto.app.diagnostics.DiagnosticsStore

class DiagnosticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDiagnosticsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDiagnosticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.diagnosticLog.text = DiagnosticsStore.entries()
    }
}
