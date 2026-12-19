package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodPortionNutritionTest {
    private fun product(
        basis: NutritionBasis = NutritionBasis.GRAMS,
        density: Double? = null
    ) = FoodProduct(
        id = "test-food",
        name = "Produkt testowy",
        caloriesPer100 = 200.0,
        proteinPer100 = 10.0,
        fatPer100 = 5.0,
        carbohydratesPer100 = 30.0,
        nutritionBasis = basis,
        densityGramsPerMl = density
    )

    @Test
    fun gramsPerPieceCalculateOneAndFractionalPieces() {
        val one = FoodPortionCalculator.nutritionForMeasure(
            product(), 1.0, 60.0, NutritionBasis.GRAMS
        )
        val half = FoodPortionCalculator.nutritionForMeasure(
            product(), 0.5, 60.0, NutritionBasis.GRAMS
        )
        assertEquals(120.0, one?.caloriesKcal ?: 0.0, 0.0001)
        assertEquals(6.0, one?.proteinGrams ?: 0.0, 0.0001)
        assertEquals(60.0, half?.carbohydratesGrams ?: 0.0, 0.0001)
    }

    @Test
    fun millilitersAreCalculatedDirectlyForVolumeBasedProduct() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(NutritionBasis.MILLILITERS), 1.0, 150.0,
            NutritionBasis.MILLILITERS
        )
        assertEquals(300.0, totals?.caloriesKcal ?: 0.0, 0.0001)
        assertEquals(15.0, totals?.proteinGrams ?: 0.0, 0.0001)
    }

    @Test
    fun crossBasisConversionUsesExplicitDensity() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(NutritionBasis.GRAMS), 1.0, 100.0,
            NutritionBasis.MILLILITERS, densityGramsPerMl = 1.2
        )
        assertEquals(240.0, totals?.caloriesKcal ?: 0.0, 0.0001)
    }

    @Test
    fun crossBasisConversionWithoutDensityIsRejected() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(NutritionBasis.GRAMS), 1.0, 100.0,
            NutritionBasis.MILLILITERS, densityGramsPerMl = null
        )
        assertNull(totals)
    }

    @Test
    fun productDensityIsUsedWhenNoOverrideIsProvided() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(NutritionBasis.GRAMS, density = 1.25),
            1.0, 100.0, NutritionBasis.MILLILITERS
        )
        assertEquals(250.0, totals?.caloriesKcal ?: 0.0, 0.0001)
    }

    @Test
    fun excessiveQuantityIsRejected() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(), 1001.0, 60.0, NutritionBasis.GRAMS
        )
        assertNull(totals)
    }

    @Test
    fun excessiveMeasureSizeIsRejected() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(), 1.0, 100001.0, NutritionBasis.GRAMS
        )
        assertNull(totals)
    }

    @Test
    fun invalidQuantityIsRejected() {
        val totals = FoodPortionCalculator.nutritionForMeasure(
            product(), Double.NaN, 60.0, NutritionBasis.GRAMS
        )
        assertNull(totals)
    }
}
