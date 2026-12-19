package pl.michakrzycha.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionHistoryCalculatorTest {
    private fun entry(id: String, calories: Double) = FoodEntry(
        id = id,
        product = FoodProduct("food-$id", "Produkt $id", calories, 10.0, 5.0, 20.0),
        amountGrams = 100.0,
        meal = MealType.LUNCH
    )

    @Test
    fun includesDaysWithoutEntriesInAverageAndTotals() {
        val first = LocalDate.of(2026, 12, 1)
        val third = first.plusDays(2)
        val summary = NutritionHistoryCalculator.summarize(
            entriesByDate = mapOf(first to listOf(entry("one", 300.0)), third to listOf(entry("three", 100.0))),
            from = first,
            through = third,
            goals = DailyGoals(200, 100.0, 70.0, 250.0)
        )

        assertEquals(3, summary.points.size)
        assertEquals(400.0, summary.total.caloriesKcal, 0.001)
        assertEquals(400.0 / 3.0, summary.average.caloriesKcal, 0.001)
        assertEquals(2, summary.daysWithEntries)
        assertEquals(1, summary.daysAtOrAboveCalorieTarget)
        assertNotNull(summary.bestCalorieDay)
        assertEquals(first, summary.bestCalorieDay?.date)
    }

    @Test
    fun emptyRangeHasZeroAverageAndNoBestDay() {
        val date = LocalDate.of(2026, 12, 1)
        val summary = NutritionHistoryCalculator.summarize(
            emptyMap(), date, date, DailyGoals()
        )

        assertEquals(0.0, summary.total.caloriesKcal, 0.001)
        assertEquals(0.0, summary.average.caloriesKcal, 0.001)
        assertEquals(0, summary.daysWithEntries)
        assertNull(summary.bestCalorieDay)
    }
}
