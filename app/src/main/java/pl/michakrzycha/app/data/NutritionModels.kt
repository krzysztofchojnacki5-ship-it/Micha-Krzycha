package pl.michakrzycha.app.data

import kotlin.math.roundToInt

/**
 * Daily targets are user-defined. Values are intentionally not tied to one person's profile.
 */
data class DailyGoals(
    val caloriesKcal: Int = 2000,
    val proteinGrams: Double = 120.0,
    val fatGrams: Double = 70.0,
    val carbohydratesGrams: Double = 250.0
) {
    fun isValid(): Boolean =
        caloriesKcal > 0 &&
            proteinGrams.isFinite() && proteinGrams > 0.0 &&
            fatGrams.isFinite() && fatGrams > 0.0 &&
            carbohydratesGrams.isFinite() && carbohydratesGrams > 0.0
}

enum class NutritionBasis { GRAMS, MILLILITERS }

/** Normalizes EAN/UPC input before it is sent to the product lookup service. */
object FoodBarcodeValidator {
    fun normalize(raw: String): String? {
        // Scanner input must be ASCII digits; Unicode numeral lookalikes are not GTIN data.
        val value = raw.trim()
        if (value.length !in 8..14 || value.any { it !in '0'..'9' }) return null
        // Eight-digit scans include both EAN-8 and UPC-E; preserve them for provider lookup.
        if (value.length == 8) return value
        if (value.length !in setOf(12, 13, 14)) return null
        val digits = value.map { it - '0' }
        val weightedSum = digits.dropLast(1).asReversed().mapIndexed { index, digit ->
            digit * if (index % 2 == 0) 3 else 1
        }.sum()
        val expectedCheckDigit = (10 - weightedSum % 10) % 10
        return value.takeIf { digits.last() == expectedCheckDigit }
    }
}

/**
 * Optional micronutrient values per 100 g or 100 ml, matching the product's nutritionBasis.
 * Null means the source did not provide a value; it must never be interpreted as zero.
 */
data class FoodNutrientProfile(
    val fiberGrams: Double? = null,
    val sugarsGrams: Double? = null,
    val saturatedFatGrams: Double? = null,
    val sodiumMg: Double? = null,
    val potassiumMg: Double? = null,
    val calciumMg: Double? = null,
    val ironMg: Double? = null,
    val magnesiumMg: Double? = null,
    val vitaminCMg: Double? = null,
    val vitaminDMicrograms: Double? = null,
    val vitaminB12Micrograms: Double? = null
) {
    private val values: List<Pair<String, Double?>>
        get() = listOf(
            "Błonnik" to fiberGrams,
            "Cukry" to sugarsGrams,
            "Tłuszcze nasycone" to saturatedFatGrams,
            "Sód" to sodiumMg,
            "Potas" to potassiumMg,
            "Wapń" to calciumMg,
            "Żelazo" to ironMg,
            "Magnez" to magnesiumMg,
            "Witamina C" to vitaminCMg,
            "Witamina D" to vitaminDMicrograms,
            "Witamina B12" to vitaminB12Micrograms
        )

    /** Number of micronutrients actually supplied by the source; null is not treated as zero. */
    val availableNutrientCount: Int
        get() = values.count { it.second != null }

    val nutrientCoveragePercent: Int
        get() = (availableNutrientCount * 100.0 / values.size).roundToInt()

    val availableNutrientLabels: List<String>
        get() = values.filter { it.second != null }.map { it.first }

    fun isValid(): Boolean = listOf(
        fiberGrams to 100.0, sugarsGrams to 100.0, saturatedFatGrams to 100.0,
        sodiumMg to 100000.0, potassiumMg to 100000.0, calciumMg to 100000.0,
        ironMg to 10000.0, magnesiumMg to 100000.0, vitaminCMg to 100000.0,
        vitaminDMicrograms to 10000.0, vitaminB12Micrograms to 10000.0
    ).all { (value, max) -> value == null || (value.isFinite() && value in 0.0..max) }
}

