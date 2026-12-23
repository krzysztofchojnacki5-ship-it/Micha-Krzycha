package pl.michakrzycha.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A dated body-weight measurement in kilograms. */
data class BodyWeightEntry(
    val id: String,
    val date: LocalDate,
    val weightKg: Double
) {
    fun isValid(): Boolean = id.isNotBlank() &&
        weightKg.isFinite() && weightKg in 25.0..350.0
}

enum class BodyWeightTrendDirection { DECREASING, STABLE, INCREASING }

/** Calculates statistics from real measurements, never treating missing days as zero. */
data class BodyWeightRollingMedian(
    val date: LocalDate,
    val medianKg: Double,
    val measurementCount: Int
)

object BodyWeightTrendCalculator {
    /** Classifies a weekly trend without overreacting to changes smaller than the threshold. */
    fun direction(weeklyRateKg: Double, neutralBandKgPerWeek: Double = 0.1): BodyWeightTrendDirection? {
        if (!weeklyRateKg.isFinite() || !neutralBandKgPerWeek.isFinite() || neutralBandKgPerWeek < 0.0) return null
        return when {
            weeklyRateKg < -neutralBandKgPerWeek -> BodyWeightTrendDirection.DECREASING
            weeklyRateKg > neutralBandKgPerWeek -> BodyWeightTrendDirection.INCREASING
            else -> BodyWeightTrendDirection.STABLE
        }
    }

    private fun values(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): List<BodyWeightEntry> {
        require(!through.isBefore(from)) { "End date must not be before start date." }
        return entries.filter { it.date in from..through && it.isValid() }
            .distinctBy { it.date }
            .sortedBy { it.date }
    }

    fun average(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? =
        values(entries, from, through).map { it.weightKg }.takeIf { it.isNotEmpty() }?.average()

    /** Median is less sensitive than the mean to one unusually high or low measurement. */
    fun median(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        val weights = values(entries, from, through).map { it.weightKg }.sorted()
        if (weights.isEmpty()) return null
        val middle = weights.size / 2
        return if (weights.size % 2 == 1) weights[middle]
        else (weights[middle - 1] + weights[middle]) / 2.0
    }

    fun minimum(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? =
        values(entries, from, through).minOfOrNull { it.weightKg }

    fun maximum(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? =
        values(entries, from, through).maxOfOrNull { it.weightKg }

    fun measurementCount(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Int =
        values(entries, from, through).size

    /** Mean number of calendar days between distinct measurement dates. */
    fun averageIntervalDays(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        val dates = values(entries, from, through).map { it.date }
        if (dates.size < 2) return null
        val intervals = dates.zipWithNext { first, second ->
            ChronoUnit.DAYS.between(first, second).toDouble()
        }
        return intervals.average().takeIf { it.isFinite() && it > 0.0 }
    }

    fun change(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        val ordered = values(entries, from, through)
        if (ordered.size < 2) return null
        return ordered.last().weightKg - ordered.first().weightKg
    }

    /**
     * Least-squares weekly trend across all recorded measurements in the range.
     * Unlike endpoint pace, this is less sensitive to one unusually high or low reading.
     */
    fun linearTrendWeeklyRate(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        val ordered = values(entries, from, through)
        if (ordered.size < 2) return null
        val origin = ordered.first().date.toEpochDay().toDouble()
        val x = ordered.map { it.date.toEpochDay().toDouble() - origin }
        val y = ordered.map { it.weightKg }
        val meanX = x.average()
        val meanY = y.average()
        val denominator = x.sumOf { (it - meanX) * (it - meanX) }
        if (!denominator.isFinite() || denominator <= 0.0) return null
        val slopePerDay = x.indices.sumOf { (x[it] - meanX) * (y[it] - meanY) } / denominator
        return (slopePerDay * 7.0).takeIf { it.isFinite() }
    }

    /**
     * Produces a trailing-window median for each measurement date in the selected range.
     * Empty calendar days are not fabricated; each point reports how many real readings
     * contributed to its median.
     */
    fun rollingMedianSeries(
        entries: List<BodyWeightEntry>,
        from: LocalDate,
        through: LocalDate,
        windowDays: Int = 7
    ): List<BodyWeightRollingMedian> {
        require(windowDays in 1..3660) { "Window must be between 1 and 3660 days." }
        val ordered = values(entries, from, through)
        return ordered.map { current ->
            val trailingStart = current.date.minusDays((windowDays - 1).toLong())
            val windowStart = if (trailingStart.isBefore(from)) from else trailingStart
            val windowValues = values(entries, windowStart, current.date).map { it.weightKg }.sorted()
            val middle = windowValues.size / 2
            val median = if (windowValues.size % 2 == 1) windowValues[middle]
                else (windowValues[middle - 1] + windowValues[middle]) / 2.0
            BodyWeightRollingMedian(current.date, median, windowValues.size)
        }
    }

    /** Median of real measurements in the trailing window ending on the selected date. */
    fun rollingMedian(
        entries: List<BodyWeightEntry>,
        through: LocalDate,
        windowDays: Int = 7
    ): Double? {
        require(windowDays in 1..3660) { "Window must be between 1 and 3660 days." }
        val from = through.minusDays((windowDays - 1).toLong())
        return median(entries, from, through)
    }

    /** Observed weekly pace between the first and last real measurements in the range. */
    fun weeklyRate(entries: List<BodyWeightEntry>, from: LocalDate, through: LocalDate): Double? {
        val ordered = values(entries, from, through)
        if (ordered.size < 2) return null
        val elapsedDays = ChronoUnit.DAYS.between(ordered.first().date, ordered.last().date)
        if (elapsedDays <= 0) return null
        return (ordered.last().weightKg - ordered.first().weightKg) * 7.0 / elapsedDays
    }
}
