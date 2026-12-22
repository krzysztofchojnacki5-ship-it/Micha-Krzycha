package pl.michakrzycha.app.data

/**
 * Estimates dietary potassium and sodium from logged food records.
 * Null nutrient values remain unknown; they are never treated as zero.
 */
data class DailyMineralSummary(
    val potassiumMg: Double?,
    val sodiumMg: Double?,
    val saltEquivalentGrams: Double?,
    val potassiumToSodiumMassRatio: Double?,
    val entriesWithPotassium: Int,
    val entriesWithSodium: Int,
    val totalEntries: Int
) {
    val potassiumCoveragePercent: Int
        get() = if (totalEntries == 0) 0 else (entriesWithPotassium * 100.0 / totalEntries).toInt()
    val sodiumCoveragePercent: Int
        get() = if (totalEntries == 0) 0 else (entriesWithSodium * 100.0 / totalEntries).toInt()
}

object DailyMineralCalculator {
    const val POTASSIUM_REFERENCE_MG = 3510.0
    const val SODIUM_MAXIMUM_MG = 2000.0
    const val SALT_MAXIMUM_GRAMS = 5.0

    fun calculate(entries: List<FoodEntry>): DailyMineralSummary {
        var potassium = 0.0
        var sodium = 0.0
        var potassiumCount = 0
        var sodiumCount = 0

        entries.forEach { entry ->
            val profile = entry.product.nutrientProfile
            val factor = entry.amountGrams / 100.0
            profile.potassiumMg?.let {
                potassium += it * factor
                potassiumCount++
            }
            profile.sodiumMg?.let {
                sodium += it * factor
                sodiumCount++
            }
        }

        val potassiumTotal = potassium.takeIf { potassiumCount > 0 }
        val sodiumTotal = sodium.takeIf { sodiumCount > 0 }
        return DailyMineralSummary(
            potassiumMg = potassiumTotal,
            sodiumMg = sodiumTotal,
            saltEquivalentGrams = sodiumTotal?.let { it * 2.5 / 1000.0 },
            potassiumToSodiumMassRatio = if (potassiumTotal != null && sodiumTotal != null && sodiumTotal > 0.0)
                potassiumTotal / sodiumTotal else null,
            entriesWithPotassium = potassiumCount,
            entriesWithSodium = sodiumCount,
            totalEntries = entries.size
        )
    }
}
