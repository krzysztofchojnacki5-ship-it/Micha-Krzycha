package pl.michakrzycha.app.data

import org.junit.Assert.*
import org.junit.Test

class MealServingScalerTest {
    @Test fun scalesEveryIngredientByServingRatio() {
        assertEquals(listOf(150.0, 75.0), MealServingScaler.scale(listOf(100.0, 50.0), 2, 3))
    }

    @Test fun scalesDownWhenServingCountDecreases() {
        assertEquals(listOf(50.0, 25.0), MealServingScaler.scale(listOf(100.0, 50.0), 2, 1))
    }

    @Test fun preservesFractionalPrecision() {
        val result = MealServingScaler.scale(listOf(33.3, 12.25), 3, 2)!!
        assertEquals(22.2, result[0], 0.0000001)
        assertEquals(8.1666666667, result[1], 0.0000001)
    }

    @Test fun leavesAmountsUnchangedWhenServingCountIsSame() {
        assertEquals(listOf(12.5, 80.0), MealServingScaler.scale(listOf(12.5, 80.0), 2, 2))
    }

    @Test fun acceptsEmptyDraft() {
        assertEquals(emptyList<Double>(), MealServingScaler.scale(emptyList(), 1, 4))
    }

    @Test fun rejectsInvalidCurrentServingCount() {
        assertNull(MealServingScaler.scale(listOf(10.0), 0, 2))
        assertNull(MealServingScaler.scale(listOf(10.0), 21, 2))
    }

    @Test fun rejectsInvalidNextServingCount() {
        assertNull(MealServingScaler.scale(listOf(10.0), 2, 0))
        assertNull(MealServingScaler.scale(listOf(10.0), 2, 21))
    }

    @Test fun rejectsInvalidSourceAmounts() {
        assertNull(MealServingScaler.scale(listOf(10.0, Double.NaN), 1, 2))
        assertNull(MealServingScaler.scale(listOf(10.0, 0.0), 1, 2))
        assertNull(MealServingScaler.scale(listOf(10.0, 100000.1), 1, 2))
    }

    @Test fun rejectsUnderflowAndOverflowWithoutPartialResult() {
        assertNull(MealServingScaler.scale(listOf(0.000001), 20, 1))
        assertNull(MealServingScaler.scale(listOf(100000.0), 1, 2))
    }
}
