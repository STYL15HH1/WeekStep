package com.weekstep.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AnnualStatisticsTest {
    @Test fun calendarTotalsAndIsoGridHaveDifferentBoundaries() {
        val entries = listOf(ActivityMetrics(LocalDate.parse("2025-12-29"), 1000, null, null), ActivityMetrics(LocalDate.parse("2026-01-01"), 2000, 60000, 0))
        val data = AnnualStatistics.calculate(entries, listOf(GoalChange(LocalDate.parse("2025-12-29"), 2500)), 2026, LocalDate.parse("2027-01-10"))
        assertEquals(53, data.weeks.size)
        assertEquals(2000L, data.stats.distanceMeters)
        assertEquals(3000L, data.weeks.first().meters)
        assertEquals(GoalStatus.ACHIEVED, data.weeks.first().status)
        assertEquals(60000L, data.stats.durationMillis)
        assertEquals(0L, data.stats.caloriesKcal)
    }
    @Test fun unknownGoalsAndCurrentFutureWeeksAreNotFailures() {
        val data = AnnualStatistics.calculate(emptyList(), listOf(GoalChange(LocalDate.parse("2026-10-12"), 20000)), 2026, LocalDate.parse("2026-10-20"))
        assertEquals(GoalStatus.UNAVAILABLE, data.weeks.first().status)
        assertEquals(1, data.eligible)
        assertEquals(0, data.achieved)
        assertEquals(1, data.weeks.count { it.status == GoalStatus.IN_PROGRESS })
        assertTrue(data.weeks.any { it.status == GoalStatus.FUTURE })
        assertNull(data.stats.durationMillis)
        assertNull(data.stats.caloriesKcal)
        assertEquals(12, data.months.size)
        assertEquals(52, AnnualStatistics.calculate(emptyList(), emptyList(), 2025, LocalDate.parse("2026-10-20")).weeks.size)
    }
    @Test fun periodMetricsPreserveUnknownAndIgnoreFuture() {
        val today=LocalDate.parse("2026-10-20")
        val stats=periodStats(listOf(ActivityMetrics(today,1000,null,null), ActivityMetrics(today.plusDays(1),9000,1000,10)), today.minusDays(7),today)
        assertEquals(1000L,stats.distanceMeters)
        assertNull(stats.durationMillis)
    }
}
