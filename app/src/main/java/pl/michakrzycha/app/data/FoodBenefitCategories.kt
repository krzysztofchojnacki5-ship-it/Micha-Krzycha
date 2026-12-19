package pl.michakrzycha.app.data

/**
 * Catalogue categories are based on declared nutrients, not on treating or preventing
 * disease. Thresholds are transparent filters per 100 g / 100 ml, not medical advice.
 */
enum class FoodBenefitCategory(
    val title: String,
    val description: String
) {
    ALL("Wszystkie", "Bez filtrowania według składników odżywczych."),
    DIGESTION("Jelita i trawienie", "Błonnik: co najmniej 6 g/100 g lub 3 g/100 ml."),
    HEART("Serce i ciśnienie", "Potas: co najmniej 300 mg/100 g lub 150 mg/100 ml."),
    BONES("Kości i zęby", "Wapń lub witamina D na poziomie przyjętego progu kategorii."),
    BLOOD("Krew i żelazo", "Żelazo lub witamina B12 na poziomie przyjętego progu kategorii."),
    IMMUNITY("Odporność", "Witamina C lub D na poziomie przyjętego progu kategorii."),
    MUSCLES("Mięśnie i regeneracja", "Produkty z potasem, magnezem lub większą ilością białka.")
}

/**
 * Thresholds are used only for consistent food-catalogue filtering. They are inspired
 * by nutrient reference values, but do not constitute regulated nutrition claims.
 * Missing values never qualify a product.
 */
object FoodBenefitCategories {
    fun matches(product: FoodProduct, category: FoodBenefitCategory): Boolean {
        if (category == FoodBenefitCategory.ALL) return true
        val profile = product.nutrientProfile
        val liquid = product.nutritionBasis == NutritionBasis.MILLILITERS
        val scale = if (liquid) 0.5 else 1.0
        fun reaches(value: Double?, thresholdPer100g: Double): Boolean =
            value != null && value >= thresholdPer100g * scale

        val potassium = reaches(profile.potassiumMg, 300.0)
        return when (category) {
            FoodBenefitCategory.ALL -> true
            FoodBenefitCategory.DIGESTION -> reaches(profile.fiberGrams, 6.0)
            FoodBenefitCategory.HEART -> potassium
            FoodBenefitCategory.BONES ->
                reaches(profile.calciumMg, 120.0) || reaches(profile.vitaminDMicrograms, 0.75)
            FoodBenefitCategory.BLOOD ->
                reaches(profile.ironMg, 2.1) || reaches(profile.vitaminB12Micrograms, 0.375)
            FoodBenefitCategory.IMMUNITY ->
                reaches(profile.vitaminCMg, 12.0) || reaches(profile.vitaminDMicrograms, 0.75)
            FoodBenefitCategory.MUSCLES ->
                potassium || reaches(profile.magnesiumMg, 56.25) || reaches(product.proteinPer100, 12.0)
        }
    }

    fun categoriesFor(product: FoodProduct): List<FoodBenefitCategory> =
        FoodBenefitCategory.values().filter { it != FoodBenefitCategory.ALL && matches(product, it) }

    /** Normalized score for sorting products by the nutrient relevant to a selected category. */
    fun scoreFor(product: FoodProduct, category: FoodBenefitCategory): Double {
        val profile = product.nutrientProfile
        val scale = if (product.nutritionBasis == NutritionBasis.MILLILITERS) 0.5 else 1.0
        fun ratio(value: Double?, threshold: Double): Double = value?.div(threshold * scale) ?: 0.0
        return when (category) {
            FoodBenefitCategory.ALL -> 0.0
            FoodBenefitCategory.DIGESTION -> ratio(profile.fiberGrams, 6.0)
            FoodBenefitCategory.HEART -> ratio(profile.potassiumMg, 300.0)
            FoodBenefitCategory.BONES -> maxOf(ratio(profile.calciumMg, 120.0), ratio(profile.vitaminDMicrograms, 0.75))
            FoodBenefitCategory.BLOOD -> maxOf(ratio(profile.ironMg, 2.1), ratio(profile.vitaminB12Micrograms, 0.375))
            FoodBenefitCategory.IMMUNITY -> maxOf(ratio(profile.vitaminCMg, 12.0), ratio(profile.vitaminDMicrograms, 0.75))
            FoodBenefitCategory.MUSCLES -> maxOf(ratio(profile.potassiumMg, 300.0), ratio(profile.magnesiumMg, 56.25), ratio(product.proteinPer100, 12.0))
        }
    }

    /** Returns the measured nutrient values that caused a product to match the selected filter. */
    fun evidenceFor(product: FoodProduct, category: FoodBenefitCategory): List<String> {
        if (category == FoodBenefitCategory.ALL || !matches(product, category)) return emptyList()
        val profile = product.nutrientProfile
        val liquid = product.nutritionBasis == NutritionBasis.MILLILITERS
        val scale = if (liquid) 0.5 else 1.0
        val basis = if (liquid) "100 ml" else "100 g"
        fun amount(label: String, value: Double?, threshold: Double, unit: String): String? =
            if (value != null && value >= threshold * scale)
                "$label: ${String.format(java.util.Locale("pl", "PL"), "%.2f", value)} $unit / $basis"
            else null

        return when (category) {
            FoodBenefitCategory.ALL -> emptyList()
            FoodBenefitCategory.DIGESTION -> listOfNotNull(amount("Błonnik", profile.fiberGrams, 6.0, "g"))
            FoodBenefitCategory.HEART -> listOfNotNull(amount("Potas", profile.potassiumMg, 300.0, "mg"))
            FoodBenefitCategory.BONES -> listOfNotNull(
                amount("Wapń", profile.calciumMg, 120.0, "mg"),
                amount("Witamina D", profile.vitaminDMicrograms, 0.75, "µg")
            )
            FoodBenefitCategory.BLOOD -> listOfNotNull(
                amount("Żelazo", profile.ironMg, 2.1, "mg"),
                amount("Witamina B12", profile.vitaminB12Micrograms, 0.375, "µg")
            )
            FoodBenefitCategory.IMMUNITY -> listOfNotNull(
                amount("Witamina C", profile.vitaminCMg, 12.0, "mg"),
                amount("Witamina D", profile.vitaminDMicrograms, 0.75, "µg")
            )
            FoodBenefitCategory.MUSCLES -> listOfNotNull(
                amount("Potas", profile.potassiumMg, 300.0, "mg"),
                amount("Magnez", profile.magnesiumMg, 56.25, "mg"),
                amount("Białko", product.proteinPer100, 12.0, "g")
            )
        }
    }
}
