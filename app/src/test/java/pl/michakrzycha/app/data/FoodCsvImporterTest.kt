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
            densityGramsPerMl = 1.03,
            brand = "Pilos",
            stores = "Lidl"
        )
        val csv = FoodCsvImporter.exportProductsCsv(listOf(original))
        val parsed = FoodCsvImporter.parse(csv)
        assertEquals(1, parsed.products.size)
        val imported = parsed.products.single()
        assertEquals(original.name, imported.name)
        assertEquals(original.barcode, imported.barcode)
        assertEquals(original.nutritionBasis, imported.nutritionBasis)
        assertEquals(original.densityGramsPerMl!!, imported.densityGramsPerMl!!, 0.0001)
        assertEquals(original.brand, imported.brand)
        assertEquals(original.stores, imported.stores)
    }


    @Test
    fun importsOpenFoodFactsStyleColumnsWithBrandAndRetailerMetadata() {
        val csv = """code,product_name,brands,stores,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g
5901234123457,"Jogurt naturalny truskawkowy","Pilos","Lidl",96,4.2,3.1,12.0"""
        val result = FoodCsvImporter.parse(csv)
        assertEquals(1, result.products.size)
        val product = result.products.single()
        assertEquals("5901234123457", product.barcode)
        assertEquals("Pilos", product.brand)
        assertEquals("Lidl", product.stores)
        assertEquals(NutritionBasis.GRAMS, product.nutritionBasis)
    }

    @Test
    fun infersMilliliterBasisFromSourceColumnNames() {
        val csv = """code,product_name,energy-kcal_100ml,proteins_100ml,fat_100ml,carbohydrates_100ml
5901234123457,"Napój mleczny",52,3.2,2.0,5.1"""
        val result = FoodCsvImporter.parse(csv)
        assertEquals(1, result.products.size)
        assertEquals(NutritionBasis.MILLILITERS, result.products.single().nutritionBasis)
    }

    @Test
    fun importsShelfPediaStyleNutrientHeadersWithoutDroppingOptionalValues() {
        val csv = """code,product_name,brands,stores,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g,fiber_100g,sugars_100g,saturated-fat_100g
5901234123457,"Jogurt naturalny","Pilos","Lidl",62,4.3,2.0,5.1,0.2,5.1,1.3"""
        val result = FoodCsvImporter.parse(csv)
        assertEquals(1, result.products.size)
        val profile = result.products.single().nutrientProfile
        assertEquals(0.2, profile.fiberGrams!!, 0.0001)
        assertEquals(5.1, profile.sugarsGrams!!, 0.0001)
        assertEquals(1.3, profile.saturatedFatGrams!!, 0.0001)
    }

    @Test
    fun acceptsEan13HeaderAliasFromExternalCatalogueCsv() {
        val csv = """ean_13,product_name,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g
5901234123457,"Jogurt naturalny",62,4.3,2.0,5.1"""
        val result = FoodCsvImporter.parse(csv)

        assertEquals(1, result.products.size)
        assertEquals("5901234123457", result.products.single().barcode)
        assertEquals("Jogurt naturalny", result.products.single().name)
    }

    @Test
    fun rejectsControlCharactersInRetailerMetadata() {
        val csv = listOf(
            "name;calories;protein;fat;carbohydrates;brand;stores",
            "Jogurt;62;4.3;2.0;5.1;Pilos;Lidl" + 1.toChar()
        ).joinToString("\n")
        val result = FoodCsvImporter.parse(csv)

        assertTrue(result.products.isEmpty())
        assertEquals(1, result.rejectedRows)
    }

    @Test
    fun prefersOneCompleteGramBasisWhenCsvContainsGramAndMilliliterColumns() {
        val csv = """code,product_name,energy-kcal_100g,energy-kcal_100ml,proteins_100g,proteins_100ml,fat_100g,fat_100ml,carbohydrates_100g,carbohydrates_100ml,fiber_100g,fiber_100ml
5901234123457,"Jogurt naturalny",62,40,4.3,3.0,2.0,1.0,5.1,4.0,0.2,0.1"""
        val result = FoodCsvImporter.parse(csv)

        assertEquals(1, result.products.size)
        val product = result.products.single()
        assertEquals(NutritionBasis.GRAMS, product.nutritionBasis)
        assertEquals(62.0, product.caloriesPer100, 0.0)
        assertEquals(4.3, product.proteinPer100, 0.0)
        assertEquals(0.2, product.nutrientProfile.fiberGrams!!, 0.0)
    }

    @Test
    fun rejectsIncompleteMixedGramAndMilliliterCoreNutritionColumns() {
        val csv = """name,energy-kcal_100g,proteins_100ml,fat_100g,carbohydrates_100g
Jogurt,62,4.3,2.0,5.1"""
        val result = FoodCsvImporter.parse(csv)

        assertTrue(result.products.isEmpty())
        assertTrue(result.errors.single().contains("miesza"))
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
