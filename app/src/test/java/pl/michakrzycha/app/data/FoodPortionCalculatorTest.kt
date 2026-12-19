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
    fun rejectsInvalidPieceCountsAndMasses() {
        assertNull(FoodPortionCalculator.gramsForPieces(0.0, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(-1.0, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(Double.NaN, 55.0))
        assertNull(FoodPortionCalculator.gramsForPieces(1.0, 0.0))
        assertNull(FoodPortionCalculator.gramsForPieces(1.0, Double.POSITIVE_INFINITY))
    }
}
