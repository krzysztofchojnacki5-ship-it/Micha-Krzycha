package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PopularMealTemplateRankerTest {
    @Test
    fun excludesTheTwoRemovedTemplatesEvenWhenTheyExistInLegacyCatalogue() {
        val ranked = PopularMealTemplateRanker.rank(
            MealIngredientSuggestionEngine.templates,
            emptyMap(),
            limit = 30
        )
        assertFalse(ranked.any { it.id == "oatmeal_banana_skyr" })
        assertFalse(ranked.any { it.id == "quark_banana_bowl" })
    }

    @Test
    fun keepsCuratedFallbackOrderWhenThereIsNoDiaryHistory() {
        val ranked = PopularMealTemplateRanker.rank(
            MealIngredientSuggestionEngine.quickAccessTemplates,
            emptyMap(),
            limit = 9
        )
        assertEquals(
            listOf(
                "sandwich",
                "cheese_toast",
                "roll_with_cheese_ham_and_vegetables",
                "breaded_chicken_butter",
                "chicken_butter_spices",
                "potatoes_with_chicken",
                "potatoes_with_pork",
                "rice_with_chicken",
                "pasta_with_chicken",
                "scrambled_eggs_butter"
            ),
            ranked.map { it.id }
        )
    }

    @Test
    fun diaryMealWithSeveralMatchingIngredientsRaisesThatTemplate() {
        val catalog = FoodCatalogSeeder.starterProducts
        val bread = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Chleb", it.name) }
        val butter = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Masło", it.name) }
        val ham = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Szynka", it.name) }
        val journal = mapOf(
            "2026-12-20" to listOf(
                FoodEntry("bread", bread, 70.0, MealType.BREAKFAST),
                FoodEntry("butter", butter, 5.0, MealType.BREAKFAST),
                FoodEntry("ham", ham, 20.0, MealType.BREAKFAST)
            )
        )

        val ranked = PopularMealTemplateRanker.rank(
            MealIngredientSuggestionEngine.quickAccessTemplates,
            journal,
            limit = 9
        )

        assertEquals("sandwich", ranked.first().id)
    }

    @Test
    fun repeatedSameProductRowsDoNotChangePopularityRanking() {
        val catalog = FoodCatalogSeeder.starterProducts
        val bread = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Chleb", it.name) }
        val butter = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Masło", it.name) }
        val ham = catalog.first { MealIngredientSuggestionEngine.matchesIngredientProduct("Szynka", it.name) }
        val oneOfEach = listOf(
            FoodEntry("bread-a", bread, 35.0, MealType.BREAKFAST),
            FoodEntry("butter-a", butter, 5.0, MealType.BREAKFAST),
            FoodEntry("ham-a", ham, 20.0, MealType.BREAKFAST)
        )
        val duplicated = oneOfEach + FoodEntry("bread-b", bread, 35.0, MealType.BREAKFAST)
        val base = PopularMealTemplateRanker.rank(
            MealIngredientSuggestionEngine.quickAccessTemplates,
            mapOf("2026-12-20" to oneOfEach)
        ).map { it.id }
        val repeated = PopularMealTemplateRanker.rank(
            MealIngredientSuggestionEngine.quickAccessTemplates,
            mapOf("2026-12-20" to duplicated)
        ).map { it.id }

        assertEquals(base, repeated)
    }

    @Test
    fun providesMoreThanNineCandidatesSoHistoryCanPersonalizeTheVisibleList() {
        assertEquals(13, MealIngredientSuggestionEngine.quickAccessTemplates.size)
    }
}
