package com.weekstep.data

import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

class ActivityRepository(private val dao: WeekStepDao) {
    val entries = dao.observeActivities()
    suspend fun save(entry: ActivityEntry, today: LocalDate = LocalDate.now()) {
        require(entry.type in setOf("RUNNING", "WALKING"))
        require(entry.distanceMeters in 1..1_000_000)
        require(entry.durationMillis == null || entry.durationMillis in 1..3_599_999_000L)
        require(entry.caloriesKcal == null || entry.caloriesKcal in 0..9_999_999L)
        require(entry.epochDay <= today.toEpochDay())
        if (entry.id == 0L) dao.insert(entry) else check(dao.update(entry.copy(portableId = checkNotNull(dao.activity(entry.id)).portableId)) == 1) { "Activity no longer exists" }
    }
    suspend fun delete(id: Long) { check(dao.delete(id) == 1) { "Activity no longer exists" } }
}

class GoalRepository(private val dao: WeekStepDao) {
    val goals = dao.observeGoals()
    suspend fun setGoal(meters: Long, today: LocalDate = LocalDate.now()) {
        require(meters in 1..1_000_000)
        dao.setGoal(WeeklyGoal(weekStart(today).toEpochDay(), meters))
    }
    suspend fun setNextWeekGoal(meters: Long, today: LocalDate = LocalDate.now()) {
        require(meters in 1..1_000_000)
        dao.setGoal(WeeklyGoal(weekStart(today).plusWeeks(1).toEpochDay(), meters))
    }
    companion object {
        const val DEFAULT_METERS = 20_000L
        fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        fun effectiveGoal(goals: List<WeeklyGoal>, date: LocalDate): Long = goals
            .filter { it.weekStartEpochDay <= weekStart(date).toEpochDay() }
            .maxByOrNull { it.weekStartEpochDay }?.targetMeters ?: DEFAULT_METERS
    }
}
