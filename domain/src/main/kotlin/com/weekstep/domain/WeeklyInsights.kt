package com.weekstep.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class GoalChange(val monday: LocalDate, val meters: Long)
data class WeeklyInsights(
    val differenceMeters: Long,
    val differencePercent: Double?,
    val streak: Int,
    val successfulLastFour: Int,
    val suggestedTargetMeters: Long?,
) {
    companion object {
        fun calculate(entries: List<DistanceEntry>, goals: List<GoalChange>, today: LocalDate): WeeklyInsights {
            require(goals.all { it.meters in 1..1_000_000 })
            fun monday(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val start = monday(today)
            val past = entries.filter { it.date <= today }
            val totals = past.groupBy { monday(it.date) }.mapValues { (_, rows) -> rows.sumOf { it.meters } }
            fun goal(week: LocalDate) = goals.filter { !it.monday.isAfter(week) }.maxByOrNull { it.monday }?.meters
            fun completed(week: LocalDate) = goal(week)?.let { (totals[week] ?: 0) >= it } == true
            var streak = 0
            var week = start.minusWeeks(1)
            while (completed(week)) { streak++; week = week.minusWeeks(1) }
            val successes = (1L..4L).count { completed(start.minusWeeks(it)) }
            val current = totals[start] ?: 0
            val previous = totals[start.minusWeeks(1)] ?: 0
            val delta = current - previous
            val currentGoal = goal(start) ?: 20_000L
            // 10% increase rounded upwards to a practical 100 m increment, with integer arithmetic.
            val suggestion = ((currentGoal * 11 + 999) / 1000 * 100).coerceAtMost(1_000_000)
                .takeIf { successes >= 3 && it > currentGoal &&
                    past.minOfOrNull { monday(it.date) }?.let { first -> first <= start.minusWeeks(4) } == true }
            return WeeklyInsights(delta, if (previous > 0) delta.toDouble() / previous * 100 else null,
                streak, successes, suggestion)
        }
    }
}
