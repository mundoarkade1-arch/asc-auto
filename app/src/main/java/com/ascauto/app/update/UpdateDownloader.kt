package com.ascauto.app.update

import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object UpdateDownloader {
    data class Result(val file: File? = null, val sha256: String? = null, val error: String? = null)

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun download(
        metadata: UpdateMetadata,
        destination: File,
        onProgress: (Int) -> Unit = {}
    ): Result {
        val connection = URL(metadata.downloadUrl).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 20_000
            connection.readTimeout = 20_000
            connection.instanceFollowRedirects = true
            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return Result(error = "Download recusado: HTTP $responseCode")
            }
            val total = connection.contentLengthLong
            var downloaded = 0L
            val digest = MessageDigest.getInstance("SHA-256")
            destination.parentFile?.mkdirs()
            destination.outputStream().use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        digest.update(buffer, 0, read)
                        if (total > 0) onProgress(((downloaded * 100) / total).toInt())
                    }
                }
            }
            val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (sha256 != metadata.normalizedSha256) {
                destination.delete()
                Result(error = "Arquivo invalido: SHA-256 divergente")
            } else {
                Result(file = destination, sha256 = sha256)
            }
        } catch (error: Exception) {
            destination.delete()
            Result(error = "Falha no download: ${error.javaClass.simpleName}")
        } finally {
            connection.disconnect()
        }
    }
}
