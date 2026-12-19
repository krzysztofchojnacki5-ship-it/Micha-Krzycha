package pl.michakrzycha.app.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodCatalogGzipImporterTest {
    private fun gzip(csv: String): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(csv.toByteArray(Charsets.UTF_8)) }
        return output.toByteArray()
    }

    @Test
    fun readsShelfPediaStyleHeadersAndKeepsBarcodeBrandAndStore() {
        val csv = listOf(
            "code,product_name,brands,stores,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g",
            "5901234123457,Jogurt naturalny,Pilos,Lidl,62,4.3,2,5.1"
        ).joinToString("\n")

        val result = FoodCatalogGzipImporter.parse(ByteArrayInputStream(gzip(csv)), minimumProductCount = 1)

        assertEquals(1, result.products.size)
        val product = result.products.single()
        assertEquals("5901234123457", product.barcode)
        assertEquals("Pilos", product.brand)
        assertEquals("Lidl", product.stores)
        assertEquals(62.0, product.caloriesPer100, 0.001)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun rejectsTruncatedOrUnrelatedCatalogueBeforeDatabaseImport() {
        val csv = listOf(
            "code,product_name,brands,stores,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g",
            "5901234123457,Jogurt naturalny,Pilos,Lidl,62,4.3,2,5.1"
        ).joinToString("\n")

        val result = FoodCatalogGzipImporter.parse(ByteArrayInputStream(gzip(csv)))

        assertEquals(1, result.products.size)
        assertFalse(result.errors.isEmpty())
        assertTrue(result.errors.single().contains("wymagane minimum"))
    }

    @Test
    fun rejectsRowsWithoutBarcodeEvenWhenNutritionIsValid() {
        val csv = listOf(
            "code,product_name,brands,stores,energy-kcal_100g,proteins_100g,fat_100g,carbohydrates_100g",
            ",Jogurt naturalny,Pilos,Lidl,62,4.3,2,5.1"
        ).joinToString("\\n")

        val result = FoodCatalogGzipImporter.parse(
            ByteArrayInputStream(gzip(csv)), minimumProductCount = 1
        )

        assertTrue(result.products.isEmpty())
        assertEquals(1, result.rejectedRows)
        assertTrue(result.errors.any { it.contains("kodem kreskowym") })
    }

    @Test
    fun refusesInvalidGzipInput() {
        val result = runCatching {
            FoodCatalogGzipImporter.parse(ByteArrayInputStream("not gzip".toByteArray()), minimumProductCount = 1)
        }
        assertTrue(result.isFailure)
    }
}
