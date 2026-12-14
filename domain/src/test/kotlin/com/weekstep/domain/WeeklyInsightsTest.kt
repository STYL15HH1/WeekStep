package com.weekstep.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WeeklyInsightsTest {
    private val today = LocalDate.parse("2026-01-01")
    private val monday = LocalDate.parse("2025-12-29")
    @Test fun missingHistoricalGoalCannotCreateStreakOrSuggestion() {
        val entries=(1L..4L).map { DistanceEntry(monday.minusWeeks(it),30000) }
        val unknown=WeeklyInsights.calculate(entries,emptyList(),today)
        assertEquals(0,unknown.streak)
        assertEquals(0,unknown.successfulLastFour)
        assertNull(unknown.suggestedTargetMeters)
        val recent=WeeklyInsights.calculate(entries,listOf(GoalChange(monday.minusWeeks(1),20000)),today)
        assertEquals(1,recent.streak)
        assertNull(recent.suggestedTargetMeters)
    }
    @Test fun suggestionCannotExceedSupportedGoalLimit() {
        val entries = (1L..4L).map { DistanceEntry(monday.minusWeeks(it), 1_000_000) }
        val goals = listOf(GoalChange(monday.minusWeeks(4), 1_000_000))
        assertNull(WeeklyInsights.calculate(entries, goals, today).suggestedTargetMeters)
    }
    @Test fun activeWeekDoesNotBreakCompletedStreakAndYearBoundaryWorks() {
        val entries = (1L..4L).map { DistanceEntry(monday.minusWeeks(it), 20000) }
        val result = WeeklyInsights.calculate(entries, listOf(GoalChange(monday.minusWeeks(4), 20000)), today)
        assertEquals(4, result.streak)
        assertEquals(22000L, result.suggestedTargetMeters)
        assertEquals(-20000L, result.differenceMeters)
        assertEquals(-100.0, result.differencePercent!!, 0.001)
    }
    @Test fun missingCompletedWeekBreaksStreakAndZeroPreviousHasNoPercentage() {
        val entries = listOf(DistanceEntry(monday.minusWeeks(2), 25000), DistanceEntry(monday, 2400))
        val result = WeeklyInsights.calculate(entries, emptyList(), today)
        assertEquals(0, result.streak)
        assertEquals(2400L, result.differenceMeters)
        assertNull(result.differencePercent)
        assertNull(result.suggestedTargetMeters)
    }
    @Test fun eachWeekUsesItsHistoricalGoalAndOnlyThreeOfFourRequired() {
        val entries = listOf(DistanceEntry(monday.minusWeeks(4), 10000), DistanceEntry(monday.minusWeeks(3), 10000),
            DistanceEntry(monday.minusWeeks(2), 10000), DistanceEntry(monday.minusWeeks(1), 10000))
        val goals = listOf(GoalChange(monday.minusWeeks(4), 10000), GoalChange(monday.minusWeeks(1), 20000))
        val result = WeeklyInsights.calculate(entries, goals, today)
        assertEquals(3, result.successfulLastFour)
        assertEquals(0, result.streak)
        assertEquals(22000L, result.suggestedTargetMeters)
    }
    @Test fun futureScheduledGoalDoesNotChangeCurrentRecommendation() {
        val entries = (1L..4L).map { DistanceEntry(monday.minusWeeks(it), 20000) }
        val result = WeeklyInsights.calculate(entries, listOf(GoalChange(monday.minusWeeks(4), 20000), GoalChange(monday.plusWeeks(1), 50000)), today)
        assertEquals(22000L, result.suggestedTargetMeters)
    }
    @Test fun comparisonAndRecommendationRoundingAreDeterministic() {
        val entries = (1L..4L).map { DistanceEntry(monday.minusWeeks(it), 16800) } + DistanceEntry(today, 19200)
        val result = WeeklyInsights.calculate(entries, listOf(GoalChange(monday.minusWeeks(4), 16050)), today)
        assertEquals(2400L, result.differenceMeters)
        assertEquals(14.285714, result.differencePercent!!, 0.00001)
        assertEquals(17700L, result.suggestedTargetMeters)
    }
}
