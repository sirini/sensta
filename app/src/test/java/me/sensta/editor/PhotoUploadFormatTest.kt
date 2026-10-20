package me.sensta.editor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoUploadFormatTest {
    @Test
    fun `HEIC and HEIF photos are transcoded before upload`() {
        assertTrue(shouldTranscodeForUpload("image/heic", "camera.heic"))
        assertTrue(shouldTranscodeForUpload("image/heif", "camera.heif"))
    }

    @Test
    fun `server compatible photos keep their original bytes`() {
        assertFalse(shouldTranscodeForUpload("image/jpeg", "camera.jpg"))
        assertFalse(shouldTranscodeForUpload("image/png", "export.png"))
        assertFalse(shouldTranscodeForUpload(null, "download.WEBP"))
    }

    @Test
    fun `unknown photo formats are normalized instead of silently sent`() {
        assertTrue(shouldTranscodeForUpload("image/x-adobe-dng", "camera.dng"))
        assertTrue(shouldTranscodeForUpload(null, "untitled"))
    }
}
