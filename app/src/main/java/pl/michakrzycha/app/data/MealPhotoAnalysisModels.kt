package pl.michakrzycha.app.data

/**
 * Provenance of a future meal-photo recognition result.
 * ONLINE means the image was sent to an external service after explicit user consent.
 */
enum class MealPhotoAnalysisSource { ON_DEVICE, ONLINE }

/** A vision model's ingredient hypothesis; it is never journaled automatically. */
data class MealPhotoIngredientGuess(
    val id: String,
    val name: String,
    val estimatedAmount: Double,
    val amountBasis: NutritionBasis,
    val confidence: Double,
    /** Set only after the user confirms a catalogue product match. */
    val confirmedProductId: String? = null
) {
    fun isValid(): Boolean =
        id.isNotBlank() && name.isNotBlank() && name.length <= 160 &&
            estimatedAmount.isFinite() && estimatedAmount in 0.1..100000.0 &&
            confidence.isFinite() && confidence in 0.0..1.0 &&
            (confirmedProductId == null || confirmedProductId.isNotBlank())
}

/** One possible dish returned by recognition, with its ingredient hypotheses. */
data class MealPhotoDishCandidate(
    val dishName: String,
    val confidence: Double,
    val ingredients: List<MealPhotoIngredientGuess>
) {
    fun isValid(): Boolean =
        dishName.isNotBlank() && dishName.length <= 160 &&
            confidence.isFinite() && confidence in 0.0..1.0 &&
            ingredients.isNotEmpty() && ingredients.size <= 100 &&
            ingredients.all { it.isValid() }
}

/** Recognition response with explicit processing provenance and consent gate. */
data class MealPhotoRecognitionResult(
    val source: MealPhotoAnalysisSource,
    val candidates: List<MealPhotoDishCandidate>,
    val externalProcessingConsentGranted: Boolean
) {
    fun isValid(): Boolean =
        candidates.isNotEmpty() && candidates.size <= 5 &&
            candidates.all { it.isValid() } &&
            (source != MealPhotoAnalysisSource.ONLINE || externalProcessingConsentGranted)
}

/** Calculated preview only. The caller must ask the user before inserting journal entries. */
data class MealPhotoNutritionEstimate(
    val source: MealPhotoAnalysisSource,
    val totals: NutritionTotals,
    val matchedIngredientCount: Int,
    val unresolvedIngredientNames: List<String>,
    val confidence: Double
) {
    val isComplete: Boolean get() = unresolvedIngredientNames.isEmpty()
}

/**
 * Converts user-confirmed ingredient matches into a nutrition preview using the existing
 * catalogue and portion conversion rules. No database writes or network calls are performed.
 */
object MealPhotoNutritionEstimator {
    fun estimate(
        recognition: MealPhotoRecognitionResult,
        candidateIndex: Int,
        products: List<FoodProduct>
    ): MealPhotoNutritionEstimate? {
        if (!recognition.isValid()) return null
        val candidate = recognition.candidates.getOrNull(candidateIndex) ?: return null
        val productsById = products.associateBy { it.id }
        var totals = NutritionTotals()
        var matched = 0
        val unresolved = mutableListOf<String>()
        val matchedConfidences = mutableListOf<Double>()

        candidate.ingredients.forEach { ingredient ->
            val productId = ingredient.confirmedProductId
            val product = productId?.let(productsById::get)
            if (product == null) {
                unresolved += ingredient.name
                return@forEach
            }
            val amount = FoodPortionCalculator.convertAmount(
                ingredient.estimatedAmount,
                ingredient.amountBasis,
                product.nutritionBasis,
                product.densityGramsPerMl
            )
            if (amount == null) {
                unresolved += ingredient.name
                return@forEach
            }
            val factor = amount / 100.0
            totals = NutritionTotals(
                caloriesKcal = totals.caloriesKcal + product.caloriesPer100 * factor,
                proteinGrams = totals.proteinGrams + product.proteinPer100 * factor,
                fatGrams = totals.fatGrams + product.fatPer100 * factor,
                carbohydratesGrams = totals.carbohydratesGrams + product.carbohydratesPer100 * factor
            )
            matched++
            matchedConfidences += ingredient.confidence
        }

        val ingredientCoverage = if (candidate.ingredients.isEmpty()) 0.0
            else matched.toDouble() / candidate.ingredients.size
        val meanIngredientConfidence = matchedConfidences.takeIf { it.isNotEmpty() }?.average() ?: 0.0
        val combinedConfidence = (candidate.confidence * 0.4 + meanIngredientConfidence * 0.6) *
            ingredientCoverage
        return MealPhotoNutritionEstimate(
            source = recognition.source,
            totals = totals,
            matchedIngredientCount = matched,
            unresolvedIngredientNames = unresolved.distinct(),
            confidence = combinedConfidence.coerceIn(0.0, 1.0)
        )
    }
}
