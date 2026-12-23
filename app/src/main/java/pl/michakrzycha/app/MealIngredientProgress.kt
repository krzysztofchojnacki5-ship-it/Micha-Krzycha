package pl.michakrzycha.app

/**
 * Small, allocation-light progress helper for guided meal assembly.
 * Ingredient names are compared exactly because template names are stable identifiers.
 */
object MealIngredientProgress {
    data class Summary(
        val total: Int,
        val completed: Int,
        val skipped: Int,
        val remaining: Int
    ) {
        val fraction: Float
            get() = if (total == 0) 1f else completed.toFloat() / total.toFloat()
    }

    fun next(
        ingredientNames: List<String>,
        completed: Set<String>,
        skipped: Set<String>
    ): String? = ingredientNames.firstOrNull { it !in completed && it !in skipped }

    fun summarize(
        ingredientNames: List<String>,
        completed: Set<String>,
        skipped: Set<String>
    ): Summary {
        val uniqueNames = ingredientNames.distinct()
        val completedCount = uniqueNames.count { it in completed }
        val skippedCount = uniqueNames.count { it !in completed && it in skipped }
        return Summary(
            total = uniqueNames.size,
            completed = completedCount,
            skipped = skippedCount,
            remaining = uniqueNames.size - completedCount - skippedCount
        )
    }
}
