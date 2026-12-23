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
                "breaded_chicken_butter",
                "chicken_butter_spices",
                "potatoes_with_chicken",
                "potatoes_with_pork",
                "rice_with_chicken",
                "pasta_with_chicken",
                "scrambled_eggs_butter",
                "roll_with_cheese_ham_and_vegetables"
            ),
            ranked.map { it.id }
        )
    }

    @Test
    fun providesMoreThanNineCandidatesSoHistoryCanPersonalizeTheVisibleList() {
        assertEquals(12, MealIngredientSuggestionEngine.quickAccessTemplates.size)
    }
}
