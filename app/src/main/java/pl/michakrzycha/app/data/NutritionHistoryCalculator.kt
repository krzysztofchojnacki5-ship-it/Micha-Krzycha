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
) {
    /** Calendar days in the selected range that contain no journal entries. */
    val daysWithoutEntries: Int
        get() = (points.size - daysWithEntries).coerceAtLeast(0)

    /** Share of recorded days that reached the calorie target; null when nothing was logged. */
    val calorieGoalHitPercentOfRecordedDays: Int?
        get() = if (daysWithEntries == 0) null
        else (daysAtOrAboveCalorieTarget.toDouble() / daysWithEntries * 100.0)
            .toInt().coerceIn(0, 100)

    /** Recorded days whose intake was within ±10% of the daily calorie target. */
    val daysNearCalorieTarget: Int
        get() = points.count { point ->
            val calories = point.totals.caloriesKcal
            point.totalsHasEntries() && calories >= 0.9 * calorieTargetForInsight &&
                calories <= 1.1 * calorieTargetForInsight
        }

    /** Longest consecutive run of days with at least one journal entry. */
    val longestLoggingStreak: Int
        get() {
            var current = 0
            var longest = 0
            points.forEach { point ->
                if (point.totalsHasEntries()) {
                    current++
                    if (current > longest) longest = current
                } else current = 0
            }
            return longest
        }

    /** Consecutive recorded days ending on the last day of the selected range. */
    val endingLoggingStreak: Int
        get() {
            var streak = 0
            for (point in points.asReversed()) {
                if (!point.totalsHasEntries()) break
                streak++
            }
            return streak
        }

    // The target is attached by the calculator through this private insight value.
    internal var calorieTargetForInsight: Double = 0.0

    private fun DailyHistoryPoint.totalsHasEntries(): Boolean =
        totals.caloriesKcal > 0.0 || totals.proteinGrams > 0.0 ||
            totals.fatGrams > 0.0 || totals.carbohydratesGrams > 0.0
}

/**
 * Builds a continuous date series so averages and charts do not silently omit
 * days on which the user recorded no food.
 */
object NutritionHistoryCalculator {
    private const val MAX_HISTORY_DAYS = 3660

    fun summarize(
        entriesByDate: Map<LocalDate, List<FoodEntry>>,
        from: LocalDate,
        through: LocalDate,
        goals: DailyGoals
    ): NutritionHistorySummary {
        require(!through.isBefore(from)) { "End date must not be before start date." }
        require(goals.isValid()) { "Daily nutrition goals must be valid." }

        val dayCountLong = ChronoUnit.DAYS.between(from, through) + 1
        require(dayCountLong in 1..MAX_HISTORY_DAYS.toLong()) {
            "History range must not exceed $MAX_HISTORY_DAYS days."
        }
        val dayCount = dayCountLong.toInt()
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
        val divisor = points.size.toDouble()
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
            daysAtOrAboveCalorieTarget = recorded.count { it.totals.caloriesKcal >= goals.caloriesKcal },
            daysWithEntries = recorded.size,
            bestCalorieDay = recorded.maxByOrNull { it.totals.caloriesKcal }
        ).apply {
            calorieTargetForInsight = goals.caloriesKcal.toDouble()
        }
    }
}
