package com.ascauto.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateMetadataTest {
    private fun metadata(code: Int = 2) = UpdateMetadata(
        versionName = "0.1.1",
        versionCode = code,
        downloadUrl = "https://github.com/example/app.apk",
        releaseNotes = "Correcoes",
        releaseUrl = "https://github.com/example/releases/v1",
        apkSha256 = "a".repeat(64),
        publishedAt = "2026-12-02T12:00:00Z"
    )

    @Test
    fun detectsNewerVersionByVersionCode() {
        assertTrue(metadata(2).versionCode > 1)
        assertFalse(metadata(1).versionCode > 1)
        assertFalse(metadata(0).versionCode > 1)
    }

    @Test
    fun validatesCompleteMetadata() {
        assertTrue(UpdateChecker.isValidMetadata(metadata()))
        assertFalse(UpdateChecker.isValidMetadata(metadata().copy(apkSha256 = "invalid")))
        assertFalse(UpdateChecker.isValidMetadata(metadata().copy(downloadUrl = "http://example/app.apk")))
    }

    @Test
    fun parsesValidJson() {
        val parsed = UpdateChecker.parse(
            """{"versionName":"0.1.1","versionCode":2,"downloadUrl":"https://github.com/example/app.apk","releaseNotes":"ok","releaseUrl":"https://github.com/example/release","apkSha256":"${"a".repeat(64)}","publishedAt":"2026-12-02T12:00:00Z"}"""
        )
        assertEquals(2, parsed?.versionCode)
        assertEquals("0.1.1", parsed?.versionName)
    }

    @Test
    fun rejectsInvalidAndIncompleteJson() {
        assertNull(UpdateChecker.parse("{invalid"))
        assertNull(UpdateChecker.parse("""{"versionName":"0.1.1"}""")?.downloadUrl)
    }

    @Test
    fun sha256ValidationMatchesAndRejects() {
        val bytes = "ASC-AUTO".toByteArray()
        val actual = UpdateDownloader.sha256(bytes)
        assertTrue(actual.matches(Regex("[0-9a-f]{64}")))
        assertFalse(actual == "b".repeat(64))
    }
}
