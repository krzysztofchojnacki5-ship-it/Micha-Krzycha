package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseholdMeasureCatalogTest {
    private fun product(name: String, unitWeight: Double? = null, basis: NutritionBasis = NutritionBasis.GRAMS) =
        FoodProduct("test-$name", name, 100.0, 5.0, 2.0, 10.0, unitWeightGrams = unitWeight, nutritionBasis = basis)

    @Test
    fun returnsCommonPieceWeightsForEggBananaAppleAndRoll() {
        assertEquals(50.0, HouseholdMeasureCatalog.forProduct(product("Jajko kurze")) .first().grams, 0.0)
        assertEquals(120.0, HouseholdMeasureCatalog.forProduct(product("Banan")) .first().grams, 0.0)
        assertEquals(150.0, HouseholdMeasureCatalog.forProduct(product("Jabłko")) .first().grams, 0.0)
        assertEquals(60.0, HouseholdMeasureCatalog.forProduct(product("Bułka pszenna")) .first().grams, 0.0)
    }

    @Test
    fun returnsIngredientSpecificSpoonAndPinchWeights() {
        val salt = HouseholdMeasureCatalog.forProduct(product("Sól kuchenna"))
        assertEquals(0.4, salt.first { it.label == "1 szczypta" }.grams, 0.0)
        assertEquals(5.0, salt.first { it.label == "1 łyżeczka" }.grams, 0.0)
        assertEquals(15.0, salt.first { it.label == "1 łyżka" }.grams, 0.0)
        assertEquals(14.0, HouseholdMeasureCatalog.forProduct(product("Masło ekstra")).first { it.label == "1 łyżka" }.grams, 0.0)
        assertEquals(9.0, HouseholdMeasureCatalog.forProduct(product("Mąka pszenna")).first { it.label == "1 łyżka" }.grams, 0.0)
    }

    @Test
    fun keepsSavedUnitWeightAndDoesNotGuessForUnknownProducts() {
        val measures = HouseholdMeasureCatalog.forProduct(product("Jajko", 58.0))
        assertEquals(58.0, measures.first().grams, 0.0)
        assertTrue(HouseholdMeasureCatalog.forProduct(product("Nieznany produkt")).isEmpty())
    }

    @Test
    fun doesNotOfferGramMeasuresForMilliliterProductsWithoutDensityConversion() {
        assertTrue(HouseholdMeasureCatalog.forProduct(product("Oliwa", basis = NutritionBasis.MILLILITERS)).isEmpty())
    }
}
