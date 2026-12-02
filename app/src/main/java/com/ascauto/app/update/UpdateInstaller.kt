package com.ascauto.app.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

object UpdateInstaller {
    sealed class Validation {
        data object Valid : Validation()
        data class Invalid(val message: String) : Validation()
    }

    fun validateApk(context: Context, file: File, metadata: UpdateMetadata): Validation {
        val packageManager = context.packageManager
        val info: PackageInfo? = packageManager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_ACTIVITIES
        )
        if (info == null) return Validation.Invalid("Nao foi possivel validar o APK")
        if (info.packageName != context.packageName) {
            return Validation.Invalid("O APK pertence a outro pacote")
        }
        val archiveVersionCode = if (Build.VERSION.SDK_INT >= 28) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        val installedVersionCode = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCodeCompat()
        if (archiveVersionCode <= installedVersionCode) {
            return Validation.Invalid("A versao do APK nao supera a instalada")
        }
        if (archiveVersionCode != metadata.versionCode.toLong()) {
            return Validation.Invalid("A versao do APK difere dos metadados")
        }
        return Validation.Valid
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun openInstallSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun launchInstaller(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun PackageInfo.longVersionCodeCompat(): Long =
        if (Build.VERSION.SDK_INT >= 28) longVersionCode else {
            @Suppress("DEPRECATION")
            versionCode.toLong()
        }
}
