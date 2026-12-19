package pl.michakrzycha.app.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream

/** A bounded, metadata-free in-memory copy of a user-selected meal photo. */
data class PreparedMealPhoto(
    val jpegBytes: ByteArray,
    val width: Int,
    val height: Int,
    val originalMimeType: String,
    val originalByteCount: Int
) {
    val sizeBytes: Int get() = jpegBytes.size
}

sealed class MealPhotoPreparationResult {
    data class Ready(val photo: PreparedMealPhoto) : MealPhotoPreparationResult()
    data class Rejected(val reason: String) : MealPhotoPreparationResult()
}

/**
 * Prepares images locally before any future model call. It does not upload, persist or recognize
 * the image. Re-encoding removes EXIF/GPS metadata; bounded reads prevent oversized input.
 */
object MealPhotoInputProcessor {
    const val MAX_INPUT_BYTES = 12 * 1024 * 1024
    const val MAX_EDGE_PIXELS = 1600

    fun prepare(resolver: ContentResolver, uri: Uri): MealPhotoPreparationResult {
        val mime = resolver.getType(uri)?.lowercase()?.substringBefore(';')
        if (mime !in setOf("image/jpeg", "image/png", "image/webp")) {
            return MealPhotoPreparationResult.Rejected("Wybierz zdjęcie JPG, PNG lub WebP.")
        }

        val raw = try {
            resolver.openInputStream(uri)?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_INPUT_BYTES) return MealPhotoPreparationResult.Rejected(
                        "Zdjęcie jest za duże. Maksymalny rozmiar to 12 MB."
                    )
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: return MealPhotoPreparationResult.Rejected("Nie można odczytać wybranego zdjęcia.")
        } catch (_: Exception) {
            return MealPhotoPreparationResult.Rejected("Nie udało się odczytać zdjęcia.")
        }
        if (raw.isEmpty()) return MealPhotoPreparationResult.Rejected("Wybrany plik jest pusty.")

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return MealPhotoPreparationResult.Rejected("Plik nie zawiera poprawnego obrazu.")
        }
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_EDGE_PIXELS * 2) {
            sample *= 2
        }
        val bitmap = try {
            BitmapFactory.decodeByteArray(
                raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return MealPhotoPreparationResult.Rejected("Nie udało się przetworzyć obrazu.")
        } catch (_: OutOfMemoryError) {
            return MealPhotoPreparationResult.Rejected("Zdjęcie wymaga zbyt dużo pamięci.")
        } catch (_: Exception) {
            return MealPhotoPreparationResult.Rejected("Nie udało się przetworzyć obrazu.")
        }

        return try {
            val scale = minOf(1.0, MAX_EDGE_PIXELS.toDouble() / maxOf(bitmap.width, bitmap.height))
            val resized = if (scale < 1.0) Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            ) else bitmap
            val output = ByteArrayOutputStream()
            if (!resized.compress(Bitmap.CompressFormat.JPEG, 82, output)) {
                return MealPhotoPreparationResult.Rejected("Nie udało się przygotować zdjęcia.")
            }
            MealPhotoPreparationResult.Ready(
                PreparedMealPhoto(
                    jpegBytes = output.toByteArray(),
                    width = resized.width,
                    height = resized.height,
                    originalMimeType = mime!!,
                    originalByteCount = raw.size
                )
            )
        } catch (_: Exception) {
            MealPhotoPreparationResult.Rejected("Nie udało się przygotować zdjęcia.")
        } finally {
            if (bitmap !== null && !bitmap.isRecycled) bitmap.recycle()
        }
    }
}
