package com.weekstep.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WeeklyCalculatorTest {
    private val monday = LocalDate.parse("2025-12-29")
    @Test fun isoWeekCrossesYearAndExcludesOutsideDates() {
        val entries = listOf(-8L, -7L, -1L, 0L, 6L, 7L).map { DistanceEntry(monday.plusDays(it), 1000) }
        val result = WeeklyCalculator.calculate(entries, 5000, monday.plusDays(6))
        assertEquals(monday, result.weekStart)
        assertEquals(2000L, result.currentMeters)
        assertEquals(2000L, result.previousMeters)
        assertEquals(40.0, result.progressPercent, 0.001)
        assertEquals(3000L, result.remainingMeters)
        assertEquals(0L, result.exceededMeters)
    }
    @Test fun mondayResetsAndSundayIsIncluded() {
        val result = WeeklyCalculator.calculate(listOf(DistanceEntry(monday.minusDays(1), 4000)), 10000, monday)
        assertEquals(0L, result.currentMeters)
        assertEquals(4000L, result.previousMeters)
        assertEquals(7, result.remainingDays)
    }
    @Test fun overGoalKeepsPercentageButClampsBar() {
        val result = WeeklyCalculator.calculate(listOf(DistanceEntry(monday, 12000)), 10000, monday)
        assertEquals(120.0, result.progressPercent, 0.001)
        assertEquals(1f, result.progressFraction)
        assertEquals(2000L, result.exceededMeters)
        assertEquals(0L, result.remainingMeters)
        assertEquals(0.0, result.dailyMeters, 0.001)
    }
    @Test fun motivationIncludesToday() {
        assertEquals(1000.0, WeeklyCalculator.calculate(emptyList(), 7000, monday).dailyMeters, 0.001)
        assertEquals(7000.0, WeeklyCalculator.calculate(emptyList(), 7000, monday.plusDays(6)).dailyMeters, 0.001)
    }
    @Test(expected = IllegalArgumentException::class) fun invalidGoalRejected() {
        WeeklyCalculator.calculate(emptyList(), 0, monday)
    }
    @Test fun distanceValidationIsExact() {
        assertEquals(1234L, InputValidator.distanceMeters("1.234"))
        assertEquals(1500L, InputValidator.distanceMeters("1,5"))
        listOf("0", "-1", "NaN", "Infinity", "1e3", "1.2345", "", "1001").forEach {
            assertNull("Must reject $it", InputValidator.distanceMeters(it))
        }
    }
    @Test fun dateValidationRejectsFutureAndInvalidDates() {
        assertEquals(monday, InputValidator.activityDate("2025-12-29", monday))
        assertNull(InputValidator.activityDate("2025-12-30", monday))
        assertNull(InputValidator.activityDate("2025-02-30", monday))
    }
}
