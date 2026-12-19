package pl.michakrzycha.app.data

import java.util.Locale

/**
 * Converts broad visual labels into safer Polish catalogue queries.
 * This is vocabulary normalization only: it does not claim that a food is present.
 */
object MealPhotoCatalogSearchHints {
    private val specificQueries = mapOf(
        "vegetable" to "warzywa",
        "fruit" to "owoce",
        "meat" to "mięso",
        "poultry" to "drób",
        "chicken" to "kurczak",
        "beef" to "wołowina",
        "pork" to "wieprzowina",
        "fish" to "ryby",
        "seafood" to "owoce morza",
        "bread" to "pieczywo",
        "rice" to "ryż",
        "pasta" to "makaron",
        "grain" to "kasze i zboża",
        "legume" to "rośliny strączkowe",
        "nut" to "orzechy",
        "potato" to "ziemniaki",
        "egg" to "jajka",
        "cheese" to "sery",
        "milk" to "mleko",
        "yogurt" to "jogurt",
        "dairy" to "nabiał",
        "salad" to "sałatka",
        "soup" to "zupa",
        "dessert" to "deser",
        "sandwich" to "kanapka",
        "snack" to "przekąska",
        "pizza" to "pizza",
        "beverage" to "napój"
    )

    private val genericLabels = setOf(
        "food", "dish", "ingredient", "cuisine", "recipe", "food product",
        "meal", "plate", "bowl", "tableware"
    )

    /**
     * Returns null for generic or weak labels. The query is a search suggestion,
     * not an ingredient confirmation or an amount estimate.
     */
    fun queryFor(label: MealPhotoVisualLabel, minimumConfidence: Double = 0.45): String? {
        if (!label.isValid() || !minimumConfidence.isFinite() ||
            minimumConfidence !in 0.0..1.0 || label.confidence < minimumConfidence
        ) return null
        val normalized = label.rawLabel.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        if (normalized in genericLabels) return null
        return specificQueries[normalized]
            ?: label.displayName.takeIf { label.isUsefulSearchHint && it.length in 2..80 }
    }
}
