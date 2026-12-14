package com.weekstep.domain

import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

data class ActivityMetrics(val date: LocalDate, val distanceMeters: Long, val durationMillis: Long?, val caloriesKcal: Long?) {
    val averageSpeedKmh: Double? get() = durationMillis?.takeIf { it > 0 && distanceMeters > 0 }?.let { distanceMeters * 3600.0 / it }
    val paceSeconds: Long? get() = durationMillis?.takeIf { it > 0 && distanceMeters > 0 }?.let { kotlin.math.round(it.toDouble() / distanceMeters).toLong() }
    companion object {
        fun duration(text: String): Long? {
            if (!text.matches(Regex("[0-9]{1,3}:[0-5][0-9]:[0-5][0-9]"))) return null
            val parts = text.split(':').map { it.toLong() }
            return ((parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000).takeIf { it > 0 }
        }
        fun calories(text: String): Long? = text.trim().takeIf { it.matches(Regex("[0-9]{1,7}")) }?.toLongOrNull()
    }
}

data class WeeklyActivityStats(val distanceMeters: Long, val durationMillis: Long?, val caloriesKcal: Long?,
    val activityCount: Int, val activeDates: Set<LocalDate>) {
    companion object {
        fun calculate(entries: List<ActivityMetrics>, today: LocalDate): WeeklyActivityStats {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val week = entries.filter { it.date >= monday && it.date < monday.plusWeeks(1) && it.date <= today }
            fun sumKnown(values: List<Long>) = values.takeIf { it.isNotEmpty() }?.sum()
            return WeeklyActivityStats(week.sumOf { it.distanceMeters }, sumKnown(week.mapNotNull { it.durationMillis }),
                sumKnown(week.mapNotNull { it.caloriesKcal }), week.size, week.map { it.date }.toSet())
        }
    }
}
