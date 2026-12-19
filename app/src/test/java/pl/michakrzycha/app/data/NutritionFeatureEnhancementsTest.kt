package pl.michakrzycha.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionFeatureEnhancementsTest {
    private fun product(
        id: String,
        calories: Double = 200.0,
        protein: Double = 20.0,
        fat: Double = 8.0,
        carbs: Double = 15.0,
        basis: NutritionBasis = NutritionBasis.GRAMS,
        density: Double? = null
    ) = FoodProduct(
        id = id,
        name = "Produkt $id",
        caloriesPer100 = calories,
        proteinPer100 = protein,
        fatPer100 = fat,
        carbohydratesPer100 = carbs,
        nutritionBasis = basis,
        densityGramsPerMl = density
    )

    private fun entry(id: String, calories: Double, dateMeal: MealType = MealType.BREAKFAST) =
        FoodEntry(id, product(id, calories = calories), 100.0, dateMeal)

    @Test
    fun historyInsightsCountOnlyRecordedDaysAndTrackStreaks() {
        val first = LocalDate.of(2026, 12, 1)
        val summary = NutritionHistoryCalculator.summarize(
            entriesByDate = mapOf(
                first to listOf(entry("one", 200.0)),
                first.plusDays(1) to listOf(entry("two", 220.0)),
                first.plusDays(3) to listOf(entry("four", 190.0)),
                first.plusDays(4) to listOf(entry("five", 210.0))
            ),
            from = first,
            through = first.plusDays(4),
            goals = DailyGoals(200, 100.0, 70.0, 250.0)
        )

        assertEquals(1, summary.daysWithoutEntries)
        assertEquals(4, summary.daysWithEntries)
        assertEquals(3, summary.daysAtOrAboveCalorieTarget)
        assertEquals(75, summary.calorieGoalHitPercentOfRecordedDays)
        assertEquals(4, summary.daysNearCalorieTarget)
        assertEquals(2, summary.longestLoggingStreak)
        assertEquals(2, summary.endingLoggingStreak)
    }

    @Test
    fun historyRejectsUnboundedRanges() {
        val start = LocalDate.of(2000, 1, 1)
        assertFalse(
            runCatching {
                NutritionHistoryCalculator.summarize(
                    emptyMap(), start, start.plusDays(3660), DailyGoals()
                )
            }.isSuccess
        )
    }

    @Test
    fun bodyWeightStatisticsUseDistinctValidMeasurements() {
        val start = LocalDate.of(2026, 12, 1)
        val entries = listOf(
            BodyWeightEntry("a", start, 80.0),
            BodyWeightEntry("b", start.plusDays(1), 100.0),
            BodyWeightEntry("c", start.plusDays(3), 82.0),
            BodyWeightEntry("d", start.plusDays(7), 84.0),
            BodyWeightEntry("duplicate", start.plusDays(7), 90.0),
            BodyWeightEntry("invalid", start.plusDays(8), Double.NaN)
        )

        assertEquals(4, BodyWeightTrendCalculator.measurementCount(entries, start, start.plusDays(8)))
        assertEquals(83.0, BodyWeightTrendCalculator.median(entries, start, start.plusDays(8))!!, 0.001)
        assertEquals(80.0, BodyWeightTrendCalculator.minimum(entries, start, start.plusDays(8))!!, 0.001)
        assertEquals(100.0, BodyWeightTrendCalculator.maximum(entries, start, start.plusDays(8))!!, 0.001)
        assertEquals(7.0 / 3.0, BodyWeightTrendCalculator.averageIntervalDays(entries, start, start.plusDays(8))!!, 0.001)
    }

    @Test
    fun savedMealTemplateCalculatesAndScalesAllMacros() {
        val chicken = product("chicken", calories = 165.0, protein = 31.0, fat = 3.6, carbs = 0.0)
        val rice = product("rice", calories = 130.0, protein = 2.7, fat = 0.3, carbs = 28.0)
        val template = SavedMealTemplate(
            id = "meal-1",
            name = "Kurczak z ryżem",
            meal = MealType.LUNCH,
            items = listOf(
                SavedMealTemplateItem(chicken, 150.0),
                SavedMealTemplateItem(rice, 200.0)
            )
        )

        assertEquals(507.5, template.nutritionTotals.caloriesKcal, 0.001)
        assertEquals(2.0 * 507.5, template.nutritionForServings(2.0)!!.caloriesKcal, 0.001)
        assertEquals(2.0 * (31.0 * 1.5 + 2.7 * 2.0), template.nutritionForServings(2.0)!!.proteinGrams, 0.001)
        assertNull(template.nutritionForServings(0.0))
        assertNull(template.nutritionForServings(Double.NaN))
    }

    @Test
    fun mealPhotoEstimatorRequiresConsentAndConfirmedMatches() {
        val chicken = product("chicken", calories = 165.0, protein = 31.0, fat = 3.6, carbs = 0.0)
        val ingredient = MealPhotoIngredientGuess(
            id = "ingredient-1",
            name = "Pierś z kurczaka",
            estimatedAmount = 100.0,
            amountBasis = NutritionBasis.GRAMS,
            confidence = 0.9,
            confirmedProductId = chicken.id
        )
        val candidate = MealPhotoDishCandidate("Kurczak", 0.95, listOf(ingredient))
        val deniedOnline = MealPhotoRecognitionResult(
            MealPhotoAnalysisSource.ONLINE, listOf(candidate), externalProcessingConsentGranted = false
        )
        val approvedOnline = deniedOnline.copy(externalProcessingConsentGranted = true)

        assertFalse(deniedOnline.isValid())
        assertTrue(approvedOnline.isValid())
        assertNull(MealPhotoNutritionEstimator.estimate(deniedOnline, 0, listOf(chicken)))

        val estimate = MealPhotoNutritionEstimator.estimate(approvedOnline, 0, listOf(chicken))
        assertNotNull(estimate)
        assertEquals(MealPhotoAnalysisSource.ONLINE, estimate!!.source)
        assertEquals(165.0, estimate.totals.caloriesKcal, 0.001)
        assertEquals(31.0, estimate.totals.proteinGrams, 0.001)
        assertTrue(estimate.isComplete)
        assertEquals(0.93, estimate.confidence, 0.001)
    }

    @Test
    fun photoEstimatorReportsUnmatchedIngredientsInsteadOfGuessing() {
        val guess = MealPhotoIngredientGuess(
            id = "ingredient-2",
            name = "Sos",
            estimatedAmount = 30.0,
            amountBasis = NutritionBasis.GRAMS,
            confidence = 0.8
        )
        val result = MealPhotoRecognitionResult(
            MealPhotoAnalysisSource.ON_DEVICE,
            listOf(MealPhotoDishCandidate("Danie z sosem", 0.9, listOf(guess))),
            externalProcessingConsentGranted = false
        )
        val estimate = MealPhotoNutritionEstimator.estimate(result, 0, emptyList())

        assertNotNull(estimate)
        assertFalse(estimate!!.isComplete)
        assertEquals(listOf("Sos"), estimate.unresolvedIngredientNames)
        assertEquals(0, estimate.matchedIngredientCount)
        assertEquals(0.0, estimate.confidence, 0.001)
    }
}
