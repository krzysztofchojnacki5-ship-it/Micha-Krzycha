package pl.michakrzycha.app.data

import java.time.LocalDate

/** A dated body-weight measurement in kilograms. */
data class BodyWeightEntry(
    val id: String,
    val date: LocalDate,
    val weightKg: Double
) {
    fun isValid(): Boolean = id.isNotBlank() &&
        weightKg.isFinite() && weightKg in 25.0..350.0
}

/** Calculates a simple mean from recorded measurements, never treating missing days as zero. */
object BodyWeightTrendCalculator {
    fun average(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        require(!through.isBefore(from)) { "End date must not be before start date." }
        val values = entries.filter { it.date in from..through && it.isValid() }.map { it.weightKg }
        return values.takeIf { it.isNotEmpty() }?.average()
    }

    fun change(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        require(!through.isBefore(from)) { "End date must not be before start date." }
        val ordered = entries.filter { it.date in from..through && it.isValid() }
            .sortedBy { it.date }
        if (ordered.size < 2) return null
        return ordered.last().weightKg - ordered.first().weightKg
    }

    /** Observed weekly pace between the first and last real measurements in the range. */
    fun weeklyRate(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        require(!through.isBefore(from)) { "End date must not be before start date." }
        val ordered = entries.filter { it.date in from..through && it.isValid() }
            .sortedBy { it.date }
        if (ordered.size < 2) return null
        val elapsedDays = java.time.temporal.ChronoUnit.DAYS.between(ordered.first().date, ordered.last().date)
        if (elapsedDays <= 0) return null
        return (ordered.last().weightKg - ordered.first().weightKg) * 7.0 / elapsedDays
    }
}
