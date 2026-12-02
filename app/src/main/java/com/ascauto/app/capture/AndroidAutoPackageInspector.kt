package com.ascauto.app.capture

import android.content.Context
import android.content.pm.PackageManager

object AndroidAutoPackageInspector {
    const val OFFICIAL_PACKAGE = "com.google.android.projection.gearhead"

    enum class Status {
        INSTALLED_AND_VISIBLE,
        NOT_INSTALLED_OR_NOT_VISIBLE,
        QUERY_INCONCLUSIVE
    }

    data class Result(
        val packageName: String,
        val status: Status,
        val visibleToApp: Boolean,
        val detail: String
    )

    fun inspect(context: Context): Result = try {
        context.packageManager.getPackageInfo(OFFICIAL_PACKAGE, 0)
        Result(
            OFFICIAL_PACKAGE,
            Status.INSTALLED_AND_VISIBLE,
            true,
            "Pacote consultado explicitamente e visivel ao ASC Auto"
        )
    } catch (error: PackageManager.NameNotFoundException) {
        Result(
            OFFICIAL_PACKAGE,
            Status.NOT_INSTALLED_OR_NOT_VISIBLE,
            false,
            "Pacote nao encontrado ou nao visivel pela consulta especifica"
        )
    } catch (error: Exception) {
        Result(
            OFFICIAL_PACKAGE,
            Status.QUERY_INCONCLUSIVE,
            false,
            "Consulta inconclusiva: ${error.javaClass.simpleName}"
        )
    }
}
