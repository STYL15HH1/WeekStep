package com.weekstep.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class ActivityMetricsTest {
    @Test fun mixedSourcesUnknownMetricsAndDistinctDays() {
        val day = LocalDate.parse("2025-12-29")
        val result = WeeklyActivityStats.calculate(listOf(
            ActivityMetrics(day, 2000, 600000, null), ActivityMetrics(day, 3000, null, 100),
            ActivityMetrics(day.plusDays(6), 1000, 300000, 0), ActivityMetrics(day.plusDays(7), 9000, 900000, 900)), day.plusDays(6))
        assertEquals(6000L, result.distanceMeters)
        assertEquals(900000L, result.durationMillis)
        assertEquals(100L, result.caloriesKcal)
        assertEquals(3, result.activityCount)
        assertEquals(2, result.activeDates.size)
        assertNull(WeeklyActivityStats.calculate(emptyList(), day).caloriesKcal)
    }
    @Test fun inputAndDerivedMetrics() {
        assertEquals(2912000L, ActivityMetrics.duration("00:48:32"))
        assertNull(ActivityMetrics.duration("00:60:00"))
        assertNull(ActivityMetrics.duration("00:00:00"))
        assertEquals(6.0, ActivityMetrics(LocalDate.now(), 1000, 600000, null).averageSpeedKmh!!, 0.001)
    }
}
