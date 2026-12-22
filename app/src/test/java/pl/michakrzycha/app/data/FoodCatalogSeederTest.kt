package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogSeederTest {
    @Test
    fun starterCatalogContainsAtLeastOneHundredFoods() {
        assertTrue("Katalog startowy powinien zawierać co najmniej 100 pozycji", FoodCatalogSeeder.starterProducts.size >= 100)
    }

    @Test
    fun starterCatalogHasUniqueIdsAndNames() {
        val products = FoodCatalogSeeder.starterProducts
        assertEquals(products.size, products.map { it.id }.toSet().size)
        assertEquals(products.size, products.map { it.name.trim().lowercase() }.toSet().size)
    }

    @Test
    fun everyStarterProductPassesTheSameImportPolicyAsOnlineFoods() {
        val rejected = FoodCatalogSeeder.starterProducts.filterNot(FoodImportPolicy::isImportable)
        assertTrue("Niepoprawne pozycje: ${rejected.joinToString { it.name }}", rejected.isEmpty())
    }

    @Test
    fun breadAndFruitCoverageIsPresent() {
        val names = FoodCatalogSeeder.starterProducts.map { it.name.lowercase() }
        assertTrue(names.count { it.contains("bułk") } >= 8)
        assertTrue(names.any { it.contains("graham") })
        assertTrue(names.any { it.contains("żytn") })
        assertTrue(names.any { it.contains("mrożon") })
        assertTrue(names.any { it.contains("suszon") })
        assertTrue(names.any { it.contains("truskawk") })
        assertTrue(names.any { it.contains("jabł") })
        assertTrue(names.any { it.contains("tostowy") })
        assertTrue(names.any { it.contains("chałk") })
        assertTrue(names.any { it.contains("obwarzan") })
        assertTrue(names.any { it.contains("porzeczk") })
        assertTrue(names.any { it.contains("jeżyn") })
        assertTrue(names.any { it.contains("żurawin") })
        assertTrue(names.any { it.contains("papaj") })
        assertTrue(names.any { it.contains("pomelo") })
    }

    @Test
    fun mealSuggestionStaplesAreAvailableOffline() {
        val names = FoodCatalogSeeder.starterProducts.map { it.name }
        listOf("Mąka pszenna", "Sól kuchenna", "Pieprz czarny mielony",
            "Papryka słodka mielona", "Koperek świeży", "Olej rzepakowy",
            "Surówka warzywna bez sosu").forEach { expected ->
            assertTrue("Brak produktu: $expected", names.any { it == expected })
        }
    }

    @Test
    fun starterCatalogIncludesCommonSandwichAndBreakfastProducts() {
        val byId = FoodCatalogSeeder.starterProducts.associateBy { it.id }
        assertEquals(105.0, byId.getValue("seed-szynka-drobiowa").caloriesPer100, 0.001)
        assertEquals(145.0, byId.getValue("seed-szynka-wieprzowa").caloriesPer100, 0.001)
        assertEquals(19.8, byId.getValue("seed-twarog-chudy").proteinPer100, 0.001)
        assertEquals(84.0, byId.getValue("seed-platki-kukurydziane").carbohydratesPer100, 0.001)
    }


    @Test
    fun cookedEggAndChickenVariantsAreSeparateFromRawProducts() {
        val byId = FoodCatalogSeeder.starterProducts.associateBy { it.id }
        assertEquals(143.0, byId.getValue("seed-egg").caloriesPer100, 0.001)
        assertEquals(155.0, byId.getValue("seed-egg-boiled").caloriesPer100, 0.001)
        assertEquals(196.0, byId.getValue("seed-egg-fried-no-fat").caloriesPer100, 0.001)
        assertEquals(120.0, byId.getValue("seed-chicken").caloriesPer100, 0.001)
        assertEquals(151.0, byId.getValue("seed-chicken-boiled").caloriesPer100, 0.001)
        assertEquals(165.0, byId.getValue("seed-chicken-pan-cooked").caloriesPer100, 0.001)
        assertEquals(165.0, byId.getValue("seed-chicken-baked").caloriesPer100, 0.001)
    }

    @Test
    fun milkUsesMillilitersAndExplicitDensity() {
        val milk = FoodCatalogSeeder.starterProducts.single { it.id == "seed-milk" }
        assertEquals(NutritionBasis.MILLILITERS, milk.nutritionBasis)
        assertTrue(milk.densityGramsPerMl != null && milk.densityGramsPerMl!! > 0.0)
    }

    @Test
    fun genericStarterFoodsDoNotPretendToBeRetailerBarcodes() {
        assertFalse(FoodCatalogSeeder.starterProducts.any { it.barcode != null })
    }
}
