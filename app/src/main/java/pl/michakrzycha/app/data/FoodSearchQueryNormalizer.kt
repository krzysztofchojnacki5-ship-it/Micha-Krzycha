package pl.michakrzycha.app.data

/** Input guard for remote catalogue search; preserves Polish letters and meaningful punctuation. */
object FoodSearchQueryNormalizer {
    fun normalize(raw: String): String {
        val cleaned = raw
            .filter { !it.isISOControl() && Character.getType(it) != Character.FORMAT.toInt() }
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace('\u200B', ' ')
            .replace('\uFEFF', ' ')
        return cleaned.trim().replace(Regex("[\\s\\u00A0\\u202F]+"), " ")
    }

    fun isValid(query: String): Boolean = query.length in 2..120 &&
        query.any { it.isLetterOrDigit() } &&
        query.count { it.isLetterOrDigit() } >= 2
}
