package pl.michakrzycha.app.data

/**
 * Central rules for the product search field. Keeping these values together
 * prevents local and online search from reacting at different thresholds.
 */
object ProductSearchPolicy {
    const val MIN_LOCAL_QUERY_LENGTH = 2
    const val MIN_ONLINE_QUERY_LENGTH = 4
    const val LOCAL_DEBOUNCE_MS = 650L
    const val ONLINE_DEBOUNCE_MS = 2000L
    const val MAX_LOCAL_RESULTS = 80
    const val MAX_INGREDIENT_RESULTS = 50
    const val MAX_ONLINE_RESULTS = 12
    const val MAX_QUERY_LENGTH = 120

    /** Removes invisible control characters and collapses whitespace before search/cache use. */
    fun normalizedQuery(raw: String): String = raw
        .filterNot(Char::isISOControl)
        .trim()
        .replace(Regex("\\s+"), " ")

    fun shouldRunLocalSearch(raw: String): Boolean {
        val query = normalizedQuery(raw)
        return query.length in MIN_LOCAL_QUERY_LENGTH..MAX_QUERY_LENGTH
    }

    fun shouldRunOnlineSearch(raw: String): Boolean {
        val query = normalizedQuery(raw)
        return query.length in MIN_ONLINE_QUERY_LENGTH..MAX_QUERY_LENGTH
    }
}
