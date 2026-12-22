package pl.michakrzycha.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalEntryInputValidatorTest {
    @Test
    fun acceptsAmountsAtBothSupportedBoundaries() {
        assertTrue(JournalEntryInputValidator.isValidAmount(0.000001))
        assertTrue(JournalEntryInputValidator.isValidAmount(100000.0))
    }

    @Test
    fun rejectsNonPositiveNonFiniteAndExcessiveAmounts() {
        assertFalse(JournalEntryInputValidator.isValidAmount(0.0))
        assertFalse(JournalEntryInputValidator.isValidAmount(-1.0))
        assertFalse(JournalEntryInputValidator.isValidAmount(Double.NaN))
        assertFalse(JournalEntryInputValidator.isValidAmount(Double.POSITIVE_INFINITY))
        assertFalse(JournalEntryInputValidator.isValidAmount(100000.01))
    }

    @Test
    fun acceptsCanonicalIsoDatesIncludingLeapDay() {
        assertTrue(JournalEntryInputValidator.isValidDate("2024-02-29"))
    }

    @Test
    fun rejectsInvalidOrNonCanonicalDates() {
        assertFalse(JournalEntryInputValidator.isValidDate("2025-02-29"))
        assertFalse(JournalEntryInputValidator.isValidDate("2026-2-02"))
        assertFalse(JournalEntryInputValidator.isValidDate(""))
    }

    @Test
    fun validatesAmountAndDateTogether() {
        assertTrue(JournalEntryInputValidator.isValidEntry(100.0, "2026-12-22"))
        assertFalse(JournalEntryInputValidator.isValidEntry(100001.0, "2026-12-22"))
        assertFalse(JournalEntryInputValidator.isValidEntry(100.0, "bad-date"))
    }
}
