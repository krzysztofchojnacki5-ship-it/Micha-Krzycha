package pl.michakrzycha.app.data

import kotlin.math.roundToInt

/**
 * Single source of truth for daily and per-meal nutrition calculations.
 * Percentages remain uncapped for reporting; only visual progress is capped by the UI.
 */
data class NutrientStatus(
    val consumed: Double,
    val target: Double
) {
    val remaining: Double get() = (target - consumed).coerceAtLeast(0.0)
    val excess: Double get() = (consumed - target).coerceAtLeast(0.0)
    val consumedPercent: Int
        get() = if (target <= 0.0) 0 else (consumed / target * 100.0).roundToInt()
    val remainingPercent: Int
        get() = if (target <= 0.0) 0 else (remaining / target * 100.0).roundToInt()
    val isOverTarget: Boolean get() = consumed > target

    fun statusText(unit: String): String =
        if (isOverTarget) {
            "Przekroczono o ${format(excess)} $unit · ${consumedPercent}% celu"
        } else {
            "Pozostało ${format(remaining)} $unit · ${remainingPercent}% celu"
        }

    private fun format(value: Double): String =
        String.format(java.util.Locale("pl", "PL"), "%.1f", value)
}

data class DailyNutritionSummary(
    val totals: NutritionTotals,
    val calories: NutrientStatus,
    val protein: NutrientStatus,
    val fat: NutrientStatus,
    val carbohydrates: NutrientStatus
)

data class MealNutritionBreakdown(
    val meal: MealType,
    val totals: NutritionTotals,
    val calorieSharePercent: Int,
    val proteinSharePercent: Int
)

object DailyNutritionCalculator {
    fun calculate(entries: List<FoodEntry>, goals: DailyGoals): DailyNutritionSummary {
        val totals = sum(entries)
        return DailyNutritionSummary(
            totals = totals,
            calories = NutrientStatus(totals.caloriesKcal, goals.caloriesKcal.toDouble()),
            protein = NutrientStatus(totals.proteinGrams, goals.proteinGrams),
            fat = NutrientStatus(totals.fatGrams, goals.fatGrams),
            carbohydrates = NutrientStatus(totals.carbohydratesGrams, goals.carbohydratesGrams)
        )
    }

    fun sum(entries: List<FoodEntry>): NutritionTotals =
        entries.fold(NutritionTotals()) { total, entry -> total + entry }

    /** Returns all meal slots, including empty ones, in the stable UI order. */
    fun breakdownByMeal(entries: List<FoodEntry>): List<MealNutritionBreakdown> {
        val dailyTotals = sum(entries)
        val totalsByMeal = entries.groupBy { it.meal }.mapValues { (_, mealEntries) -> sum(mealEntries) }
        return MealType.values().map { meal ->
            val mealTotals = totalsByMeal[meal] ?: NutritionTotals()
            MealNutritionBreakdown(
                meal = meal,
                totals = mealTotals,
                calorieSharePercent = if (dailyTotals.caloriesKcal <= 0.0) 0
                    else (mealTotals.caloriesKcal / dailyTotals.caloriesKcal * 100.0).roundToInt().coerceIn(0, 100),
                proteinSharePercent = if (dailyTotals.proteinGrams <= 0.0) 0
                    else (mealTotals.proteinGrams / dailyTotals.proteinGrams * 100.0).roundToInt().coerceIn(0, 100)
            )
        }
    }
}
