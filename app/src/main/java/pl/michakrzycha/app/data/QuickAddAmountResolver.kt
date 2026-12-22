package pl.michakrzycha.app.data

/**
 * Resolves the exact quantity used by the one-tap product action.
 * A matching ingredient suggestion wins; otherwise the last valid quantity is reused.
 */
object QuickAddAmountResolver {
    fun resolve(
        suggestedAmount: Double?,
        suggestedAmountMatches: Boolean,
        lastUsedAmount: Double?
    ): Double {
        if (suggestedAmountMatches && suggestedAmount.isValidAmount()) return suggestedAmount!!
        if (lastUsedAmount.isValidAmount()) return lastUsedAmount!!
        return 100.0
    }

    private fun Double?.isValidAmount(): Boolean =
        this?.let { it.isFinite() && it in 0.000001..100000.0 } == true
}
