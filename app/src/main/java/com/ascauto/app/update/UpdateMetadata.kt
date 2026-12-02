package com.ascauto.app.update

data class UpdateMetadata(
    val versionName: String,
    val versionCode: Int,
    val downloadUrl: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkSha256: String,
    val publishedAt: String
) {
    val normalizedSha256: String get() = apkSha256.trim().lowercase()
}
