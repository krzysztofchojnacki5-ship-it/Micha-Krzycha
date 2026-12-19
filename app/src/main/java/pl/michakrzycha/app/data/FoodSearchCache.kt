package pl.michakrzycha.app.data

import java.util.LinkedHashMap
import java.util.Locale

/**
 * Small process-wide cache for explicit Open Food Facts searches.
 *
 * Positive results live longer than empty results because the catalogue is updated
 * continuously. Access-order eviction keeps recently used queries when the limit is reached.
 */
object FoodSearchCache {
    private data class Entry(
        val products: List<FoodProduct>,
        val expiresAtMillis: Long,
        val staleUntilMillis: Long
    )

    private const val MAX_ENTRIES = 40
    private const val RESULT_TTL_MILLIS = 10 * 60 * 1000L
    private const val EMPTY_TTL_MILLIS = 90 * 1000L
    private const val STALE_RETENTION_MILLIS = 24 * 60 * 60 * 1000L

    private val entries = LinkedHashMap<String, Entry>(MAX_ENTRIES, 0.75f, true)

    /** Returns null on a miss or expired entry; an empty list is a valid cached response. */
    @Synchronized
    fun get(query: String, nowMillis: Long = System.currentTimeMillis()): List<FoodProduct>? {
        val key = normalizeQuery(query) ?: return null
        val entry = entries[key] ?: return null
        if (entry.expiresAtMillis <= nowMillis) {
            if (entry.staleUntilMillis <= nowMillis) entries.remove(key)
            return null
        }
        return entry.products.toList()
    }

    /** Returns an expired positive result for offline fallback, never a cached empty response. */
    @Synchronized
    fun getStale(query: String, nowMillis: Long = System.currentTimeMillis()): List<FoodProduct>? {
        val key = normalizeQuery(query) ?: return null
        val entry = entries[key] ?: return null
        if (entry.expiresAtMillis > nowMillis || entry.staleUntilMillis <= nowMillis ||
            entry.products.isEmpty()
        ) return null
        return entry.products.toList()
    }

    /** Stores only bounded, immutable snapshots; empty responses use a shorter TTL. */
    @Synchronized
    fun put(
        query: String,
        products: List<FoodProduct>,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val key = normalizeQuery(query) ?: return false
        if (products.size > 100) return false
        val snapshot = products.toList()
        val ttl = if (snapshot.isEmpty()) EMPTY_TTL_MILLIS else RESULT_TTL_MILLIS
        val expiresAt = nowMillis + ttl
        val staleUntil = if (snapshot.isEmpty()) expiresAt else expiresAt + STALE_RETENTION_MILLIS
        entries[key] = Entry(snapshot, expiresAt, staleUntil)
        while (entries.size > MAX_ENTRIES) {
            val oldestKey = entries.entries.iterator().next().key
            entries.remove(oldestKey)
        }
        return true
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    /** Exposed for deterministic regression tests and diagnostics, not for UI display. */
    @Synchronized
    internal fun size(): Int = entries.size

    private fun normalizeQuery(query: String): String? {
        val normalized = query.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)
        return normalized.takeIf { it.length in 2..120 }
    }
}
