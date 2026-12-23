package pl.michakrzycha.app.data

/**
 * Ranks quick meal templates from actual diary history. A template earns points
 * when distinct ingredients were logged together in the same meal on a day.
 * This avoids treating one repeatedly logged ingredient (e.g. butter) as a
 * complete match for a whole dish.
 */
object PopularMealTemplateRanker {
    const val HISTORY_WINDOW_DAYS = 30
    private val excludedTemplateIds = setOf("oatmeal_banana_skyr", "quark_banana_bowl")

    fun rank(
        templates: List<MealSuggestionTemplate>,
        journalByDate: Map<String, List<FoodEntry>>,
        limit: Int = 9
    ): List<MealSuggestionTemplate> {
        val candidates = templates.filterNot { it.id in excludedTemplateIds }
        if (candidates.isEmpty()) return emptyList()
        val scores = candidates.associate { it.id to 0.0 }.toMutableMap()

        journalByDate.values.forEach { dayEntries ->
            dayEntries.groupBy { it.meal }.values.forEach { mealEntries ->
                candidates.forEach { template ->
                    val matchedIngredients = template.ingredients.count { ingredient ->
                        mealEntries.any { entry ->
                            MealIngredientSuggestionEngine.matchesIngredientProduct(
                                ingredient.ingredientName,
                                entry.product.name
                            )
                        }
                    }
                    if (matchedIngredients >= 2) {
                        // Prefer repeatable multi-ingredient matches; avoid single-item bias.
                        scores[template.id] = (scores[template.id] ?: 0.0) +
                            matchedIngredients.toDouble() * matchedIngredients
                    }
                }
            }
        }

        val ranked = candidates.sortedWith(
            compareByDescending<MealSuggestionTemplate> { scores[it.id] ?: 0.0 }
                .thenBy { candidates.indexOf(it) }
        )
        return ranked.take(limit.coerceIn(1, candidates.size))
    }
}
