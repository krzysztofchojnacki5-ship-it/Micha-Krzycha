package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodPortionCalculatorTest {
    @Test
    fun convertsWholePiecesToGrams() {
        assertEquals(110.0, FoodPortionCalculator.gramsForPieces(2.0, 55.0)!!, 0.0001)
    }

    @Test
    fun supportsFractionalPiecesAndServingMass() {
        assertEquals(60.0, FoodPortionCalculator.gramsForPieces(0.5, 120.0)!!, 0.0001)
    }

    @Test
    fun usesConfiguredProductUnitWeightForPieceAndFractionalPieceEntries() {
        val banana = FoodProduct("banana", "Banan", 89.0, 1.1, 0.3, 22.8, unitWeightGrams = 120.0)
        assertEquals(120.0, FoodPortionCalculator.amountForProductUnits(banana, 1.0)!!, 0.0001)
        assertEquals(60.0, FoodPortionCalculator.amountForProductUnits(banana, 0.5)!!, 0.0001)
        val nutrition = FoodPortionCalculator.nutritionForProductUnits(banana, 0.5)!!
        assertEquals(53.4, nutrition.caloriesKcal, 0.0001)
        assertNull(FoodPortionCalculator.amountForProductUnits(banana.copy(unitWeightGrams = null), 1.0))
    }

    @Test
    fun convertsConfiguredProductUnitsToMlOnlyWhenDensityIsKnown() {
        val milk = FoodProduct(
            "milk", "Mleko", 50.0, 3.4, 2.0, 4.8,
            unitWeightGrams = 30.0,
            nutritionBasis = NutritionBasis.MILLILITERS,
            densityGramsPerMl = 1.03
        )
        assertEquals(30.0 / 1.03, FoodPortionCalculator.amountForProductUnits(milk, 1.0)!!, 0.0001)
        assertNull(FoodPortionCalculator.amountForProductUnits(milk.copy(densityGramsPerMl = null), 1.0))
    }

    @Test
    fun convertsMassBasedPiecesToMillilitersUsingExplicitDensity() {
        val volume = FoodPortionCalculator.nutritionAmountForPieces(
            pieces = 1.0,
            gramsPerPiece = 30.0,
            basis = NutritionBasis.MILLILITERS,
            densityGramsPerMl = 1.03
        )
        assertEquals(30.0 / 1.03, volume!!, 0.0001)
    }

    @Test
    fun refusesMassToVolumeConversionWhenDensityIsUnknown() {
        assertNull(
            FoodPortionCalculator.nutritionAmountForPieces(
                1.0, 30.0, NutritionBasis.MILLILITERS, null
            )
        )
    }

    @Test
    fun convertsBetweenGramsAndMillilitersOnlyWithDensity() {
        assertEquals(100.0 / 1.03,
            FoodPortionCalculator.convertAmount(100.0, NutritionBasis.GRAMS, NutritionBasis.MILLILITERS, 1.03)!!,
            0.0001)
        assertNull(FoodPortionCalculator.convertAmount(100.0, NutritionBasis.GRAMS, NutritionBasis.MILLILITERS, null))
    }

    @Test
    fun rejectsInvalidPieceCountsAndMasses() {
        assertNull(FoodPortionCalculator.gramsForPieces(0.0, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(-1.0, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(Double.NaN, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(1.0, 0.0))
        assertNull(FoodPortionCalculator.gramsForPieces(1.0, Double.POSITIVE_INFINITY))
    }
}
