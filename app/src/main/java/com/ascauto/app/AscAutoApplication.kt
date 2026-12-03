package com.ascauto.app

import android.app.Application
import com.ascauto.app.diagnostics.DiagnosticsStore

class AscAutoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        DiagnosticsStore.initialize(this)
    }
}
