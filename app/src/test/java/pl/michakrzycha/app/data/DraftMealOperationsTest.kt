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
}
