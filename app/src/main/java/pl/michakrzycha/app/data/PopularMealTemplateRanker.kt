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
        val scores = candidates.associate { it.id to 0 }.toMutableMap()
        // Collapse repeated diary rows before matching. A user may log the same
        // ingredient several times in one meal; it should not multiply the work
        // or make a template look more popular than it is.
        val mealProductNames = journalByDate.values.flatMap { dayEntries ->
            dayEntries.groupBy { it.meal }.values.map { mealEntries ->
                mealEntries.asSequence()
                    .map { it.product.name }
                    .distinct()
                    .toList()
            }
        }

        mealProductNames.forEach { productNames ->
            candidates.forEach { template ->
                val matchedIngredients = template.ingredients.count { ingredient ->
                    productNames.any { productName ->
                        MealIngredientSuggestionEngine.matchesIngredientProduct(
                            ingredient.ingredientName,
                            productName
                        )
                    }
                }
                if (matchedIngredients >= 2) {
                    scores[template.id] = (scores[template.id] ?: 0) +
                        matchedIngredients * matchedIngredients
                }
            }
        }

        val ranked = candidates.withIndex().sortedWith(
            compareByDescending<IndexedValue<MealSuggestionTemplate>> { scores[it.value.id] ?: 0 }
                .thenBy { it.index }
        ).map { it.value }
        return ranked.take(limit.coerceIn(1, candidates.size))
    }
}
