package pl.michakrzycha.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPhotoInputPolicyTest {

    private fun validPhoto() = PreparedMealPhoto(
        jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
        width = 1200,
        height = 900,
        originalMimeType = "image/jpeg",
        originalByteCount = 500_000
    )

    @Test
    fun preparedPhotoMustHaveBoundedDimensionsAndInputSize() {
        assertTrue(validPhoto().isValid())
        assertFalse(validPhoto().copy(width = 1601).isValid())
        assertFalse(validPhoto().copy(height = 0).isValid())
        assertFalse(validPhoto().copy(originalByteCount = MealPhotoInputProcessor.MAX_INPUT_BYTES + 1).isValid())
    }

    @Test
    fun preparedPayloadMustBeJpegAndWithinOutputLimit() {
        assertTrue(validPhoto().isValid())
        assertFalse(validPhoto().copy(jpegBytes = byteArrayOf(1, 2, 3, 4)).isValid())
        assertFalse(
            validPhoto().copy(jpegBytes = ByteArray(8 * 1024 * 1024 + 1)).isValid()
        )
    }

    @Test
    fun onlineTransferRequiresExplicitConsentAndValidPhoto() {
        val photo = validPhoto()
        assertFalse(MealPhotoConsentGate.maySendOnline(photo, consentGranted = false))
        assertTrue(MealPhotoConsentGate.maySendOnline(photo, consentGranted = true))
        assertFalse(
            MealPhotoConsentGate.maySendOnline(
                photo.copy(width = 0), consentGranted = true
            )
        )
    }

    @Test
    fun acceptedMimeTypesAreStrictlyValidated() {
        assertTrue(validPhoto().copy(originalMimeType = "image/png").isValid())
        assertTrue(validPhoto().copy(originalMimeType = "image/webp").isValid())
        assertFalse(validPhoto().copy(originalMimeType = "image/gif").isValid())
    }
}
