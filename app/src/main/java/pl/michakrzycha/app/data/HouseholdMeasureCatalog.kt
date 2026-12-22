package pl.michakrzycha.app.data

import java.text.Normalizer
import java.util.Locale

/** Approximate kitchen measures. Values describe edible/product mass, never package weight. */
data class HouseholdMeasure(
    val label: String,
    val grams: Double,
    val kind: Kind
) {
    enum class Kind { PIECE, SLICE, SPOON, PINCH }
}

/** A direct volume serving for products whose nutrition is stored per 100 ml. */
data class HouseholdVolumeMeasure(
    val label: String,
    val milliliters: Double
)

/**
 * Product-aware household measures for fast logging.
 * Spoon weights are ingredient-specific; unknown products deliberately receive no guessed measure.
 */
object HouseholdMeasureCatalog {
    private data class Rule(
        val terms: Set<String>,
        val measures: List<HouseholdMeasure>
    )

    private val rules = listOf(
        Rule(setOf("jajko", "jajka", "jajo"), listOf(HouseholdMeasure("1 jajko średnie", 50.0, HouseholdMeasure.Kind.PIECE))),
        Rule(setOf("banan", "banany"), listOf(HouseholdMeasure("1 banan średni", 120.0, HouseholdMeasure.Kind.PIECE))),
        Rule(setOf("jablko", "jablka"), listOf(HouseholdMeasure("1 jabłko średnie", 150.0, HouseholdMeasure.Kind.PIECE))),
        Rule(setOf("bulka", "kajzerka", "bulka pszenna"), listOf(HouseholdMeasure("1 bułka", 60.0, HouseholdMeasure.Kind.PIECE))),
        Rule(setOf("kromka chleba", "chleb", "chleb pszenny", "chleb razowy"), listOf(HouseholdMeasure("1 kromka", 35.0, HouseholdMeasure.Kind.SLICE))),
        Rule(setOf("maslo", "masło"), listOf(
            HouseholdMeasure("1 łyżeczka", 5.0, HouseholdMeasure.Kind.SPOON),
            HouseholdMeasure("1 łyżka", 14.0, HouseholdMeasure.Kind.SPOON)
        )),
        Rule(setOf("olej", "oliwa"), listOf(
            HouseholdMeasure("1 łyżeczka", 5.0, HouseholdMeasure.Kind.SPOON),
            HouseholdMeasure("1 łyżka", 13.5, HouseholdMeasure.Kind.SPOON)
        )),
        Rule(setOf("sol", "sól"), listOf(
            HouseholdMeasure("1 szczypta", 0.4, HouseholdMeasure.Kind.PINCH),
            HouseholdMeasure("1 łyżeczka", 5.0, HouseholdMeasure.Kind.SPOON),
            HouseholdMeasure("1 łyżka", 15.0, HouseholdMeasure.Kind.SPOON)
        )),
        Rule(setOf("cukier", "cukru"), listOf(
            HouseholdMeasure("1 łyżeczka", 5.0, HouseholdMeasure.Kind.SPOON),
            HouseholdMeasure("1 łyżka", 12.5, HouseholdMeasure.Kind.SPOON)
        )),
        Rule(setOf("maka", "mąka", "maka pszenna"), listOf(
            HouseholdMeasure("1 łyżeczka", 3.0, HouseholdMeasure.Kind.SPOON),
            HouseholdMeasure("1 łyżka", 9.0, HouseholdMeasure.Kind.SPOON)
        )),
        Rule(setOf("bulka tarta", "bulka tarta pszenna"), listOf(
            HouseholdMeasure("1 łyżka", 8.0, HouseholdMeasure.Kind.SPOON)
        ))
    )

    /**
     * Direct ml servings for drinks. These values never pass through gram/density conversion;
     * the selected volume is used against nutrition values already expressed per 100 ml.
     */
    fun forLiquidProduct(product: FoodProduct): List<HouseholdVolumeMeasure> {
        if (product.nutritionBasis != NutritionBasis.MILLILITERS) return emptyList()
        val name = normalize(product.name)
        fun hasAny(vararg terms: String) = terms.any { term ->
            val normalized = normalize(term)
            name == normalized || name.startsWith("$normalized ") || name.contains(" $normalized ")
        }
        return when {
            hasAny("piwo", "lager", "ale", "pils") -> listOf(
                HouseholdVolumeMeasure("mała puszka / butelka", 330.0),
                HouseholdVolumeMeasure("szklanka piwa", 500.0),
                HouseholdVolumeMeasure("duża butelka", 500.0)
            )
            hasAny("espresso", "ristretto") -> listOf(
                HouseholdVolumeMeasure("espresso", 30.0),
                HouseholdVolumeMeasure("podwójne espresso", 60.0)
            )
            hasAny("kawa", "cappuccino", "latte", "americano", "flat white") -> listOf(
                HouseholdVolumeMeasure("mała filiżanka", 150.0),
                HouseholdVolumeMeasure("duża filiżanka", 200.0),
                HouseholdVolumeMeasure("kubek kawy", 250.0)
            )
            hasAny("herbata", "napar") -> listOf(
                HouseholdVolumeMeasure("filiżanka herbaty", 200.0),
                HouseholdVolumeMeasure("kubek herbaty", 250.0)
            )
            hasAny("woda", "mineralna") -> listOf(
                HouseholdVolumeMeasure("szklanka wody", 250.0),
                HouseholdVolumeMeasure("mała butelka", 500.0),
                HouseholdVolumeMeasure("duża butelka", 1500.0)
            )
            hasAny("mleko", "maślanka", "kefir", "jogurt pitny") -> listOf(
                HouseholdVolumeMeasure("szklanka", 200.0),
                HouseholdVolumeMeasure("kubek", 250.0),
                HouseholdVolumeMeasure("mała butelka", 330.0)
            )
            hasAny("sok", "nektar", "smoothie") -> listOf(
                HouseholdVolumeMeasure("mała szklanka", 200.0),
                HouseholdVolumeMeasure("szklanka", 250.0),
                HouseholdVolumeMeasure("kartonik", 330.0)
            )
            hasAny("cola", "oranżada", "lemoniada", "napój", "napoj", "energetyk", "izotonik") -> listOf(
                HouseholdVolumeMeasure("szklanka", 250.0),
                HouseholdVolumeMeasure("puszka", 330.0),
                HouseholdVolumeMeasure("butelka", 500.0)
            )
            else -> emptyList()
        }
    }

    fun forProduct(product: FoodProduct): List<HouseholdMeasure> {
        if (product.nutritionBasis != NutritionBasis.GRAMS) return emptyList()
        val name = normalize(product.name)
        val rule = rules.firstOrNull { candidate ->
            candidate.terms.any { term ->
                val normalizedTerm = normalize(term)
                name == normalizedTerm || name.startsWith("$normalizedTerm ") ||
                    name.contains(" $normalizedTerm ")
            }
        } ?: return emptyList()
        return buildList {
            product.unitWeightGrams?.takeIf { it.isFinite() && it in 0.1..5000.0 }?.let {
                add(HouseholdMeasure("1 szt. (zapisana)", it, HouseholdMeasure.Kind.PIECE))
            }
            addAll(rule.measures)
        }.distinctBy { it.label }
    }

    private fun normalize(value: String): String = Normalizer.normalize(
        value.lowercase(Locale.ROOT).replace('ł', 'l'),
        Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim().replace(Regex("\\s+"), " ")
}
