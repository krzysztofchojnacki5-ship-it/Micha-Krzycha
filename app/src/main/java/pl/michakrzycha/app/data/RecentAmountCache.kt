package pl.michakrzycha.app.data

/** In-memory layer for recent portions; database reads only fill missing product IDs. */
object RecentAmountCache {
    fun merge(current: Map<String, Double>, fetched: Map<String, Double>): Map<String, Double> =
        current.toMutableMap().apply {
            fetched.forEach { (id, amount) ->
                if (id.isNotBlank() && amount.isFinite() && amount > 0.0 && amount <= 100000.0) {
                    putIfAbsent(id, amount)
                }
            }
        }

    fun remember(current: Map<String, Double>, productId: String, amount: Double): Map<String, Double> {
        if (productId.isBlank() || !amount.isFinite() || amount <= 0.0 || amount > 100000.0) return current
        return current + (productId to amount)
    }

    fun missingIds(requestedIds: List<String>, cached: Map<String, Double>): List<String> =
        requestedIds.asSequence().filter(String::isNotBlank).distinct()
            .filterNot(cached::containsKey).toList()

    fun resolve(productId: String, cached: Map<String, Double>): Double? =
        cached[productId]?.takeIf { it.isFinite() && it > 0.0 && it <= 100000.0 }
}
