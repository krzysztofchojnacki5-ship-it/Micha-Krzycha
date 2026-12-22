package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DailyMineralCalculatorTest {
    @Test
    fun scalesPotassiumAndSodiumAndConvertsSodiumToSalt() {
        val product = FoodProduct(
            id = "potato", name = "Ziemniaki", caloriesPer100 = 80.0,
            proteinPer100 = 2.0, fatPer100 = 0.1, carbohydratesPer100 = 17.0,
            nutrientProfile = FoodNutrientProfile(potassiumMg = 400.0, sodiumMg = 10.0)
        )
        val result = DailyMineralCalculator.calculate(
            listOf(FoodEntry("entry", product, 200.0, MealType.LUNCH))
        )
        assertEquals(800.0, result.potassiumMg!!, 0.001)
        assertEquals(20.0, result.sodiumMg!!, 0.001)
        assertEquals(0.05, result.saltEquivalentGrams!!, 0.001)
        assertEquals(40.0, result.potassiumToSodiumMassRatio!!, 0.001)
        val expectedMolarRatio = (20.0 / 22.989769) / (800.0 / 39.0983)
        assertEquals(expectedMolarRatio, result.sodiumToPotassiumMolarRatio!!, 0.000001)
    }

    @Test
    fun missingMineralsRemainUnknownRatherThanZero() {
        val product = FoodProduct("unknown", "Produkt bez danych", 100.0, 1.0, 1.0, 1.0)
        val result = DailyMineralCalculator.calculate(
            listOf(FoodEntry("entry", product, 100.0, MealType.SNACK))
        )
        assertNull(result.potassiumMg)
        assertNull(result.sodiumMg)
        assertNull(result.saltEquivalentGrams)
        assertNull(result.potassiumToSodiumMassRatio)
        assertNull(result.sodiumToPotassiumMolarRatio)
        assertEquals(0, result.potassiumCoveragePercent)
        assertEquals(0, result.sodiumCoveragePercent)
    }
}
