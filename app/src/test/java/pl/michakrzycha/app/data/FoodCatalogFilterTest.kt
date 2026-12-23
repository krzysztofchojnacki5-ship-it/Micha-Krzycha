package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FoodCatalogFilterTest {
    private fun product(id: String, name: String, brand: String? = null, stores: String? = null) =
        FoodProduct(id, name, 100.0, 5.0, 3.0, 10.0, brand = brand, stores = stores)

    @Test
    fun filtersKnownLidlAndBiedronkaProductsOffline() {
        val lidl = product("1", "Jogurt naturalny", "Pilos")
        val biedronka = product("2", "Jogurt naturalny", "Mleczna Dolina")
        val unknown = product("3", "Jogurt naturalny", "Nieznana marka")
        assertEquals(listOf(lidl), FoodCatalogFilter.filter(listOf(lidl, biedronka, unknown), retailer = FoodRetailer.LIDL))
        assertEquals(listOf(biedronka), FoodCatalogFilter.filter(listOf(lidl, biedronka, unknown), retailer = FoodRetailer.BIEDRONKA))
    }

    @Test
    fun offlineTextSearchFindsProductsByBrandAndRetailer() {
        val lidl = product("1", "Jogurt naturalny", "Pilos")
        val storeTagged = product("2", "Bułka kajzerka", "Piekarnia", "Lidl")

        assertEquals(listOf(lidl), FoodCatalogFilter.filter(listOf(lidl, storeTagged), query = "Pilos"))
        assertEquals(listOf(storeTagged), FoodCatalogFilter.filter(listOf(lidl, storeTagged), query = "Lidl"))
    }

    @Test
    fun explicitStoreMetadataOverridesBrandInference() {
        val explicitlyLidl = product("1", "Jogurt", "Marka X", "Lidl")
        val explicitlyBiedronka = product("2", "Jogurt", "Pilos", "Biedronka")
        assertEquals(listOf(explicitlyLidl), FoodCatalogFilter.filter(listOf(explicitlyLidl, explicitlyBiedronka), retailer = FoodRetailer.LIDL))
        assertEquals(listOf(explicitlyBiedronka), FoodCatalogFilter.filter(listOf(explicitlyLidl, explicitlyBiedronka), retailer = FoodRetailer.BIEDRONKA))
    }

    @Test
    fun unknownBrandIsNotAssignedToARetailer() {
        val unknown = product("1", "Bułka pszenna", "Piekarnia XYZ")
        assertEquals(emptyList<FoodProduct>(), FoodCatalogFilter.filter(listOf(unknown), retailer = FoodRetailer.LIDL))
        assertEquals(emptyList<FoodProduct>(), FoodCatalogFilter.filter(listOf(unknown), retailer = FoodRetailer.BIEDRONKA))
    }

    @Test
    fun storeAndFoodGroupFiltersCanBeCombinedWithTextSearch() {
        val bread = product("1", "Bułka kajzerka", "Piekarnia", "Lidl")
        val dairy = product("2", "Jogurt naturalny", "Pilos")
        assertEquals(listOf(bread), FoodCatalogFilter.filter(
            listOf(bread, dairy), query = "kajzerka",
            retailer = FoodRetailer.LIDL, group = FoodCatalogGroup.BREAD
        ))
    }

    @Test
    fun anyRetailerKeepsProductsWithoutStoreMetadata() {
        val generic = product("1", "Banan")
        assertEquals(listOf(generic), FoodCatalogFilter.filter(listOf(generic)))
    }

    @Test
    fun resultLimitIsBounded() {
        val products = (1..20).map { product("$it", "Banan $it") }
        assertEquals(7, FoodCatalogFilter.filter(products, maxResults = 7).size)
        assertEquals(20, FoodCatalogFilter.filter(products, maxResults = 900).size)
    }

    @Test
    fun unfilteredBrowsingKeepsSameNameProductsWithDifferentNutritionVariants() {
        val sparse = product("sparse", "Jogurt naturalny", "Pilos", "Lidl")
        val rich = FoodProduct(
            id = "rich", name = "Jogurt naturalny", caloriesPer100 = 60.0,
            proteinPer100 = 4.0, fatPer100 = 2.0, carbohydratesPer100 = 6.0,
            brand = "Pilos", stores = "Lidl",
            nutrientProfile = FoodNutrientProfile(fiberGrams = 0.0, calciumMg = 120.0)
        )
        // Without a barcode, a substantial macro difference may indicate a real
        // recipe variant; do not silently discard it during unfiltered browsing.
        assertEquals(listOf(rich, sparse), FoodCatalogFilter.filter(listOf(sparse, rich)))
    }

    @Test
    fun emptyQueryStillHonorsResultLimitAfterDeduplication() {
        val products = (1..12).map { product("id-$it", "Produkt $it") }
        assertEquals(5, FoodCatalogFilter.filter(products, query = "   ", maxResults = 5).size)
    }
}
