package pl.michakrzycha.app.data

/**
 * Splits quick meal suggestions into at most two balanced rows.
 * The order is preserved so popularity ranking remains visible left-to-right.
 */
object QuickMealSuggestionRows {
    fun <T> split(items: List<T>): List<List<T>> {
        if (items.isEmpty()) return emptyList()
        if (items.size <= 5) return listOf(items.toList())
        val firstRowSize = ((items.size + 1) / 2).coerceAtLeast(1)
        return items.chunked(firstRowSize).take(2)
    }
}
