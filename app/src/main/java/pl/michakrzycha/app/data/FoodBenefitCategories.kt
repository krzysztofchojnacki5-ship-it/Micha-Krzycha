package pl.michakrzycha.app.data

/**
 * Search categories describe nutrient content, not treatment or prevention of disease.
 * Thresholds are transparent catalogue filters per 100 g / 100 ml, not medical advice.
 */
enum class FoodBenefitCategory(
    val title: String,
    val description: String
) {
    ALL("Wszystkie", "Bez filtrowania według mikroskładników."),
    FIBER("Błonnik i trawienie", "Produkty z co najmniej 6 g błonnika na 100 g."),
    POTASSIUM("Potas", "Produkty dostarczające istotną ilość potasu."),
    BONES("Wapń i witamina D", "Produkty z wapniem lub witaminą D."),
    IRON("Żelazo i B12", "Produkty z żelazem lub witaminą B12."),
    IMMUNITY("Witaminy C i D", "Produkty zawierające witaminę C lub D."),
    MAGNESIUM("Magnez", "Produkty dostarczające istotną ilość magnezu."),
    PROTEIN("Białko", "Produkty z co najmniej 12 g białka na 100 g.")
}

/**
 * The thresholds below are used only to make catalogue filters reproducible.
 * They are not a diagnosis, therapeutic recommendation, or claim that a food
 * treats a condition. Missing nutrient values never qualify a product.
 */
object FoodBenefitCategories {
    fun matches(product: FoodProduct, category: FoodBenefitCategory): Boolean {
        if (category == FoodBenefitCategory.ALL) return true
        val profile = product.nutrientProfile
        val liquid = product.nutritionBasis == NutritionBasis.MILLILITERS
        val scale = if (liquid) 0.5 else 1.0
        fun reaches(value: Double?, thresholdPer100g: Double): Boolean =
            value != null && value >= thresholdPer100g * scale

        return when (category) {
            FoodBenefitCategory.ALL -> true
            FoodBenefitCategory.FIBER -> reaches(profile.fiberGrams, 6.0)
            FoodBenefitCategory.POTASSIUM -> reaches(profile.potassiumMg, 300.0)
            FoodBenefitCategory.BONES ->
                reaches(profile.calciumMg, 120.0) || reaches(profile.vitaminDMicrograms, 0.75)
            FoodBenefitCategory.IRON ->
                reaches(profile.ironMg, 2.1) || reaches(profile.vitaminB12Micrograms, 0.375)
            FoodBenefitCategory.IMMUNITY ->
                reaches(profile.vitaminCMg, 12.0) || reaches(profile.vitaminDMicrograms, 0.75)
            FoodBenefitCategory.MAGNESIUM -> reaches(profile.magnesiumMg, 56.25)
            FoodBenefitCategory.PROTEIN -> reaches(product.proteinPer100, 12.0)
        }
    }

    fun categoriesFor(product: FoodProduct): List<FoodBenefitCategory> =
        FoodBenefitCategory.values().filter { it != FoodBenefitCategory.ALL && matches(product, it) }
}
