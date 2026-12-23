package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SandwichAddOnCatalogTest {
    @Test
    fun providesCommonOptionalToppingsWithPracticalStartingAmounts() {
        val amounts = SandwichAddOnCatalog.items.associate { it.productQuery to it.defaultAmountGrams }
        assertEquals(5.0, amounts["Masło"]!!, 0.0)
        assertEquals(20.0, amounts["Ser żółty"]!!, 0.0)
        assertEquals(20.0, amounts["Szynka"]!!, 0.0)
        assertEquals(50.0, amounts["Jajko gotowane"]!!, 0.0)
        assertEquals(30.0, amounts["Pomidor"]!!, 0.0)
        assertEquals(30.0, amounts["Ogórek"]!!, 0.0)
        assertEquals(10.0, amounts["Sałata"]!!, 0.0)
    }

    @Test
    fun everyAddOnHasAValidNameAndPositiveEditableAmount() {
        assertTrue(SandwichAddOnCatalog.items.isNotEmpty())
        assertTrue(SandwichAddOnCatalog.items.all {
            it.productQuery.isNotBlank() &&
                it.defaultAmountGrams.isFinite() &&
                it.defaultAmountGrams in 0.1..5000.0
        })
    }

    @Test
    fun addOnNamesAreUnique() {
        assertEquals(
            SandwichAddOnCatalog.items.size,
            SandwichAddOnCatalog.items.map { it.productQuery.lowercase() }.distinct().size
        )
    }
}
