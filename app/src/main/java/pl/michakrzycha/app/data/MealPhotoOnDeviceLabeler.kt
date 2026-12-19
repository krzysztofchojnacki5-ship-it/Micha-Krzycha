package pl.michakrzycha.app.data

import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Runs Google's bundled image-labeling model locally. It returns visual hints only;
 * labels are not treated as verified ingredients and are never added to the journal.
 */
object MealPhotoOnDeviceLabeler {
    suspend fun analyze(photo: PreparedMealPhoto): List<MealPhotoVisualLabel> {
        require(photo.isValid()) { "Zdjęcie nie przeszło walidacji." }
        val bitmap = try {
            BitmapFactory.decodeByteArray(photo.jpegBytes, 0, photo.jpegBytes.size)
                ?: error("Nie udało się odczytać przygotowanego zdjęcia.")
        } catch (_: OutOfMemoryError) {
            error("Brakuje pamięci na analizę tego zdjęcia.")
        }
        val labeler: ImageLabeler = try {
            ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
        } catch (error: Exception) {
            bitmap.recycle()
            throw error
        } catch (error: OutOfMemoryError) {
            bitmap.recycle()
            throw IllegalStateException("Brakuje pamięci na uruchomienie modelu obrazu.", error)
        }
        return try {
            val labels = suspendCancellableCoroutine { continuation ->
                labeler.process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener { result ->
                        if (continuation.isActive) continuation.resume(result)
                    }
                    .addOnFailureListener { error ->
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
            }
            MealPhotoVisualLabelFilter.select(
                labels.map { MealPhotoVisualLabel(it.text, it.confidence.toDouble()) }
            )
        } finally {
            labeler.close()
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}
