package pl.michakrzycha.app

import org.junit.Assert.*
import org.junit.Test

class MealNutritionSummaryTest {
    @Test fun dividesWholeRecipeCaloriesByServings() {
        assertEquals(250.0, MealNutritionSummary.calculate(500.0, 20.0, 10.0, 60.0, 2)!!.caloriesPerServing, 0.0001)
    }

    @Test fun dividesAllMacrosByServings() {
        val result = MealNutritionSummary.calculate(600.0, 40.0, 20.0, 80.0, 2)!!
        assertEquals(20.0, result.proteinPerServing, 0.0001)
        assertEquals(10.0, result.fatPerServing, 0.0001)
        assertEquals(40.0, result.carbohydratesPerServing, 0.0001)
    }

    @Test fun preservesWholeRecipeTotals() {
        val result = MealNutritionSummary.calculate(700.0, 50.0, 30.0, 90.0, 3)!!
        assertEquals(700.0, result.totalCalories, 0.0001)
        assertEquals(50.0, result.totalProtein, 0.0001)
    }

    @Test fun oneServingMatchesWholeRecipe() {
        val result = MealNutritionSummary.calculate(321.5, 12.5, 8.5, 44.5, 1)!!
        assertEquals(result.totalCalories, result.caloriesPerServing, 0.0001)
        assertEquals(result.totalCarbohydrates, result.carbohydratesPerServing, 0.0001)
    }

    @Test fun rejectsZeroServings() {
        assertNull(MealNutritionSummary.calculate(100.0, 1.0, 1.0, 1.0, 0))
    }

    @Test fun rejectsMoreThanTwentyServings() {
        assertNull(MealNutritionSummary.calculate(100.0, 1.0, 1.0, 1.0, 21))
    }

    @Test fun rejectsNonFiniteNutrition() {
        assertNull(MealNutritionSummary.calculate(Double.NaN, 1.0, 1.0, 1.0, 1))
        assertNull(MealNutritionSummary.calculate(100.0, Double.POSITIVE_INFINITY, 1.0, 1.0, 1))
    }

    @Test fun rejectsNegativeNutrition() {
        assertNull(MealNutritionSummary.calculate(100.0, -1.0, 1.0, 1.0, 1))
    }

    @Test fun acceptsZeroMacrosAndFractionalValues() {
        val result = MealNutritionSummary.calculate(0.0, 0.0, 0.0, 12.5, 2)!!
        assertEquals(0.0, result.caloriesPerServing, 0.0001)
        assertEquals(6.25, result.carbohydratesPerServing, 0.0001)
    }
}
