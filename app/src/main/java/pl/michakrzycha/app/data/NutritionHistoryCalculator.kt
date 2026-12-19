package pl.michakrzycha.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One calendar day's nutrition, including days with no journal entries. */
data class DailyHistoryPoint(
    val date: LocalDate,
    val totals: NutritionTotals
)

data class NutritionHistorySummary(
    val points: List<DailyHistoryPoint>,
    val average: NutritionTotals,
    val total: NutritionTotals,
    val daysAtOrAboveCalorieTarget: Int,
    val daysWithEntries: Int,
    val bestCalorieDay: DailyHistoryPoint?
)

/**
 * Builds a continuous date series so averages and charts do not silently omit
 * days on which the user recorded no food.
 */
object NutritionHistoryCalculator {
    fun summarize(
        entriesByDate: Map<LocalDate, List<FoodEntry>>,
        from: LocalDate,
        through: LocalDate,
        goals: DailyGoals
    ): NutritionHistorySummary {
        require(!through.isBefore(from)) { "End date must not be before start date." }

        val dayCount = ChronoUnit.DAYS.between(from, through).toInt() + 1
        val points = (0 until dayCount).map { offset ->
            val date = from.plusDays(offset.toLong())
            DailyHistoryPoint(date, DailyNutritionCalculator.sum(entriesByDate[date].orEmpty()))
        }
        val total = points.fold(NutritionTotals()) { acc, point ->
            NutritionTotals(
                acc.caloriesKcal + point.totals.caloriesKcal,
                acc.proteinGrams + point.totals.proteinGrams,
                acc.fatGrams + point.totals.fatGrams,
                acc.carbohydratesGrams + point.totals.carbohydratesGrams
            )
        }
        val divisor = points.size.coerceAtLeast(1).toDouble()
        val average = NutritionTotals(
            total.caloriesKcal / divisor,
            total.proteinGrams / divisor,
            total.fatGrams / divisor,
            total.carbohydratesGrams / divisor
        )
        val recorded = points.filter { entriesByDate[it.date].orEmpty().isNotEmpty() }
        return NutritionHistorySummary(
            points = points,
            average = average,
            total = total,
            daysAtOrAboveCalorieTarget = points.count { it.totals.caloriesKcal >= goals.caloriesKcal },
            daysWithEntries = recorded.size,
            bestCalorieDay = recorded.maxByOrNull { it.totals.caloriesKcal }
        )
    }
}
