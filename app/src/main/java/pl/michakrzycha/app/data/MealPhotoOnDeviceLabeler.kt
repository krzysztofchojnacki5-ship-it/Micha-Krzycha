package pl.michakrzycha.app.data

import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** A broad visual label from the bundled on-device model; it is not an ingredient diagnosis. */
data class MealPhotoVisualLabel(
    val rawLabel: String,
    val confidence: Double
) {
    val displayName: String
        get() = POLISH_LABELS[rawLabel.lowercase()] ?: rawLabel

    fun isValid(): Boolean =
        rawLabel.isNotBlank() && rawLabel.length <= 120 &&
            confidence.isFinite() && confidence in 0.0..1.0

    companion object {
        private val POLISH_LABELS = mapOf(
            "food" to "Jedzenie",
            "dish" to "Potrawa",
            "ingredient" to "Składnik",
            "vegetable" to "Warzywa",
            "fruit" to "Owoce",
            "meat" to "Mięso",
            "bread" to "Pieczywo",
            "dessert" to "Deser",
            "salad" to "Sałatka",
            "pizza" to "Pizza",
            "pasta" to "Makaron",
            "soup" to "Zupa",
            "beverage" to "Napój",
            "dairy" to "Nabiał",
            "egg" to "Jajko",
            "rice" to "Ryż",
            "seafood" to "Owoce morza",
            "sandwich" to "Kanapka",
            "snack" to "Przekąska"
        )
    }
}

/**
 * Runs Google's bundled image-labeling model locally. It returns visual hints only;
 * labels are not treated as verified ingredients and are never added to the journal.
 */
object MealPhotoOnDeviceLabeler {
    suspend fun analyze(photo: PreparedMealPhoto): List<MealPhotoVisualLabel> {
        require(photo.isValid()) { "Zdjęcie nie przeszło walidacji." }
        val bitmap = BitmapFactory.decodeByteArray(photo.jpegBytes, 0, photo.jpegBytes.size)
            ?: error("Nie udało się odczytać przygotowanego zdjęcia.")
        val labeler: ImageLabeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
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
            labels.asSequence()
                .map { MealPhotoVisualLabel(it.text, it.confidence.toDouble()) }
                .filter { it.isValid() && it.confidence >= 0.35 }
                .sortedByDescending { it.confidence }
                .distinctBy { it.rawLabel.lowercase() }
                .take(8)
                .toList()
        } finally {
            labeler.close()
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
}
