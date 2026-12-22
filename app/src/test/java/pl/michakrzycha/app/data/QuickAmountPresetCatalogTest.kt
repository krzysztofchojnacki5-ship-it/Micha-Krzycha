package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAmountPresetCatalogTest {
    private fun product(name: String, basis: NutritionBasis = NutritionBasis.GRAMS) = FoodProduct(
        id = name, name = name, caloriesPer100 = 100.0,
        proteinPer100 = 5.0, fatPer100 = 3.0, carbohydratesPer100 = 10.0,
        nutritionBasis = basis
    )

    @Test
    fun cookingFatsUseSmallPracticalAmounts() {
        assertEquals(listOf(5.0, 10.0, 15.0, 30.0), QuickAmountPresetCatalog.forProduct(product("Masło 82%")))
        assertEquals(listOf(5.0, 10.0, 15.0, 30.0), QuickAmountPresetCatalog.forProduct(product("Oliwa z oliwek")))
    }

    @Test
    fun dryRiceAndPastaUseRawServingAmounts() {
        assertEquals(listOf(50.0, 75.0, 100.0, 150.0), QuickAmountPresetCatalog.forProduct(product("Ryż biały suchy")))
        assertEquals(listOf(50.0, 75.0, 100.0, 150.0), QuickAmountPresetCatalog.forProduct(product("Makaron pełnoziarnisty")))
    }

    @Test
    fun meatAndDairyUseUsefulMealPortions() {
        assertEquals(listOf(100.0, 150.0, 200.0, 250.0), QuickAmountPresetCatalog.forProduct(product("Pierś z kurczaka")))
        assertEquals(listOf(100.0, 150.0, 200.0, 250.0), QuickAmountPresetCatalog.forProduct(product("Serek wiejski")))
    }

    @Test
    fun liquidsUseMillilitersAndDrinkSpecificVolumes() {
        assertEquals(listOf(100.0, 200.0, 250.0, 500.0), QuickAmountPresetCatalog.forProduct(product("Mleko 2%", NutritionBasis.MILLILITERS)))
        assertEquals(listOf(250.0, 330.0, 500.0, 1000.0), QuickAmountPresetCatalog.forProduct(product("Sok pomarańczowy", NutritionBasis.MILLILITERS)))
    }

    @Test
    fun unknownProductsKeepNeutralDefaults() {
        assertEquals(listOf(50.0, 100.0, 150.0, 200.0), QuickAmountPresetCatalog.forProduct(product("Produkt spożywczy")))
    }
}
