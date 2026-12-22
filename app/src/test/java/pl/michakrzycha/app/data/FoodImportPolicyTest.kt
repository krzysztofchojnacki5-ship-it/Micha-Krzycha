package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodImportPolicyTest {
    private fun product(
        name: String = "Jogurt naturalny",
        barcode: String? = "5901234123457",
        protein: Double = 4.5,
        fat: Double = 2.0,
        carbs: Double = 6.0
    ) = FoodProduct(
        id = "off:test", name = name, caloriesPer100 = 62.0,
        proteinPer100 = protein, fatPer100 = fat, carbohydratesPer100 = carbs,
        barcode = barcode
    )

    @Test
    fun acceptsValidExternalProduct() {
        assertTrue(FoodImportPolicy.isImportable(product()))
    }

    @Test
    fun rejectsBlankOrOverlongNames() {
        assertFalse(FoodImportPolicy.isImportable(product(name = "x".repeat(181))))
    }

    @Test
    fun rejectsImplausibleMacroTotals() {
        assertFalse(FoodImportPolicy.isImportable(product(protein = 60.0, fat = 40.0, carbs = 10.0)))
    }

    @Test
    fun rejectsControlCharactersInImportedNames() {
        assertFalse(FoodImportPolicy.isImportable(product(name = "Jogurt\u0000 naturalny")))
    }

    @Test
    fun rejectsMalformedExternalIdentityAndRetailerMetadata() {
        assertFalse(FoodImportPolicy.isImportable(product().copy(id = "  ")))
        assertFalse(FoodImportPolicy.isImportable(product().copy(id = "off:\u0000test")))
        assertFalse(FoodImportPolicy.isImportable(product().copy(brand = "Pilos\u0000")))
        assertFalse(FoodImportPolicy.isImportable(product().copy(brand = "x".repeat(121))))
        assertFalse(FoodImportPolicy.isImportable(product().copy(stores = "x".repeat(241))))
        assertTrue(FoodImportPolicy.isImportable(product().copy(brand = "Pilos", stores = "Lidl")))
    }

    @Test
    fun equivalentPolishNamesShareOneBatchKey() {
        val accented = product(name = "Żółty ser", barcode = null)
        val plain = product(name = "Zolty   ser", barcode = null)
        assertEquals(FoodImportPolicy.batchKey(accented), FoodImportPolicy.batchKey(plain))
    }

    @Test
    fun nameIdentityKeyNormalizesNameBrandAndRetailerSeparately() {
        val first = FoodImportPolicy.nameIdentityKey("Jogurt naturalny", "Pilos", "Lidl")
        val normalized = FoodImportPolicy.nameIdentityKey("JOGURT   NATURALNY", "PILOS", "LIDL")
        val otherStore = FoodImportPolicy.nameIdentityKey("Jogurt naturalny", "Pilos", "Biedronka")

        assertEquals(first, normalized)
        assertTrue(first != otherStore)
        assertTrue(first != FoodImportPolicy.nameIdentityKey("Jogurt naturalny", null, null))
    }

    @Test
    fun rejectsMalformedStandardGtinBeforeImport() {
        assertFalse(FoodImportPolicy.isImportable(product(barcode = "5901234123458")))
        assertFalse(FoodImportPolicy.isImportable(product(barcode = "59012A4123457")))
        assertTrue(FoodImportPolicy.isImportable(product(barcode = "123456")))
    }

    @Test
    fun barcodeTakesPrecedenceInBatchDeduplicationKey() {
        assertEquals("ean:5901234123457", FoodImportPolicy.batchKey(product()))
        assertEquals("name:jogurt naturalny", FoodImportPolicy.batchKey(product(barcode = null)))
    }

    @Test
    fun sameNamedProductsFromDifferentRetailersHaveDifferentIdentityKeys() {
        val lidl = product(barcode = null).copy(brand = "Pilos", stores = "Lidl")
        val biedronka = product(barcode = null).copy(brand = "Mleczna Dolina", stores = "Biedronka")
        val generic = product(barcode = null)

        assertTrue(FoodImportPolicy.batchKey(lidl) != FoodImportPolicy.batchKey(biedronka))
        assertTrue(FoodImportPolicy.batchKey(lidl) != FoodImportPolicy.batchKey(generic))
        assertEquals(
            FoodImportPolicy.batchKey(lidl),
            FoodImportPolicy.batchKey(lidl.copy(name = "JOGURT   NATURALNY"))
        )
    }
}
