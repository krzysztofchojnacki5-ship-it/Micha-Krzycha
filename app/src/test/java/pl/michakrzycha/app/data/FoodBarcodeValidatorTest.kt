package pl.michakrzycha.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoodBarcodeValidatorTest {
    @Test
    fun trimsValidEanAndUpcValues() {
        assertEquals("5901234123457", FoodBarcodeValidator.normalize(" 5901234123457 "))
        assertEquals("012345678905", FoodBarcodeValidator.normalize("012345678905"))
    }

    @Test
    fun preservesEightDigitEan8OrUpcEAndRejectsUnsupportedLengthsAndBadChecksums() {
        assertEquals("96385074", FoodBarcodeValidator.normalize("96385074"))
        assertNull(FoodBarcodeValidator.normalize("123456789"))
        assertNull(FoodBarcodeValidator.normalize("12345678901"))
        assertNull(FoodBarcodeValidator.normalize("5901234123456"))
    }

    @Test
    fun rejectsTooShortTooLongAndNonNumericValues() {
        assertNull(FoodBarcodeValidator.normalize("1234567"))
        assertNull(FoodBarcodeValidator.normalize("123456789012345678901234567890123"))
        assertNull(FoodBarcodeValidator.normalize("5901234A23457"))
        assertNull(FoodBarcodeValidator.normalize(""))
    }
}