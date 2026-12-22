package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAddAmountResolverTest {
    @Test
    fun matchingIngredientUsesItsSuggestedQuantity() {
        assertEquals(35.0, QuickAddAmountResolver.resolve(35.0, true, 120.0), 0.0)
    }

    @Test
    fun unrelatedSuggestionUsesLastUsedQuantity() {
        assertEquals(120.0, QuickAddAmountResolver.resolve(35.0, false, 120.0), 0.0)
    }

    @Test
    fun missingOrInvalidLastUsedQuantityFallsBackToOneHundredGrams() {
        assertEquals(100.0, QuickAddAmountResolver.resolve(null, false, null), 0.0)
        assertEquals(100.0, QuickAddAmountResolver.resolve(null, false, Double.NaN), 0.0)
        assertEquals(100.0, QuickAddAmountResolver.resolve(null, false, 0.0), 0.0)
    }

    @Test
    fun invalidSuggestedQuantityCannotOverrideLastUsedAmount() {
        assertEquals(80.0, QuickAddAmountResolver.resolve(Double.POSITIVE_INFINITY, true, 80.0), 0.0)
        assertEquals(80.0, QuickAddAmountResolver.resolve(-5.0, true, 80.0), 0.0)
    }
}
