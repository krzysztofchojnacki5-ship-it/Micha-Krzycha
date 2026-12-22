package pl.michakrzycha.app.data

import java.time.LocalDate

/**
 * Shared input boundary for every journal write path.
 * Keeps single-product and multi-ingredient inserts consistent with amount editing.
 */
object JournalEntryInputValidator {
    const val MIN_AMOUNT = 0.000001
    const val MAX_AMOUNT = 100000.0

    fun isValidAmount(amount: Double): Boolean =
        amount.isFinite() && amount in MIN_AMOUNT..MAX_AMOUNT

    fun isValidDate(date: String): Boolean =
        runCatching { LocalDate.parse(date).toString() == date }.getOrDefault(false)

    fun isValidEntry(amount: Double, date: String): Boolean =
        isValidAmount(amount) && isValidDate(date)
}
