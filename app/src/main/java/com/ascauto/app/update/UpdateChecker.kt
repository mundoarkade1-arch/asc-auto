package com.ascauto.app.update

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object UpdateChecker {
    const val LATEST_URL =
        "https://github.com/mundoarkade1-arch/asc-auto/releases/latest/download/latest.json"

    sealed class Result {
        data class Available(val metadata: UpdateMetadata) : Result()
        data object UpToDate : Result()
        data class Failure(val message: String) : Result()
    }

    fun check(installedVersionCode: Int): Result {
        val connection = URL(LATEST_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = true
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) {
                Result.Failure("GitHub respondeu com HTTP $code")
            } else {
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val metadata = parse(text)
                    ?: return Result.Failure("Metadados de atualizacao invalidos")
                if (!isValidMetadata(metadata)) {
                    Result.Failure("Metadados incompletos")
                } else if (metadata.versionCode > installedVersionCode) {
                    Result.Available(metadata)
                } else {
                    Result.UpToDate
                }
            }
        } catch (error: Exception) {
            Result.Failure("Falha ao verificar atualizacoes: ${error.javaClass.simpleName}")
        } finally {
            connection.disconnect()
        }
    }

    fun parse(json: String): UpdateMetadata? = try {
        val root = JSONObject(json)
        val metadata = UpdateMetadata(
            versionName = root.optString("versionName"),
            versionCode = root.optInt("versionCode", -1),
            downloadUrl = root.optString("downloadUrl"),
            releaseNotes = root.optString("releaseNotes"),
            releaseUrl = root.optString("releaseUrl"),
            apkSha256 = root.optString("apkSha256"),
            publishedAt = root.optString("publishedAt")
        )
        metadata.takeIf { isValidMetadata(it) }
    } catch (_: Exception) {
        parseFallback(json)
    }

    private fun parseFallback(json: String): UpdateMetadata? = try {
        val metadata = UpdateMetadata(
            versionName = extractString(json, "versionName") ?: "",
            versionCode = extractInt(json, "versionCode") ?: -1,
            downloadUrl = extractString(json, "downloadUrl") ?: "",
            releaseNotes = extractString(json, "releaseNotes") ?: "",
            releaseUrl = extractString(json, "releaseUrl") ?: "",
            apkSha256 = extractString(json, "apkSha256") ?: "",
            publishedAt = extractString(json, "publishedAt") ?: ""
        )
        metadata.takeIf { isValidMetadata(it) }
    } catch (_: Exception) {
        null
    }

    private fun extractString(json: String, key: String): String? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"([^\"]*)\"")
        return pattern.find(json)?.groupValues?.get(1)
    }

    private fun extractInt(json: String, key: String): Int? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(\\d+)")
        return pattern.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    fun isValidMetadata(metadata: UpdateMetadata): Boolean =
        metadata.versionName.isNotBlank() &&
            metadata.versionCode > 0 &&
            metadata.downloadUrl.startsWith("https://") &&
            metadata.releaseUrl.startsWith("https://") &&
            Regex("[0-9a-fA-F]{64}").matches(metadata.apkSha256.trim())
}
