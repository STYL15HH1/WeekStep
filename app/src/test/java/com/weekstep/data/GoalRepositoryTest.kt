package com.weekstep.data

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class GoalRepositoryTest {
    @Test fun effectiveGoalUsesLatestApplicableMondayRegardlessOfListOrder() {
        val monday = LocalDate.parse("2026-10-12")
        val goals = listOf(WeeklyGoal(monday.plusWeeks(1).toEpochDay(), 30000), WeeklyGoal(monday.minusWeeks(1).toEpochDay(), 10000), WeeklyGoal(monday.toEpochDay(), 15000))
        assertEquals(15000L, GoalRepository.effectiveGoal(goals, monday.plusDays(6)))
        assertEquals(10000L, GoalRepository.effectiveGoal(goals, monday.minusDays(1)))
        assertEquals(30000L, GoalRepository.effectiveGoal(goals, monday.plusWeeks(2)))
        assertEquals(20000L, GoalRepository.effectiveGoal(goals, monday.minusWeeks(2)))
    }
}
