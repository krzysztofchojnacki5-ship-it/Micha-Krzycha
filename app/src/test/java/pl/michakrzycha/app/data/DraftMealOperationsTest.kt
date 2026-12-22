package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DraftMealOperationsTest {
    private val product = FoodProduct(
        id = "chicken", name = "Pierś z kurczaka", caloriesPer100 = 110.0,
        proteinPer100 = 23.0, fatPer100 = 1.5, carbohydratesPer100 = 0.0
    )
    private fun entry(id: String, amount: Double) = FoodEntry(id, product, amount, MealType.LUNCH)

    @Test
    fun repeatedProductAdditionMergesIntoOneEditableLine() {
        val first = entry("first", 150.0)
        val result = DraftMealOperations.add(listOf(first), entry("second", 100.0))
        assertEquals(1, result.size)
        assertEquals(250.0, result.single().amountGrams, 0.0001)
        assertEquals("first", result.single().id)
    }

    @Test
    fun differentProductsOrMealsRemainSeparate() {
        val first = entry("first", 150.0)
        val otherMeal = first.copy(id = "dinner", meal = MealType.DINNER)
        assertEquals(2, DraftMealOperations.add(listOf(first), otherMeal).size)
    }

    @Test
    fun quickAdjustmentRejectsZeroAndUpperLimitOverflow() {
        val first = entry("first", 10.0)
        assertEquals(10.0, DraftMealOperations.adjust(listOf(first), "first", -10.0).single().amountGrams, 0.0001)
        assertEquals(100000.0, DraftMealOperations.adjust(listOf(entry("max", 99990.0)), "max", 10.0).single().amountGrams, 0.0001)
        assertEquals(99990.0, DraftMealOperations.adjust(listOf(entry("max", 99990.0)), "max", 20.0).single().amountGrams, 0.0001)
    }

    @Test
    fun replaceAndRemoveOnlyAffectRequestedLine() {
        val first = entry("first", 100.0)
        val second = entry("second", 200.0)
        val replaced = DraftMealOperations.replaceAmount(listOf(first, second), "second", 350.0)
        assertEquals(100.0, replaced[0].amountGrams, 0.0001)
        assertEquals(350.0, replaced[1].amountGrams, 0.0001)
        assertEquals(listOf("first"), DraftMealOperations.remove(replaced, "second").map { it.id })
        assertNotEquals(listOf(first, second), replaced)
    }
    @Test
    fun invalidOrDuplicateIncomingRowsAreNotAdded() {
        val first = entry("first", 100.0)
        assertEquals(listOf(first), DraftMealOperations.add(listOf(first), entry("first", 50.0)))
        assertEquals(listOf(first), DraftMealOperations.add(listOf(first), entry("invalid", 0.0)))
        assertEquals(listOf(first), DraftMealOperations.add(listOf(first), entry("", 50.0)))
    }

    @Test
    fun saveValidationRejectsEmptyInvalidAndDuplicateDrafts() {
        assertEquals(
            "Dodaj przynajmniej jeden składnik przed zapisaniem dania.",
            DraftMealOperations.validationError(emptyList())
        )
        assertEquals(null, DraftMealOperations.validationError(listOf(entry("valid", 120.0))))
        assertEquals(
            "Każdy składnik musi mieć ilość większą od zera i nie większą niż 100 000 g/ml.",
            DraftMealOperations.validationError(listOf(entry("bad", 0.0)))
        )
        val duplicateId = entry("same", 100.0)
        assertEquals(
            "Wykryto powtórzony identyfikator składnika. Usuń i dodaj pozycję ponownie.",
            DraftMealOperations.validationError(listOf(duplicateId, duplicateId.copy(amountGrams = 150.0)))
        )
    }

    @Test
    fun fineAdjustmentsAllowFiveGramChanges() {
        val first = entry("first", 20.0)
        assertEquals(15.0, DraftMealOperations.adjust(listOf(first), "first", -5.0).single().amountGrams, 0.0001)
        assertEquals(25.0, DraftMealOperations.adjust(listOf(first), "first", 5.0).single().amountGrams, 0.0001)
    }


    @Test
    fun mergeThatWouldExceedMaximumAmountIsRejectedWithoutCreatingDuplicateLine() {
        val existing = entry("first", 99990.0)
        val result = DraftMealOperations.add(listOf(existing), entry("second", 20.0))
        assertEquals(1, result.size)
        assertEquals(99990.0, result.single().amountGrams, 0.0001)
    }

    @Test
    fun validationRejectsNonFiniteAggregateNutritionTotals() {
        val extremeProduct = product.copy(caloriesPer100 = Double.MAX_VALUE)
        val first = FoodEntry("first", extremeProduct, 100.0, MealType.LUNCH)
        val second = FoodEntry("second", extremeProduct, 100.0, MealType.DINNER)
        assertEquals(
            "Suma wartości odżywczych przekracza bezpieczny zakres. Zmniejsz ilości składników.",
            DraftMealOperations.validationError(listOf(first, second))
        )
    }
}
