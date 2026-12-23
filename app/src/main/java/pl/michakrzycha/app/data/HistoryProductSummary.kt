package pl.michakrzycha.app.data

import java.time.LocalDate

/**
 * Aggregated product usage in a selected journal history range.
 * Amounts retain the product's declared basis (g or ml).
 */
data class HistoryProductSummary(
    val productId: String,
    val productName: String,
    val matchRank: Int,
    val total: NutritionTotals,
    val entryCount: Int,
    val daysUsed: Int,
    val totalAmount: Double,
    val averageAmount: Double,
    val medianAmount: Double,
    val smallestAmount: Double,
    val largestAmount: Double,
    val averageCaloriesPerEntry: Double,
    val averageCaloriesPerDayUsed: Double,
    val usagePercentOfRange: Int,
    val averageDaysBetweenUses: Double,
    val longestGapBetweenUses: Int,
    val daysSinceLastUsed: Int,
    val firstUsed: LocalDate,
    val lastUsed: LocalDate,
    val amountUnit: String
)

/** Fast, deterministic product aggregation for the history search screen. */
object HistoryProductSummaryCalculator {
    fun search(
        rows: List<Pair<LocalDate, FoodEntry>>,
        rawQuery: String,
        limit: Int = 10,
        daysInRange: Int? = null,
        throughDate: LocalDate? = null,
        fromDate: LocalDate? = null
    ): List<HistoryProductSummary> {
        require(daysInRange == null || daysInRange in 1..3660) {
            "History range must be between 1 and 3660 days."
        }
        require(fromDate == null || throughDate == null || !throughDate.isBefore(fromDate)) {
            "History end date must not be before its start date."
        }
        val query = FoodProductSearchRanking.normalize(rawQuery)
        if (query.length < 2) return emptyList()
        val tokens = query.split(' ').filter(String::isNotBlank)
        val safeLimit = limit.coerceIn(1, 50)

        return rows.asSequence()
            .filter { (date, _) ->
                (fromDate == null || !date.isBefore(fromDate)) &&
                    (throughDate == null || !date.isAfter(throughDate))
            }
            .filter { (_, entry) ->
                val name = FoodProductSearchRanking.normalize(entry.product.name)
                name.contains(query) || tokens.all { token ->
                    name.split(' ').any { it.startsWith(token) }
                }
            }
            .groupBy { it.second.product.id }
            .entries.mapNotNull { (productId, productRows) ->
                val first = productRows.firstOrNull() ?: return@mapNotNull null
                val normalizedName = FoodProductSearchRanking.normalize(first.second.product.name)
                val matchRank = when {
                    normalizedName == query -> 0
                    normalizedName.startsWith(query) -> 1
                    tokens.all { token -> normalizedName.split(' ').any { it.startsWith(token) } } -> 2
                    else -> 3
                }
                val amounts = productRows.map { it.second.amountGrams }
                val totalAmount = amounts.sum()
                val sortedAmounts = amounts.sorted()
                val count = productRows.size
                if (amounts.any { !it.isFinite() || it <= 0.0 }) return@mapNotNull null
                if (!totalAmount.isFinite() || count == 0) return@mapNotNull null
                val total = DailyNutritionCalculator.sum(productRows.map { it.second })
                val dates = productRows.map { it.first }
                val uniqueDates = dates.distinct().sorted()
                val usageGaps = uniqueDates.zipWithNext { previous, next ->
                    java.time.temporal.ChronoUnit.DAYS.between(previous, next).toInt()
                }
                val lastUsed = uniqueDates.lastOrNull() ?: return@mapNotNull null
                HistoryProductSummary(
                    productId = productId,
                    productName = first.second.product.name,
                    matchRank = matchRank,
                    total = total,
                    entryCount = count,
                    daysUsed = dates.distinct().size,
                    totalAmount = totalAmount,
                    averageAmount = totalAmount / count,
                    medianAmount = if (count % 2 == 1) sortedAmounts[count / 2]
                        else (sortedAmounts[count / 2 - 1] + sortedAmounts[count / 2]) / 2.0,
                    smallestAmount = sortedAmounts.first(),
                    largestAmount = sortedAmounts.last(),
                    averageCaloriesPerEntry = total.caloriesKcal / count,
                    averageCaloriesPerDayUsed = total.caloriesKcal / dates.distinct().size.coerceAtLeast(1),
                    usagePercentOfRange = daysInRange?.let {
                        (uniqueDates.size * 100.0 / it).toInt().coerceIn(0, 100)
                    } ?: 0,
                    averageDaysBetweenUses = usageGaps.average().takeIf { it.isFinite() } ?: 0.0,
                    longestGapBetweenUses = usageGaps.maxOrNull() ?: 0,
                    daysSinceLastUsed = throughDate?.let {
                        java.time.temporal.ChronoUnit.DAYS.between(lastUsed, it).toInt().coerceAtLeast(0)
                    } ?: 0,
                    firstUsed = uniqueDates.first(),
                    lastUsed = lastUsed,
                    amountUnit = if (first.second.product.nutritionBasis == NutritionBasis.MILLILITERS) "ml" else "g"
                )
            }
            .sortedWith(
                compareBy<HistoryProductSummary> { it.matchRank }
                    .thenByDescending { it.entryCount }
                    .thenByDescending { it.daysUsed }
                    .thenByDescending { it.lastUsed }
                    .thenByDescending { it.total.caloriesKcal }
                    .thenBy { it.productName.lowercase() }
            )
            .take(safeLimit)
    }
}
