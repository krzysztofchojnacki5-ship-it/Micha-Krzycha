package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCsvImporterTest {
    @Test
    fun parsesQuotedNamesBarcodeAndMilliliterNutritionBasis() {
        val csv = """name;calories;protein;fat;carbohydrates;unit_weight_grams;barcode;nutrition_basis;density_grams_per_ml
"Napój; mleczny";50;3.4;2;4.8;;5901234123457;MILLILITERS;1.03"""
        val result = FoodCsvImporter.parse(csv)
        assertEquals(1, result.products.size)
        val product = result.products.single()
        assertEquals("Napój; mleczny", product.name)
        assertEquals("5901234123457", product.barcode)
        assertEquals(NutritionBasis.MILLILITERS, product.nutritionBasis)
        assertEquals(1.03, product.densityGramsPerMl!!, 0.0001)
    }

    @Test
    fun exportedCatalogueCanBeImportedWithoutLosingUnitMetadata() {
        val original = FoodProduct(
            id = "test-milk",
            name = "Mleko 2%",
            caloriesPer100 = 50.0,
            proteinPer100 = 3.4,
            fatPer100 = 2.0,
            carbohydratesPer100 = 4.8,
            barcode = "5901234123457",
            nutritionBasis = NutritionBasis.MILLILITERS,
            densityGramsPerMl = 1.03
        )
        val csv = FoodCsvImporter.exportProductsCsv(listOf(original))
        val parsed = FoodCsvImporter.parse(csv)
        assertEquals(1, parsed.products.size)
        val imported = parsed.products.single()
        assertEquals(original.name, imported.name)
        assertEquals(original.barcode, imported.barcode)
        assertEquals(original.nutritionBasis, imported.nutritionBasis)
        assertEquals(original.densityGramsPerMl!!, imported.densityGramsPerMl!!, 0.0001)
    }

    @Test
    fun rejectsPieceBasedMilliliterProductWithoutDensity() {
        val csv = """name;calories;protein;fat;carbohydrates;unit_weight_grams;nutrition_basis
Syrop;250;0;0;60;20;MILLILITERS"""
        val result = FoodCsvImporter.parse(csv)
        assertTrue(result.products.isEmpty())
        assertEquals(1, result.rejectedRows)
    }
}
