package com.weekstep.domain

import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

enum class GoalStatus { ACHIEVED, MISSED, IN_PROGRESS, FUTURE, UNAVAILABLE }
data class GoalWeek(val monday: LocalDate, val meters: Long, val goal: Long?, val status: GoalStatus)
data class MonthDistance(val month: Int, val meters: Long)
fun periodStats(entries: List<ActivityMetrics>, start: LocalDate, end: LocalDate): WeeklyActivityStats {
    val rows = entries.filter { it.date >= start && it.date <= end }
    fun known(values: List<Long>) = values.takeIf { it.isNotEmpty() }?.sum()
    return WeeklyActivityStats(rows.sumOf { it.distanceMeters }, known(rows.mapNotNull { it.durationMillis }),
        known(rows.mapNotNull { it.caloriesKcal }), rows.size, rows.map { it.date }.toSet())
}
data class AnnualStatistics(val months: List<MonthDistance>, val weeks: List<GoalWeek>, val stats: WeeklyActivityStats, val bestWeekMeters: Long) {
    val eligible get() = weeks.count { it.status == GoalStatus.ACHIEVED || it.status == GoalStatus.MISSED }
    val achieved get() = weeks.count { it.status == GoalStatus.ACHIEVED }
    companion object {
        fun calculate(entries: List<ActivityMetrics>, goals: List<GoalChange>, year: Int, today: LocalDate): AnnualStatistics {
            fun monday(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val past = entries.filter { it.date <= today }
            val totals = past.groupBy { monday(it.date) }.mapValues { (_, rows) -> rows.sumOf { it.distanceMeters } }
            val start = monday(LocalDate.of(year, 1, 4))
            val end = monday(LocalDate.of(year + 1, 1, 4))
            val current = monday(today)
            val weeks = generateSequence(start) { it.plusWeeks(1) }.takeWhile { it < end }.map { week ->
                val goal = goals.filter { it.monday <= week }.maxByOrNull { it.monday }?.meters
                val meters = totals[week] ?: 0
                GoalWeek(week, meters, goal, when {
                    week > current -> GoalStatus.FUTURE
                    goal == null -> GoalStatus.UNAVAILABLE
                    week == current -> GoalStatus.IN_PROGRESS
                    meters >= goal -> GoalStatus.ACHIEVED
                    else -> GoalStatus.MISSED
                })
            }.toList()
            val yearRows = past.filter { it.date.year == year }
            val monthly = yearRows.groupBy { it.date.monthValue }.mapValues { (_, rows) -> rows.sumOf { it.distanceMeters } }
            return AnnualStatistics((1..12).map { MonthDistance(it, monthly[it] ?: 0) }, weeks,
                periodStats(yearRows, LocalDate.of(year,1,1), minOf(today, LocalDate.of(year,12,31))),
                yearRows.groupBy { monday(it.date) }.values.maxOfOrNull { rows -> rows.sumOf { it.distanceMeters } } ?: 0)
        }
    }
}
