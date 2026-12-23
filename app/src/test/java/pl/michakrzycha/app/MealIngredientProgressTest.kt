package pl.michakrzycha.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealIngredientProgressTest {
    @Test fun nextReturnsFirstUnresolvedIngredientInTemplateOrder() {
        assertEquals("Masło", MealIngredientProgress.next(
            listOf("Chleb", "Masło", "Ser"), setOf("Chleb"), emptySet()
        ))
    }

    @Test fun nextSkipsCompletedAndSkippedIngredients() {
        assertEquals("Ser", MealIngredientProgress.next(
            listOf("Chleb", "Masło", "Ser"), setOf("Chleb"), setOf("Masło")
        ))
    }

    @Test fun nextReturnsNullWhenNothingRemains() {
        assertNull(MealIngredientProgress.next(
            listOf("Chleb", "Masło"), setOf("Chleb"), setOf("Masło")
        ))
    }

    @Test fun summaryCountsUniqueIngredientsOnly() {
        assertEquals(
            MealIngredientProgress.Summary(3, 1, 1, 1),
            MealIngredientProgress.summarize(
                listOf("Chleb", "Masło", "Masło", "Ser"),
                setOf("Chleb"), setOf("Masło")
            )
        )
    }

    @Test fun completedTakesPrecedenceOverSkipped() {
        assertEquals(
            MealIngredientProgress.Summary(2, 1, 0, 1),
            MealIngredientProgress.summarize(
                listOf("Chleb", "Masło"), setOf("Chleb"), setOf("Chleb")
            )
        )
    }

    @Test fun emptyTemplateHasNoRemainingIngredients() {
        assertEquals(
            MealIngredientProgress.Summary(0, 0, 0, 0),
            MealIngredientProgress.summarize(emptyList(), emptySet(), emptySet())
        )
    }

    @Test fun progressFractionIsSafeForEmptyTemplate() {
        assertEquals(1f, MealIngredientProgress.summarize(emptyList(), emptySet(), emptySet()).fraction)
    }

    @Test fun progressFractionReflectsCompletedIngredients() {
        assertEquals(0.5f, MealIngredientProgress.summarize(
            listOf("A", "B"), setOf("A"), emptySet()
        ).fraction)
    }

    @Test fun nextPreservesTemplateOrderRatherThanSetOrder() {
        assertEquals("Pierwszy", MealIngredientProgress.next(
            listOf("Pierwszy", "Drugi"), emptySet(), emptySet()
        ))
    }
}
