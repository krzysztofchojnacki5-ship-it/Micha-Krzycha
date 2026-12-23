package pl.michakrzycha.app.data

/**
 * Central rules for the product search field. Keeping these values together
 * prevents local and online search from reacting at different thresholds.
 */
object ProductSearchPolicy {
    const val MIN_LOCAL_QUERY_LENGTH = 2
    const val MIN_ONLINE_QUERY_LENGTH = 3
    const val LOCAL_DEBOUNCE_MS = 650L
    const val ONLINE_DEBOUNCE_MS = 1800L
    const val MAX_LOCAL_RESULTS = 80
    const val MAX_INGREDIENT_RESULTS = 50
    const val MAX_ONLINE_RESULTS = 12

    fun normalizedQuery(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    fun shouldRunLocalSearch(raw: String): Boolean =
        normalizedQuery(raw).length >= MIN_LOCAL_QUERY_LENGTH

    fun shouldRunOnlineSearch(raw: String): Boolean =
        normalizedQuery(raw).length >= MIN_ONLINE_QUERY_LENGTH
}
