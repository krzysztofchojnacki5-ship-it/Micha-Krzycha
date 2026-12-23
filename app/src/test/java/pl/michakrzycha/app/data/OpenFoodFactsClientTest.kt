package pl.michakrzycha.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenFoodFactsClientTest {
    @Test
    fun buildsFullTextSearchAgainstSupportedLegacyEndpoint() {
        val url = OpenFoodFactsClient.buildSearchUrl("mleko", 12)
        assertEquals("world.openfoodfacts.org", url.host)
        assertEquals("/cgi/search.pl", url.path)
        val query = url.query
        assertEquals(true, query.contains("search_terms=mleko"))
        assertEquals(true, query.contains("search_simple=1"))
        assertEquals(true, query.contains("action=process"))
        assertEquals(true, query.contains("json=1"))
        assertEquals(true, query.contains("page_size=12"))
    }

    @Test
    fun keepsProductNameAndSeparatesBrandAndSourceRetailer() {
        val root = JSONObject(
            """{"products":[{"code":"5901234123457","product_name":"Jogurt naturalny","brands":"Pilos","stores":"Lidl","nutriments":{"energy-kcal_100g":96,"proteins_100g":4.2,"fat_100g":3.1,"carbohydrates_100g":12.0}}]}"""
        )
        val product = OpenFoodFactsClient.parseProducts(root).single()
        assertEquals("Jogurt naturalny", product.name)
        assertEquals("Pilos", product.brand)
        assertEquals("Lidl", product.stores)
    }

    @Test
    fun infersRetailerWhenBarcodeLookupHasOwnBrandButNoStoreField() {
        val root = JSONObject(
            """{"products":[{"code":"5901234123457","product_name":"Ser żółty","brands":"Pilos","nutriments":{"energy-kcal_100g":356,"proteins_100g":25,"fat_100g":27,"carbohydrates_100g":2.2}}]}"""
        )
        val product = OpenFoodFactsClient.parseProducts(root).single()
        assertEquals("Pilos", product.brand)
        assertEquals("Lidl (marka własna)", product.stores)
    }

    @Test
    fun unknownBrandsDoNotProduceInventedRetailer() {
        val root = JSONObject(
            """{"products":[{"code":"5901234123457","product_name":"Jogurt","brands":"Marka testowa","nutriments":{"energy-kcal_100g":96,"proteins_100g":4.2,"fat_100g":3.1,"carbohydrates_100g":12.0}}]}"""
        )
        val product = OpenFoodFactsClient.parseProducts(root).single()
        assertEquals(null, product.stores)
    }

    @Test
    fun normalizesCategoryTagsBeforeBuildingRequests() {
        assertEquals("breakfast-cereals", OpenFoodFactsClient.normalizeCategoryTag(" Breakfast-Cereals "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCategoryTagsWithQuerySyntax() {
        OpenFoodFactsClient.normalizeCategoryTag("fruits&page=999")
    }

    @Test
    fun acceptsOnlyBoundedPositiveCategoryPages() {
        assertEquals(1, OpenFoodFactsClient.normalizeCategoryPage(1))
        assertEquals(10000, OpenFoodFactsClient.normalizeCategoryPage(10000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsCategoryPageZero() {
        OpenFoodFactsClient.normalizeCategoryPage(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnboundedCategoryPage() {
        OpenFoodFactsClient.normalizeCategoryPage(10001)
    }

    @Test
    fun removesControlCharactersAndCollapsesWhitespaceFromProviderText() {
        val root = JSONObject(
            """{"products":[{"code":"5901234123457","product_name":"Jogurt\u0000   naturalny","brands":"Pilos\n Premium","stores":"Lidl\t Polska","nutriments":{"energy-kcal_100g":96,"proteins_100g":4.2,"fat_100g":3.1,"carbohydrates_100g":12.0}}]}"""
        )
        val product = OpenFoodFactsClient.parseProducts(root).single()
        assertEquals("Jogurt naturalny", product.name)
        assertEquals("Pilos Premium", product.brand)
        assertEquals("Lidl Polska", product.stores)
    }

    @Test
    fun parserKeepsValidProductNamesAndRetailerMetadataBounded() {
        val longBrand = "P".repeat(150)
        val root = JSONObject(
            """{"products":[{"code":"5901234123457","product_name":"Jogurt naturalny","brands":"$longBrand","stores":"Lidl","nutriments":{"energy-kcal_100g":96,"proteins_100g":4.2,"fat_100g":3.1,"carbohydrates_100g":12.0}}]}"""
        )
        val product = OpenFoodFactsClient.parseProducts(root).single()
        assertEquals(120, product.brand?.length)
    }
}
