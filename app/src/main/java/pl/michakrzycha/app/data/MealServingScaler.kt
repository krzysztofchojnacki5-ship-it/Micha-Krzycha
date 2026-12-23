package pl.michakrzycha.app.data

/**
 * Atomically scales ingredient amounts when the serving count changes.
 * Returns null instead of partially scaling a draft if any amount is invalid.
 */
object MealServingScaler {
    const val MIN_AMOUNT = 0.000001
    const val MAX_AMOUNT = 100000.0

    fun scale(amounts: List<Double>, currentServings: Int, nextServings: Int): List<Double>? {
        if (currentServings !in 1..20 || nextServings !in 1..20) return null
        if (amounts.any { !it.isFinite() || it !in MIN_AMOUNT..MAX_AMOUNT }) return null
        if (currentServings == nextServings) return amounts.toList()

        val factor = nextServings.toDouble() / currentServings.toDouble()
        val scaled = amounts.map { it * factor }
        if (scaled.any { !it.isFinite() || it !in MIN_AMOUNT..MAX_AMOUNT }) return null
        return scaled
    }
}
