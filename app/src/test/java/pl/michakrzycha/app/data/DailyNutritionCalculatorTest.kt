package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyNutritionCalculatorTest {
    @Test
    fun scalesFoodEntryAndCalculatesDailyTotals() {
        val product = FoodProduct("test-oats", "Płatki", 200.0, 20.0, 10.0, 30.0)
        val entry = FoodEntry("entry-1", product, 150.0, MealType.BREAKFAST)

        val summary = DailyNutritionCalculator.calculate(
            listOf(entry),
            DailyGoals(250, 25.0, 10.0, 40.0)
        )

        assertEquals(300.0, summary.totals.caloriesKcal, 0.001)
        assertEquals(30.0, summary.totals.proteinGrams, 0.001)
        assertEquals(15.0, summary.totals.fatGrams, 0.001)
        assertEquals(45.0, summary.totals.carbohydratesGrams, 0.001)
        assertEquals(50.0, summary.calories.excess, 0.001)
        assertEquals(120, summary.calories.consumedPercent)
        assertTrue(summary.calories.isOverTarget)
    }

    @Test
    fun emptyDayHasZeroTotalsAndFullRemainingTargets() {
        val summary = DailyNutritionCalculator.calculate(emptyList(), DailyGoals(2000, 120.0, 70.0, 250.0))

        assertEquals(0.0, summary.totals.caloriesKcal, 0.001)
        assertEquals(2000.0, summary.calories.remaining, 0.001)
        assertEquals(100, summary.calories.remainingPercent)
        assertEquals(0, summary.calories.consumedPercent)
    }
    @Test
    fun roundsDailyPercentagesInsteadOfAlwaysTruncatingThem() {
        val summary = DailyNutritionCalculator.calculate(
            listOf(FoodEntry("almost", FoodProduct("almost", "Produkt", 1999.0, 0.0, 0.0, 0.0), 100.0, MealType.BREAKFAST)),
            DailyGoals(2000, 100.0, 100.0, 100.0)
        )

        assertEquals(100, summary.calories.consumedPercent)
        assertEquals(0, summary.calories.remainingPercent)
    }

    @Test
    fun mealBreakdownKeepsAllSlotsAndUsesGroupedTotals() {
        val breakfast = FoodEntry(
            "breakfast", FoodProduct("b", "Śniadanie", 200.0, 10.0, 5.0, 20.0),
            100.0, MealType.BREAKFAST
        )
        val lunch = FoodEntry(
            "lunch", FoodProduct("l", "Obiad", 300.0, 20.0, 10.0, 30.0),
            100.0, MealType.LUNCH
        )

        val breakdown = DailyNutritionCalculator.breakdownByMeal(listOf(breakfast, lunch))

        assertEquals(MealType.values().toList(), breakdown.map { it.meal })
        assertEquals(200.0, breakdown.first { it.meal == MealType.BREAKFAST }.totals.caloriesKcal, 0.001)
        assertEquals(300.0, breakdown.first { it.meal == MealType.LUNCH }.totals.caloriesKcal, 0.001)
        assertEquals(0.0, breakdown.first { it.meal == MealType.DINNER }.totals.caloriesKcal, 0.001)
    }

    @Test
    fun roundsMacroProgressAndNutrientCoverageForDisplay() {
        val progress = NutrientProgress(consumed = 1999.0, target = 2000.0)
        val profile = FoodNutrientProfile(
            fiberGrams = 1.0,
            sugarsGrams = 2.0,
            saturatedFatGrams = 3.0,
            sodiumMg = 4.0,
            potassiumMg = 5.0,
            calciumMg = 6.0
        )

        assertEquals(100, progress.consumedPercent)
        assertEquals(0, progress.remainingPercent)
        assertEquals(55, profile.nutrientCoveragePercent)
    }

}
