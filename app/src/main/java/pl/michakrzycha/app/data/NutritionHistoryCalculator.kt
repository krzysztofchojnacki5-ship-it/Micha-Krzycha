package pl.michakrzycha.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** One calendar day's nutrition, including days with no journal entries. */
data class DailyHistoryPoint(
    val date: LocalDate,
    val totals: NutritionTotals,
    val hasEntries: Boolean = false
)

data class NutritionHistorySummary(
    val points: List<DailyHistoryPoint>,
    val average: NutritionTotals,
    val total: NutritionTotals,
    val daysAtOrAboveCalorieTarget: Int,
    val daysWithEntries: Int,
    val bestCalorieDay: DailyHistoryPoint?,
    val calorieTargetKcal: Double = 0.0,
    val proteinTargetGrams: Double = 0.0
) {
    /** Average intake across days that actually contain at least one journal entry. */
    val averageOnRecordedDays: NutritionTotals
        get() {
            val recorded = points.filter { it.hasEntries }
            if (recorded.isEmpty()) return NutritionTotals()
            val sum = recorded.fold(NutritionTotals()) { acc, point ->
                NutritionTotals(
                    acc.caloriesKcal + point.totals.caloriesKcal,
                    acc.proteinGrams + point.totals.proteinGrams,
                    acc.fatGrams + point.totals.fatGrams,
                    acc.carbohydratesGrams + point.totals.carbohydratesGrams
                )
            }
            return NutritionTotals(
                sum.caloriesKcal / recorded.size,
                sum.proteinGrams / recorded.size,
                sum.fatGrams / recorded.size,
                sum.carbohydratesGrams / recorded.size
            )
        }

    /** Number of logged days on which the protein goal was reached. */
    val daysAtOrAboveProteinTarget: Int
        get() = if (proteinTargetGrams <= 0.0) 0 else points.count {
            it.hasEntries && it.totals.proteinGrams >= proteinTargetGrams
        }

    val proteinGoalHitPercentOfRecordedDays: Int?
        get() = if (daysWithEntries == 0 || proteinTargetGrams <= 0.0) null
        else (daysAtOrAboveProteinTarget.toDouble() / daysWithEntries * 100.0).roundToInt().coerceIn(0, 100)

    val daysWithoutEntries: Int
        get() = (points.size - daysWithEntries).coerceAtLeast(0)

    /** Share of recorded days that reached the calorie target; null when nothing was logged. */
    val calorieGoalHitPercentOfRecordedDays: Int?
        get() = if (daysWithEntries == 0) null
        else (daysAtOrAboveCalorieTarget.toDouble() / daysWithEntries * 100.0)
            .roundToInt().coerceIn(0, 100)

    /** Recorded days whose intake was within ±10% of the daily calorie target. */
    val daysNearCalorieTarget: Int
        get() = points.count { point ->
            point.hasEntries &&
                point.totals.caloriesKcal >= 0.9 * calorieTargetKcal &&
                point.totals.caloriesKcal <= 1.1 * calorieTargetKcal
        }

    /** Longest consecutive run of days with at least one journal entry. */
    val longestLoggingStreak: Int
        get() {
            var current = 0
            var longest = 0
            points.forEach { point ->
                if (point.hasEntries) {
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
                if (!point.hasEntries) break
                streak++
            }
            return streak
        }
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
        val points = (0 until dayCountLong.toInt()).map { offset ->
            val date = from.plusDays(offset.toLong())
            val dayEntries = entriesByDate[date].orEmpty()
            DailyHistoryPoint(date, DailyNutritionCalculator.sum(dayEntries), dayEntries.isNotEmpty())
        }
        val total = points.fold(NutritionTotals()) { acc, point ->
            NutritionTotals(
                acc.caloriesKcal + point.totals.caloriesKcal,
                acc.proteinGrams + point.totals.proteinGrams,
                acc.fatGrams + point.totals.fatGrams,
                acc.carbohydratesGrams + point.totals.carbohydratesGrams
            )
        }
        val average = NutritionTotals(
            total.caloriesKcal / points.size,
            total.proteinGrams / points.size,
            total.fatGrams / points.size,
            total.carbohydratesGrams / points.size
        )
        val recorded = points.filter { it.hasEntries }
        return NutritionHistorySummary(
            points = points,
            average = average,
            total = total,
            daysAtOrAboveCalorieTarget = recorded.count { it.totals.caloriesKcal >= goals.caloriesKcal },
            daysWithEntries = recorded.size,
            bestCalorieDay = recorded.maxByOrNull { it.totals.caloriesKcal },
            calorieTargetKcal = goals.caloriesKcal.toDouble(),
            proteinTargetGrams = goals.proteinGrams
        )
    }
}
