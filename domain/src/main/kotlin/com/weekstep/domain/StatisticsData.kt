package com.weekstep.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class DayDistance(val date: LocalDate, val meters: Long)
data class WeekDistance(val monday: LocalDate, val meters: Long, val goalMeters: Long?, val completed: Boolean) {
    val achieved: Boolean get() = completed && goalMeters != null && meters >= goalMeters
}
data class StatisticsData(val days: List<DayDistance>, val weeks: List<WeekDistance>) {
    companion object {
        fun calculate(entries: List<DistanceEntry>, goals: List<GoalChange>, today: LocalDate): StatisticsData {
            fun monday(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val start = monday(today)
            val past = entries.filter { it.date <= today }
            val daily = past.groupBy { it.date }.mapValues { (_, rows) -> rows.sumOf { it.meters } }
            val weekly = past.groupBy { monday(it.date) }.mapValues { (_, rows) -> rows.sumOf { it.meters } }
            return StatisticsData((0L..6L).map { DayDistance(start.plusDays(it), daily[start.plusDays(it)] ?: 0) },
                (7L downTo 0L).map { offset ->
                    val week = start.minusWeeks(offset)
                    WeekDistance(week, weekly[week] ?: 0,
                        goals.filter { it.monday <= week }.maxByOrNull { it.monday }?.meters, offset > 0)
                })
        }
    }
}
