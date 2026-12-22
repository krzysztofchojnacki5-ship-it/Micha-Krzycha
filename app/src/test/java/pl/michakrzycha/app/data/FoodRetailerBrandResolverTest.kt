package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodRetailerBrandResolverTest {
    @Test
    fun mapsKnownLidlPrivateLabels() {
        assertEquals("Lidl (marka własna)", FoodRetailerBrandResolver.inferStores("Pilos"))
        assertEquals("Lidl (marka własna)", FoodRetailerBrandResolver.inferStores("Pikok"))
        assertEquals("Lidl (marka własna)", FoodRetailerBrandResolver.inferStores("Vemondo"))
    }

    @Test
    fun mapsKnownBiedronkaPrivateLabels() {
        assertEquals("Biedronka (marka własna)", FoodRetailerBrandResolver.inferStores("Go Active"))
        assertEquals("Biedronka (marka własna)", FoodRetailerBrandResolver.inferStores("Delikate"))
        assertEquals("Biedronka (marka własna)", FoodRetailerBrandResolver.inferStores("Fruvita"))
        assertEquals("Biedronka (marka własna)", FoodRetailerBrandResolver.inferStores("Mleczna Dolina"))
    }

    @Test
    fun preservesUnknownBrandsAsUnknownStore() {
        assertNull(FoodRetailerBrandResolver.inferStores("Marka nieznana"))
        assertNull(FoodRetailerBrandResolver.inferStores(null))
    }

    @Test
    fun supportsMultipleBrandsWithoutDuplicateRetailers() {
        assertEquals(
            "Lidl (marka własna) · Biedronka (marka własna)",
            FoodRetailerBrandResolver.inferStores("Pilos; Go Active")
        )
    }

    @Test
    fun supportsSlashAndLineBreakSeparatedBrandLists() {
        assertEquals(
            "Lidl (marka własna) · Biedronka (marka własna)",
            FoodRetailerBrandResolver.inferStores("Pilos / Go Active\\nMleczna Dolina")
        )
    }

    @Test
    fun doesNotInferStoreFromANameThatOnlyContainsABrandAsPartOfAnotherWord() {
        assertNull(FoodRetailerBrandResolver.inferStores("SuperPilos"))
    }

    @Test
    fun normalizesPolishBrandSpelling() {
        assertEquals("Biedronka (marka własna)", FoodRetailerBrandResolver.inferStores("Światowid"))
    }
}
