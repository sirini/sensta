package me.data.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UploadTest {
    @Test
    fun `supported display name extension is retained`() {
        assertEquals(".jpeg", uploadImageSuffix("여행 사진.JPEG", "image/jpeg"))
    }

    @Test
    fun `mime type supplies an extension when display name has none`() {
        assertEquals(".png", uploadImageSuffix("shared-photo", "image/png"))
    }

    @Test
    fun `temporary copy of an unsupported format uses a safe suffix`() {
        assertEquals(".jpg", uploadImageSuffix("camera.heic", "image/heic"))
    }
}
