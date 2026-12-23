package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealQuantityAdjustmentPolicyTest {
    private fun product(name: String, basis: NutritionBasis = NutritionBasis.GRAMS) = FoodProduct(
        id = name, name = name, caloriesPer100 = 100.0,
        proteinPer100 = 5.0, fatPer100 = 3.0, carbohydratesPer100 = 10.0,
        nutritionBasis = basis
    )

    @Test fun ordinaryFoodsUsePracticalFiveTenTwentyFiveGramSteps() {
        assertEquals(listOf(5.0, 10.0, 25.0), MealQuantityAdjustmentPolicy.steps(product("Pierś z kurczaka")))
    }

    @Test fun liquidsUseMilliliterSteps() {
        assertEquals(listOf(10.0, 25.0, 50.0), MealQuantityAdjustmentPolicy.steps(product("Woda", NutritionBasis.MILLILITERS)))
    }

    @Test fun fatsUseFineOneGramAdjustments() {
        assertEquals(listOf(1.0, 5.0, 10.0), MealQuantityAdjustmentPolicy.steps(product("Masło")))
    }

    @Test fun decimalCommaIsAcceptedAndOutputIsNormalized() {
        assertEquals("12.5", MealQuantityAdjustmentPolicy.adjust("10,5", 2.0))
    }

    @Test fun wholeAmountsHaveNoUnnecessaryDecimalPart() {
        assertEquals("15", MealQuantityAdjustmentPolicy.adjust("10", 5.0))
    }

    @Test fun adjustmentCannotReachZeroOrNegativeValues() {
        assertNull(MealQuantityAdjustmentPolicy.adjust("5", -5.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("5", -10.0))
    }

    @Test fun adjustmentCannotExceedMaximum() {
        assertNull(MealQuantityAdjustmentPolicy.adjust("99999", 5.0))
    }

    @Test fun malformedAndNonFiniteAmountsAreRejected() {
        assertNull(MealQuantityAdjustmentPolicy.adjust("", 1.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("abc", 1.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("NaN", 1.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("10", Double.POSITIVE_INFINITY))
    }

    @Test fun invalidStartingQuantityIsNotSilentlyReplaced() {
        assertNull(MealQuantityAdjustmentPolicy.adjust("0", 5.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("-2", 5.0))
        assertNull(MealQuantityAdjustmentPolicy.adjust("100001", 1.0))
    }
}
