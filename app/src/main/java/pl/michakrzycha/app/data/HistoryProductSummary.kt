package pl.michakrzycha.app.data

import java.time.LocalDate

/**
 * Aggregated product usage in a selected journal history range.
 * Amounts retain the product's declared basis (g or ml).
 */
data class HistoryProductSummary(
    val productId: String,
    val productName: String,
    val total: NutritionTotals,
    val entryCount: Int,
    val daysUsed: Int,
    val totalAmount: Double,
    val averageAmount: Double,
    val averageCaloriesPerEntry: Double,
    val firstUsed: LocalDate,
    val lastUsed: LocalDate,
    val amountUnit: String
)

/** Fast, deterministic product aggregation for the history search screen. */
object HistoryProductSummaryCalculator {
    fun search(
        rows: List<Pair<LocalDate, FoodEntry>>,
        rawQuery: String,
        limit: Int = 10
    ): List<HistoryProductSummary> {
        val query = FoodProductSearchRanking.normalize(rawQuery)
        if (query.length < 2) return emptyList()
        val tokens = query.split(' ').filter(String::isNotBlank)
        val safeLimit = limit.coerceIn(1, 50)

        return rows.asSequence()
            .filter { (_, entry) ->
                val name = FoodProductSearchRanking.normalize(entry.product.name)
                name.contains(query) || tokens.all { token ->
                    name.split(' ').any { it.startsWith(token) }
                }
            }
            .groupBy { it.second.product.id }
            .entries.mapNotNull { (productId, productRows) ->
                val first = productRows.firstOrNull() ?: return@mapNotNull null
                val amounts = productRows.map { it.second.amountGrams }
                val totalAmount = amounts.sum()
                val count = productRows.size
                if (!totalAmount.isFinite() || count == 0) return@mapNotNull null
                val total = DailyNutritionCalculator.sum(productRows.map { it.second })
                val dates = productRows.map { it.first }
                HistoryProductSummary(
                    productId = productId,
                    productName = first.second.product.name,
                    total = total,
                    entryCount = count,
                    daysUsed = dates.distinct().size,
                    totalAmount = totalAmount,
                    averageAmount = totalAmount / count,
                    averageCaloriesPerEntry = total.caloriesKcal / count,
                    firstUsed = dates.minOrNull() ?: return@mapNotNull null,
                    lastUsed = dates.maxOrNull() ?: return@mapNotNull null,
                    amountUnit = if (first.second.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                )
            }
            .sortedWith(
                compareByDescending<HistoryProductSummary> { it.entryCount }
                    .thenByDescending { it.daysUsed }
                    .thenByDescending { it.total.caloriesKcal }
                    .thenBy { it.productName.lowercase() }
            )
            .take(safeLimit)
    }
}
