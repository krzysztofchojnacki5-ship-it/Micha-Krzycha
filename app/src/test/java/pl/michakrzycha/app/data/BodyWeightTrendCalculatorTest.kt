package pl.michakrzycha.app.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyWeightTrendCalculatorTest {
    private val today = LocalDate.of(2026, 12, 19)

    @Test
    fun regressionTrendUsesAllMeasurementsInsteadOfOnlyEndpoints() {
        val entries = listOf(
            BodyWeightEntry("a", today.minusDays(14), 90.0),
            BodyWeightEntry("b", today.minusDays(7), 89.0),
            BodyWeightEntry("c", today, 88.0),
            BodyWeightEntry("duplicate", today, 100.0)
        )

        assertEquals(-0.5, BodyWeightTrendCalculator.linearTrendWeeklyRate(entries, today.minusDays(14), today)!!, 0.0001)
    }

    @Test
    fun regressionTrendReturnsNullForInsufficientOrInvalidMeasurements() {
        assertNull(BodyWeightTrendCalculator.linearTrendWeeklyRate(emptyList(), today.minusDays(7), today))
        assertNull(
            BodyWeightTrendCalculator.linearTrendWeeklyRate(
                listOf(BodyWeightEntry("one", today, 85.0)),
                today.minusDays(7), today
            )
        )
    }

    @Test
    fun regressionTrendIsIndependentOfInputOrder() {
        val entries = listOf(
            BodyWeightEntry("late", today, 88.0),
            BodyWeightEntry("early", today.minusDays(14), 90.0),
            BodyWeightEntry("middle", today.minusDays(7), 89.0)
        )

        assertEquals(-0.5, BodyWeightTrendCalculator.linearTrendWeeklyRate(entries, today.minusDays(14), today)!!, 0.0001)
    }

    @Test
    fun classifiesTrendWithNeutralBand() {
        assertEquals(BodyWeightTrendDirection.DECREASING, BodyWeightTrendCalculator.direction(-0.2))
        assertEquals(BodyWeightTrendDirection.STABLE, BodyWeightTrendCalculator.direction(-0.1))
        assertEquals(BodyWeightTrendDirection.STABLE, BodyWeightTrendCalculator.direction(0.1))
        assertEquals(BodyWeightTrendDirection.INCREASING, BodyWeightTrendCalculator.direction(0.2))
    }

    @Test
    fun rejectsInvalidTrendInputs() {
        assertNull(BodyWeightTrendCalculator.direction(Double.NaN))
        assertNull(BodyWeightTrendCalculator.direction(Double.POSITIVE_INFINITY))
        assertNull(BodyWeightTrendCalculator.direction(0.2, -0.1))
        assertNull(BodyWeightTrendCalculator.direction(0.2, Double.NaN))
    }

    @Test
    fun averageUsesOnlyRecordedMeasurementsInsideRange() {
        val entries = listOf(
            BodyWeightEntry("old", today.minusDays(8), 90.0),
            BodyWeightEntry("a", today.minusDays(3), 89.5),
            BodyWeightEntry("b", today.minusDays(1), 89.0),
            BodyWeightEntry("future", today.plusDays(1), 88.0)
        )

        assertEquals(89.25, BodyWeightTrendCalculator.average(entries, today.minusDays(6), today)!!, 0.0001)
    }

    @Test
    fun changeUsesChronologicalFirstAndLastMeasurements() {
        val entries = listOf(
            BodyWeightEntry("later", today.minusDays(1), 88.8),
            BodyWeightEntry("earlier", today.minusDays(5), 90.0)
        )

        assertEquals(-1.2, BodyWeightTrendCalculator.change(entries, today.minusDays(6), today)!!, 0.0001)
    }

    @Test
    fun averageAndChangeAreNullWithoutEnoughMeasurements() {
        val entries = listOf(BodyWeightEntry("one", today, 85.0))

        assertEquals(85.0, BodyWeightTrendCalculator.average(entries, today, today)!!, 0.0001)
        assertNull(BodyWeightTrendCalculator.change(entries, today, today))
        assertNull(BodyWeightTrendCalculator.average(emptyList(), today.minusDays(6), today))
    }
}
