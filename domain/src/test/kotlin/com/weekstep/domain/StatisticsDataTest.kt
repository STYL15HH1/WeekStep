package com.weekstep.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StatisticsDataTest {
    private val today = LocalDate.parse("2026-01-01")
    private val monday = LocalDate.parse("2025-12-29")
    @Test fun dailyTotalsIncludeAllEntriesAndIgnoreFutureDates() {
        val data = StatisticsData.calculate(listOf(DistanceEntry(monday, 1200), DistanceEntry(monday, 800),
            DistanceEntry(today, 3000), DistanceEntry(today.plusDays(1), 9000)), emptyList(), today)
        assertEquals(listOf(2000L, 0L, 0L, 3000L, 0L, 0L, 0L), data.days.map { it.meters })
        assertEquals(2, data.days.count { it.meters > 0 })
    }
    @Test fun eightWeeksUseHistoricalGoalsAndMarkCurrentIncomplete() {
        val data = StatisticsData.calculate(listOf(DistanceEntry(monday.minusWeeks(2), 10000),
            DistanceEntry(monday.minusWeeks(1), 10000), DistanceEntry(today, 30000)),
            listOf(GoalChange(monday.minusWeeks(7), 10000), GoalChange(monday.minusWeeks(1), 20000)), today)
        assertEquals(8, data.weeks.size)
        assertEquals(monday.minusWeeks(7), data.weeks.first().monday)
        assertTrue(data.weeks[5].achieved)
        assertFalse(data.weeks[6].achieved)
        assertEquals(20000L, data.weeks[6].goalMeters)
        assertFalse(data.weeks.last().completed)
        assertFalse(data.weeks.last().achieved)
    }
    @Test fun emptyHistoryStillHasAllBuckets() {
        val data = StatisticsData.calculate(emptyList(), emptyList(), today)
        assertEquals(7, data.days.size)
        assertTrue(data.weeks.all { it.meters == 0L && it.goalMeters == null })
    }
    @Test fun threeSuccessfulWeeksWithoutFourWeeksOfHistoryCannotSuggest() {
        val entries = (1L..3L).map { DistanceEntry(monday.minusWeeks(it), 20000) }
        assertNull(WeeklyInsights.calculate(entries, listOf(GoalChange(monday.minusWeeks(4), 20000)), today).suggestedTargetMeters)
        assertEquals(22000L, WeeklyInsights.calculate(entries + DistanceEntry(monday.minusWeeks(4), 1000), listOf(GoalChange(monday.minusWeeks(4), 20000)), today).suggestedTargetMeters)
    }
}
