package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodSearchCacheTest {

    private fun product(id: String = "cached-food") = FoodProduct(
        id = id,
        name = "Produkt z pamięci",
        caloriesPer100 = 100.0,
        proteinPer100 = 10.0,
        fatPer100 = 2.0,
        carbohydratesPer100 = 12.0,
        brand = "Pilos",
        stores = "Lidl",
        barcode = "5901234123457",
        nutrientProfile = FoodNutrientProfile(fiberGrams = 2.5, sugarsGrams = 4.0, calciumMg = 120.0)
    )

    @Test
    fun persistedProductCodecRetainsBrandStoreBarcodeAndMicronutrients() {
        val original = product()
        val restored = FoodSearchCache.decodeProduct(FoodSearchCache.encodeProduct(original))

        assertEquals(original, restored)
        assertEquals("Pilos", restored?.brand)
        assertEquals("Lidl", restored?.stores)
        assertEquals(2.5, restored?.nutrientProfile?.fiberGrams ?: -1.0, 0.0)
    }

    @Test
    fun normalizedQueriesShareOneFreshEntry() {
        FoodSearchCache.clear()
        FoodSearchCache.put("  Jogurt   naturalny ", listOf(product()), nowMillis = 1_000L)

        assertEquals(
            listOf(product()),
            FoodSearchCache.get("jogurt naturalny", nowMillis = 2_000L)
        )
        assertEquals(1, FoodSearchCache.size())
    }

    @Test
    fun polishDiacriticsShareTheSameCacheEntry() {
        FoodSearchCache.clear()
        FoodSearchCache.put("Łosoś wędzony", listOf(product()), nowMillis = 1_000L)
        assertEquals(listOf(product()), FoodSearchCache.get("losos wedzony", nowMillis = 2_000L))
        assertEquals(1, FoodSearchCache.size())
    }

    @Test
    fun positiveResultsExpireAfterTenMinutesButRemainAvailableAsStale() {
        FoodSearchCache.clear()
        FoodSearchCache.put("jajko", listOf(product()), nowMillis = 10_000L)

        assertNull(FoodSearchCache.get("jajko", nowMillis = 610_000L))
        assertEquals(listOf(product()), FoodSearchCache.getStale("jajko", nowMillis = 610_000L))
        assertNull(FoodSearchCache.getStale("jajko", nowMillis = 87_010_000L))
    }

    @Test
    fun emptyResultsHaveShortTtlAndAreNeverReturnedAsStale() {
        FoodSearchCache.clear()
        FoodSearchCache.put("nieistniejacy produkt", emptyList(), nowMillis = 5_000L)

        assertTrue(FoodSearchCache.get("nieistniejacy produkt", nowMillis = 94_999L)!!.isEmpty())
        assertNull(FoodSearchCache.get("nieistniejacy produkt", nowMillis = 95_000L))
        assertNull(FoodSearchCache.getStale("nieistniejacy produkt", nowMillis = 95_000L))
    }

    @Test
    fun persistedEmptyResultsAreRestoredAsNegativeCacheEntries() {
        val record = org.json.JSONObject()
            .put("key", "ean:5901234123457")
            .put("expires", 91_000L)
            .put("staleUntil", 91_000L)
            .put("products", org.json.JSONArray())

        val decoded = FoodSearchCache.decodePersistedEntry(record, nowMillis = 10_000L)

        assertEquals("ean:5901234123457", decoded?.first)
        assertTrue(decoded?.second?.products?.isEmpty() == true)
        assertEquals(91_000L, decoded?.second?.expiresAtMillis)
    }

    @Test
    fun barcodeAndCategoryCacheKeysRemainIndependent() {
        FoodSearchCache.clear()
        val barcodeProduct = product("barcode-product")
        val categoryProduct = product("category-product")
        FoodSearchCache.put("ean:5901234123457", listOf(barcodeProduct), nowMillis = 1_000L)
        FoodSearchCache.put("category:fruits:page:1:limit:100", listOf(categoryProduct), nowMillis = 1_000L)

        assertEquals(listOf(barcodeProduct), FoodSearchCache.get("ean:5901234123457", nowMillis = 2_000L))
        assertEquals(listOf(categoryProduct), FoodSearchCache.get("category:fruits:page:1:limit:100", nowMillis = 2_000L))
        assertNull(FoodSearchCache.get("ean:5901234123458", nowMillis = 2_000L))
    }

    @Test
    fun cacheRejectsOversizedEntriesAndEvictsLeastRecentlyUsedQuery() {
        FoodSearchCache.clear()
        repeat(40) { index ->
            FoodSearchCache.put("produkt $index", listOf(product("id-$index")), nowMillis = 1_000L)
        }
        // Touch the first key so the second one becomes the least recently used entry.
        assertFalse(FoodSearchCache.get("produkt 0", nowMillis = 2_000L).isNullOrEmpty())
        FoodSearchCache.put("nowy produkt", listOf(product("new")), nowMillis = 3_000L)

        assertEquals(40, FoodSearchCache.size())
        assertNull(FoodSearchCache.get("produkt 1", nowMillis = 4_000L))
        assertFalse(FoodSearchCache.get("produkt 0", nowMillis = 4_000L).isNullOrEmpty())
        assertFalse(FoodSearchCache.put("za dużo", List(101) { product("too-$it") }, nowMillis = 5_000L))
    }

    @Test
    fun rejectsMalformedCacheTimestampsAndOversizedProductArrays() {
        val validProducts = org.json.JSONArray().put(FoodSearchCache.encodeProduct(product()))
        val reversedWindow = org.json.JSONObject()
            .put("key", "jogurt").put("expires", 20_000L).put("staleUntil", 10_000L)
            .put("products", validProducts)
        val oversized = org.json.JSONArray().apply {
            repeat(101) { put(FoodSearchCache.encodeProduct(product("item-${it}"))) }
        }
        val tooManyProducts = org.json.JSONObject()
            .put("key", "jogurt").put("expires", 20_000L).put("staleUntil", 30_000L)
            .put("products", oversized)

        assertNull(FoodSearchCache.decodePersistedEntry(reversedWindow, nowMillis = 1_000L))
        assertNull(FoodSearchCache.decodePersistedEntry(tooManyProducts, nowMillis = 1_000L))
    }

    @Test
    fun rejectsInvalidCachedNutritionAndControlCharacters() {
        val invalidMacros = org.json.JSONObject()
            .put("id", "bad").put("name", "Jogurt")
            .put("calories", 60.0).put("protein", 90.0).put("fat", 30.0).put("carbs", 20.0)
            .put("unitWeight", org.json.JSONObject.NULL).put("barcode", "")
            .put("basis", NutritionBasis.GRAMS.name).put("density", org.json.JSONObject.NULL)
            .put("brand", "").put("stores", "").put("nutrients", org.json.JSONObject())
        val controlName = FoodSearchCache.encodeProduct(product()).put("name", "Jogurt\\u0000 naturalny")

        assertNull(FoodSearchCache.decodeProduct(invalidMacros))
        assertNull(FoodSearchCache.decodeProduct(controlName))
    }

    @Test
    fun cacheRejectsInvalidProductsAndDuplicateIdentities() {
        val invalid = product().copy(caloriesPer100 = Double.NaN)
        val sameBarcode = listOf(product("first"), product("second"))

        assertFalse(FoodSearchCache.put("nieprawidlowy", listOf(invalid), nowMillis = 1_000L))
        assertFalse(FoodSearchCache.put("duplikat", sameBarcode, nowMillis = 1_000L))
        assertNull(FoodSearchCache.get("nieprawidlowy", nowMillis = 2_000L))
    }

    @Test
    fun queryNormalizationDropsControlCharactersAndCollapsesWhitespace() {
        FoodSearchCache.clear()
        FoodSearchCache.put("  Łosoś\\u0000   wędzony  ", listOf(product()), nowMillis = 1_000L)

        assertEquals(listOf(product()), FoodSearchCache.get("losos wedzony", nowMillis = 2_000L))
        assertEquals(1, FoodSearchCache.size())
    }
}