/** Nutritional values are explicitly defined per 100 g or per 100 ml. */
data class FoodProduct(
    val id: String,
    val name: String,
    val caloriesPer100: Double,
    val proteinPer100: Double,
    val fatPer100: Double,
    val carbohydratesPer100: Double,
    /** Optional edible mass of one unit, e.g. one egg or one banana. */
    val unitWeightGrams: Double? = null,
    val barcode: String? = null,
    val nutritionBasis: NutritionBasis = NutritionBasis.GRAMS,
    /** Required only when converting between mass and volume; grams per 1 ml. */
    val densityGramsPerMl: Double? = null,
    val nutrientProfile: FoodNutrientProfile = FoodNutrientProfile(),
    /** Manufacturer brand and retailer tags supplied by the source; null means unknown. */
    val brand: String? = null,
    val stores: String? = null
) {
    /** Reject implausible macro totals at write boundaries without breaking legacy catalogue reads. */
    val hasPlausibleMacroTotal: Boolean
        get() = proteinPer100 + fatPer100 + carbohydratesPer100 <= 105.0

    init {
        require(name.isNotBlank())
        require(caloriesPer100.isFinite() && caloriesPer100 in 0.0..1000.0)
        require(proteinPer100.isFinite() && proteinPer100 in 0.0..100.0)
        require(fatPer100.isFinite() && fatPer100 in 0.0..100.0)
        require(carbohydratesPer100.isFinite() && carbohydratesPer100 in 0.0..100.0)
        require(unitWeightGrams == null || (unitWeightGrams.isFinite() && unitWeightGrams in 0.1..5000.0))
        require(barcode == null || barcode.length in 4..32)
        require(densityGramsPerMl == null || (densityGramsPerMl.isFinite() && densityGramsPerMl in 0.01..20.0))
        require(nutrientProfile.isValid())
        require(nutritionBasis != NutritionBasis.MILLILITERS || unitWeightGrams == null || densityGramsPerMl != null)
    }
}

/** A consumed amount measured in the product's declared nutrition basis (g or ml). */
data class FoodEntry(
    val id: String,
    val product: FoodProduct,
    val amountGrams: Double,
    val meal: MealType
) {
    init {
        require(amountGrams.isFinite() && amountGrams in 0.000001..100000.0)
    }

    private fun scale(valuePer100: Double): Double = valuePer100 * amountGrams / 100.0

    val caloriesKcal: Double get() = scale(product.caloriesPer100)
    val proteinGrams: Double get() = scale(product.proteinPer100)
    val fatGrams: Double get() = scale(product.fatPer100)
    val carbohydratesGrams: Double get() = scale(product.carbohydratesPer100)
}

enum class MealType(val label: String) {
    BREAKFAST("Śniadanie"),
    LUNCH("Obiad"),
    DINNER("Kolacja"),
    SNACK("Przekąska")
}

data class NutritionTotals(
    val caloriesKcal: Double = 0.0,
    val proteinGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val carbohydratesGrams: Double = 0.0
) {
    operator fun plus(entry: FoodEntry) = NutritionTotals(
        caloriesKcal + entry.caloriesKcal,
        proteinGrams + entry.proteinGrams,
        fatGrams + entry.fatGrams,
        carbohydratesGrams + entry.carbohydratesGrams
    )
}

data class NutrientProgress(
    val consumed: Double,
    val target: Double
) {
    val remaining: Double get() = (target - consumed).coerceAtLeast(0.0)
    val consumedPercent: Int
        get() = if (target <= 0.0) 0 else ((consumed / target) * 100).roundToInt().coerceIn(0, 100)
    val remainingPercent: Int
        get() = if (target <= 0.0) 0 else ((remaining / target) * 100).roundToInt().coerceIn(0, 100)
}

/** A reusable named serving size belonging to a saved food product. */
data class SavedFoodPortion(
    val id: String,
    val productId: String,
    val name: String,
    val amountGrams: Double
)


/** Saved reusable meal composition with immutable nutrition snapshots. */
data class SavedMealTemplate(
    val id: String,
    val name: String,
    val meal: MealType,
    val items: List<SavedMealTemplateItem>
) {
    /** Nutrition totals for one saved template, using each product's declared g/ml basis. */
    val nutritionTotals: NutritionTotals
        get() = items.fold(NutritionTotals()) { total, item ->
            val factor = item.amountGrams / 100.0
            NutritionTotals(
                caloriesKcal = total.caloriesKcal + item.product.caloriesPer100 * factor,
                proteinGrams = total.proteinGrams + item.product.proteinPer100 * factor,
                fatGrams = total.fatGrams + item.product.fatPer100 * factor,
                carbohydratesGrams = total.carbohydratesGrams + item.product.carbohydratesPer100 * factor
            )
        }

    /** Scales a template to a requested number of servings; invalid quantities return null. */
    fun nutritionForServings(servings: Double): NutritionTotals? {
        if (!servings.isFinite() || servings !in 0.1..100.0) return null
        val totals = nutritionTotals
        return NutritionTotals(
            totals.caloriesKcal * servings,
            totals.proteinGrams * servings,
            totals.fatGrams * servings,
            totals.carbohydratesGrams * servings
        )
    }
}

data class SavedMealTemplateItem(
    val product: FoodProduct,
    val amountGrams: Double
)


