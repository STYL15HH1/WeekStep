package com.weekstep.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DistanceEntry(val date: LocalDate, val meters: Long)
data class WeeklySummary(
    val weekStart: LocalDate,
    val currentMeters: Long,
    val previousMeters: Long,
    val targetMeters: Long,
    val remainingDays: Int,
) {
    val progressPercent: Double get() = currentMeters.toDouble() / targetMeters * 100
    val progressFraction: Float get() = (progressPercent / 100).coerceIn(0.0, 1.0).toFloat()
    val remainingMeters: Long get() = (targetMeters - currentMeters).coerceAtLeast(0)
    val exceededMeters: Long get() = (currentMeters - targetMeters).coerceAtLeast(0)
    val dailyMeters: Double get() = remainingMeters.toDouble() / remainingDays
}

object WeeklyCalculator {
    fun calculate(entries: List<DistanceEntry>, targetMeters: Long, today: LocalDate): WeeklySummary {
        require(targetMeters > 0)
        val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        fun sum(from: LocalDate, until: LocalDate) = entries
            .filter { !it.date.isBefore(from) && it.date.isBefore(until) }
            .sumOf { it.meters }
        return WeeklySummary(start, sum(start, start.plusWeeks(1)), sum(start.minusWeeks(1), start),
            targetMeters, 8 - today.dayOfWeek.value)
    }
}
