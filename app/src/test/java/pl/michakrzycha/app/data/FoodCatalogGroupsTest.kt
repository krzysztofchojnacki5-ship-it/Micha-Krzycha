package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogGroupsTest {
    private fun product(name: String) = FoodProduct("test", name, 100.0, 5.0, 3.0, 10.0)

    @Test
    fun newSandwichAndBreakfastProductsAreClassifiedCorrectly() {
        val products = FoodCatalogSeeder.starterProducts.associateBy { it.id }
        assertEquals(FoodCatalogGroup.MEAT_FISH, FoodCatalogGroups.classify(products.getValue("seed-szynka-drobiowa")))
        assertEquals(FoodCatalogGroup.MEAT_FISH, FoodCatalogGroups.classify(products.getValue("seed-szynka-wieprzowa")))
        assertEquals(FoodCatalogGroup.DAIRY, FoodCatalogGroups.classify(products.getValue("seed-twarog-chudy")))
        assertEquals(FoodCatalogGroup.DRY_GOODS, FoodCatalogGroups.classify(products.getValue("seed-platki-kukurydziane")))
    }

    @Test
    fun classifiesEverydayFoodGroupsAndPolishNameVariants() {
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Bułka kajzerka pszenna")))
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Pieczywo chrupkie żytnie")))
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Bułka tarta")))
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Chałka drożdżowa")))
        assertEquals(FoodCatalogGroup.BREAD, FoodCatalogGroups.classify(product("Obwarzanek krakowski")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Truskawki mrożone bez dodatku cukru")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Owoce leśne")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Czarna porzeczka")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Jeżyny")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Żurawina suszona")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Papaja")))
        assertEquals(FoodCatalogGroup.FRUIT, FoodCatalogGroups.classify(product("Pomelo")))
        assertEquals(FoodCatalogGroup.VEGETABLE, FoodCatalogGroups.classify(product("Brokuł gotowany")))
        assertEquals(FoodCatalogGroup.VEGETABLE, FoodCatalogGroups.classify(product("Mieszanka warzywna")))
        assertEquals(FoodCatalogGroup.DAIRY, FoodCatalogGroups.classify(product("Jogurt naturalny 2%")))
        assertEquals(FoodCatalogGroup.DAIRY, FoodCatalogGroups.classify(product("Ser żółty Gouda")))
        assertEquals(FoodCatalogGroup.MEAT_FISH, FoodCatalogGroups.classify(product("Łosoś świeży")))
        assertEquals(FoodCatalogGroup.DRY_GOODS, FoodCatalogGroups.classify(product("Kasza gryczana (sucha)")))
        assertEquals(FoodCatalogGroup.DRY_GOODS, FoodCatalogGroups.classify(product("Mąka orkiszowa")))
    }

    @Test
    fun classifierAvoidsBroadSubstringCollisions() {
        assertEquals(FoodCatalogGroup.OTHER, FoodCatalogGroups.classify(product("Masło orzechowe 100%")))
        assertEquals(FoodCatalogGroup.OTHER, FoodCatalogGroups.classify(product("Napój o smaku truskawkowym")))
        assertEquals(FoodCatalogGroup.OTHER, FoodCatalogGroups.classify(product("Baton proteinowy")))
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
