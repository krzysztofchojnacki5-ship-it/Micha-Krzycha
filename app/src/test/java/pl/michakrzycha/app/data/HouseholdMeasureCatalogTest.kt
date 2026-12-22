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
    fun twoTablespoonsUseTheSelectedIngredientSpecificMass() {
        val tablespoon = HouseholdMeasureCatalog.forProduct(product("Masło")).first { it.label == "1 łyżka" }
        val converted = FoodPortionCalculator.gramsForPieces(2.0, tablespoon.grams)
        assertEquals(28.0, converted!!, 0.0)
    }

    @Test
    fun twoTeaspoonsOfSaltConvertToTenGramsAndScaleNutrition() {
        val teaspoon = HouseholdMeasureCatalog.forProduct(product("Sól")).first { it.label == "1 łyżeczka" }
        val amount = FoodPortionCalculator.gramsForPieces(2.0, teaspoon.grams)
        assertEquals(10.0, amount!!, 0.0)
        val saltProduct = product("Sól").copy(caloriesPer100 = 0.0, proteinPer100 = 0.0, fatPer100 = 0.0, carbohydratesPer100 = 0.0)
        val nutrition = FoodPortionCalculator.nutritionForMeasure(saltProduct, 2.0, teaspoon.grams, NutritionBasis.GRAMS)
        assertEquals(0.0, nutrition!!.caloriesKcal, 0.0)
    }

    @Test
    fun offersDirectMilliliterServingsForBeerAndCoffee() {
        val beer = HouseholdMeasureCatalog.forLiquidProduct(
            product("Piwo jasne", basis = NutritionBasis.MILLILITERS)
        )
        assertEquals(330.0, beer.first { it.label == "mała puszka / butelka" }.milliliters, 0.0)
        assertEquals(500.0, beer.first { it.label == "szklanka piwa" }.milliliters, 0.0)

        val coffee = HouseholdMeasureCatalog.forLiquidProduct(
            product("Kawa czarna", basis = NutritionBasis.MILLILITERS)
        )
        assertEquals(150.0, coffee.first { it.label == "mała filiżanka" }.milliliters, 0.0)
        assertEquals(250.0, coffee.first { it.label == "kubek kawy" }.milliliters, 0.0)
    }

    @Test
    fun offersCommonMlServingsForTeaWaterAndSoftDrinks() {
        assertEquals(250.0, HouseholdMeasureCatalog.forLiquidProduct(
            product("Herbata", basis = NutritionBasis.MILLILITERS)
        ).first { it.label == "kubek herbaty" }.milliliters, 0.0)
        assertEquals(500.0, HouseholdMeasureCatalog.forLiquidProduct(
            product("Woda mineralna", basis = NutritionBasis.MILLILITERS)
        ).first { it.label == "mała butelka" }.milliliters, 0.0)
        assertEquals(330.0, HouseholdMeasureCatalog.forLiquidProduct(
            product("Napój cola", basis = NutritionBasis.MILLILITERS)
        ).first { it.label == "puszka" }.milliliters, 0.0)
    }

    @Test
    fun doesNotGuessDrinkVolumesForUnknownOrGramBasedProducts() {
        assertTrue(HouseholdMeasureCatalog.forLiquidProduct(
            product("Nieznany płyn", basis = NutritionBasis.MILLILITERS)
        ).isEmpty())
        assertTrue(HouseholdMeasureCatalog.forLiquidProduct(product("Kawa")).isEmpty())
    }

    @Test
    fun doesNotOfferGramMeasuresForMilliliterProductsWithoutDensityConversion() {
        assertTrue(HouseholdMeasureCatalog.forProduct(product("Oliwa", basis = NutritionBasis.MILLILITERS)).isEmpty())
    }
}
