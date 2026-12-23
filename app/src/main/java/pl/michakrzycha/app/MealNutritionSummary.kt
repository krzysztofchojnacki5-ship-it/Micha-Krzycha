package pl.michakrzycha.app

/**
 * Calculates whole-recipe and per-serving nutrition without changing diary entries.
 * Serving count is clamped only by callers' UI; this boundary still validates it.
 */
object MealNutritionSummary {
    data class Result(
        val servings: Int,
        val totalCalories: Double,
        val totalProtein: Double,
        val totalFat: Double,
        val totalCarbohydrates: Double,
        val caloriesPerServing: Double,
        val proteinPerServing: Double,
        val fatPerServing: Double,
        val carbohydratesPerServing: Double
    )

    fun calculate(
        calories: Double,
        protein: Double,
        fat: Double,
        carbohydrates: Double,
        servings: Int
    ): Result? {
        if (servings !in 1..20) return null
        val values = listOf(calories, protein, fat, carbohydrates)
        if (values.any { !it.isFinite() || it < 0.0 }) return null
        val divisor = servings.toDouble()
        return Result(
            servings = servings,
            totalCalories = calories,
            totalProtein = protein,
            totalFat = fat,
            totalCarbohydrates = carbohydrates,
            caloriesPerServing = calories / divisor,
            proteinPerServing = protein / divisor,
            fatPerServing = fat / divisor,
            carbohydratesPerServing = carbohydrates / divisor
        )
    }
}
