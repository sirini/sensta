package me.data.repository

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NuboBoardRepositoryUploadTest {
    @Test
    fun `upload succeeds only when every selected photo became an image`() {
        assertTrue(hasExpectedUploadedImages(expectedCount = 3, actualCount = 3))
        assertFalse(hasExpectedUploadedImages(expectedCount = 3, actualCount = 0))
        assertFalse(hasExpectedUploadedImages(expectedCount = 3, actualCount = 2))
    }

    @Test
    fun `empty attachment requests never count as a complete photo upload`() {
        assertFalse(hasExpectedUploadedImages(expectedCount = 0, actualCount = 0))
    }
}
