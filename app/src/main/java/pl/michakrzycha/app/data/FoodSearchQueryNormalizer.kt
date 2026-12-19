package pl.michakrzycha.app.data

/** Input guard for remote catalogue search; preserves Polish letters and meaningful punctuation. */
object FoodSearchQueryNormalizer {
    fun normalize(raw: String): String {
        val cleaned = raw.filter { !it.isISOControl() }
        return cleaned.trim().replace(Regex("\\s+"), " ")
    }

    fun isValid(query: String): Boolean = query.length in 2..120 &&
        query.any { it.isLetterOrDigit() } &&
        query.count { it.isLetterOrDigit() } >= 2
}