/** Converts piece weights into the product's declared nutrition basis without assuming water density. */
object FoodPortionCalculator {
    /**
     * Converts a user-defined measure (piece, slice, scoop, cup, etc.) into the product's
     * declared nutrition basis. The measure size is explicit; no universal household
     * density or assumed cup/spoon weight is ever applied.
     */
    fun amountForMeasure(
        quantity: Double,
        amountPerMeasure: Double,
        measureBasis: NutritionBasis,
        productBasis: NutritionBasis,
        densityGramsPerMl: Double? = null
    ): Double? {
        if (!quantity.isFinite() || quantity <= 0.0 || quantity > 1000.0) return null
        if (!amountPerMeasure.isFinite() || amountPerMeasure !in 0.01..100000.0) return null
        val enteredAmount = quantity * amountPerMeasure
        if (!enteredAmount.isFinite() || enteredAmount > 100000.0) return null
        return convertAmount(enteredAmount, measureBasis, productBasis, densityGramsPerMl)
    }

    /** Converts a product's configured unit weight (e.g. one egg or one banana) to its nutrition basis. */
    fun amountForProductUnits(product: FoodProduct, quantity: Double): Double? {
        val gramsPerUnit = product.unitWeightGrams ?: return null
        return nutritionAmountForPieces(
            pieces = quantity,
            gramsPerPiece = gramsPerUnit,
            basis = product.nutritionBasis,
            densityGramsPerMl = product.densityGramsPerMl
        )
    }

    /** Calculates macros for a quantity of product-specific units without inventing a default weight. */
    fun nutritionForProductUnits(product: FoodProduct, quantity: Double): NutritionTotals? {
        val amount = amountForProductUnits(product, quantity) ?: return null
        val factor = amount / 100.0
        return NutritionTotals(
            caloriesKcal = product.caloriesPer100 * factor,
            proteinGrams = product.proteinPer100 * factor,
            fatGrams = product.fatPer100 * factor,
            carbohydratesGrams = product.carbohydratesPer100 * factor
        )
    }

    fun gramsForPieces(pieces: Double, gramsPerPiece: Double): Double? {
        if (!pieces.isFinite() || pieces <= 0.0 || pieces > 1000.0) return null
        if (!gramsPerPiece.isFinite() || gramsPerPiece !in 0.1..5000.0) return null
        val grams = pieces * gramsPerPiece
        return grams.takeIf { it.isFinite() && it > 0.0 && it <= 100000.0 }
    }

    fun nutritionAmountForPieces(
        pieces: Double,
        gramsPerPiece: Double,
        basis: NutritionBasis,
        densityGramsPerMl: Double?
    ): Double? {
        return amountForMeasure(
            quantity = pieces,
            amountPerMeasure = gramsPerPiece,
            measureBasis = NutritionBasis.GRAMS,
            productBasis = basis,
            densityGramsPerMl = densityGramsPerMl
        )
    }

    fun convertAmount(amount: Double, from: NutritionBasis, to: NutritionBasis, densityGramsPerMl: Double?): Double? {
        // Keep direct and density-based conversions under the same safety ceiling.
        if (!amount.isFinite() || amount !in 0.000001..100000.0) return null
        if (from == to) return amount
        val density = densityGramsPerMl?.takeIf { it.isFinite() && it in 0.01..20.0 } ?: return null
        val converted = if (from == NutritionBasis.GRAMS) amount / density else amount * density
        return converted.takeIf { it.isFinite() && it in 0.000001..100000.0 }
    }

    /**
     * Calculates macros for an explicitly measured serving (e.g. 1 piece = 65 g,
     * or 150 ml). Cross-basis conversion requires a real density; no water-density
     * assumption is made. The result is expressed in the product's nutrition basis.
     */
    fun nutritionForMeasure(
        product: FoodProduct,
        quantity: Double,
        amountPerMeasure: Double,
        measureBasis: NutritionBasis,
        densityGramsPerMl: Double? = product.densityGramsPerMl
    ): NutritionTotals? {
        val amount = amountForMeasure(
            quantity = quantity,
            amountPerMeasure = amountPerMeasure,
            measureBasis = measureBasis,
            productBasis = product.nutritionBasis,
            densityGramsPerMl = densityGramsPerMl
        ) ?: return null
        val factor = amount / 100.0
        return NutritionTotals(
            caloriesKcal = product.caloriesPer100 * factor,
            proteinGrams = product.proteinPer100 * factor,
            fatGrams = product.fatPer100 * factor,
            carbohydratesGrams = product.carbohydratesPer100 * factor
        )
    }
}
