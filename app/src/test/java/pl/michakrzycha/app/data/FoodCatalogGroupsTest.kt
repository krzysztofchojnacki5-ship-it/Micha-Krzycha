package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogGroupsTest {
    private fun product(name: String) = FoodProduct("test", name, 100.0, 5.0, 3.0, 10.0)

    @Test
    fun classifiesRequestedEverydayFoodGroups() {
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Bułka kajzerka pszenna")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Truskawki mrożone bez dodatku cukru")))
        assertEquals(FoodCatalogGroup.VEGETABLE, FoodCatalogGroups.classify(product("Brokuł gotowany")))
        assertEquals(FoodCatalogGroup.DAIRY, FoodCatalogGroups.classify(product("Jogurt naturalny 2%")))
        assertEquals(FoodCatalogGroup.MEAT_FISH, FoodCatalogGroups.classify(product("Łosoś świeży")))
        assertEquals(FoodCatalogGroup.DRY_GOODS, FoodCatalogGroups.classify(product("Kasza gryczana (sucha)")))
    }

    @Test
    fun allGroupIncludesEveryProductAndSpecificGroupsAreSelective() {
        val bread = product("Grahamka")
        val fruit = product("Jabłko")
        assertTrue(FoodCatalogGroups.matches(bread, FoodCatalogGroup.ALL))
        assertTrue(FoodCatalogGroups.matches(fruit, FoodCatalogGroup.FRUIT))
        assertEquals(false, FoodCatalogGroups.matches(fruit, FoodCatalogGroup.BREAD))
    }

    @Test
    fun seededCatalogueHasUsefulCoverageAcrossGroups() {
        val products = FoodCatalogSeeder.starterProducts
        listOf(
            FoodCatalogGroup.BREAD,
            FoodCatalogGroup.FRUIT,
            FoodCatalogGroup.VEGETABLE,
            FoodCatalogGroup.DAIRY,
            FoodCatalogGroup.MEAT_FISH,
            FoodCatalogGroup.DRY_GOODS
        ).forEach { group ->
            assertTrue("${group.title} powinno mieć pozycje w katalogu", products.any { FoodCatalogGroups.matches(it, group) })
        }
    }
}
