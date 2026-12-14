package com.weekstep.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WeekStepDatabase::class.java).build()
    @After fun close() = db.close()
    @Test fun insertEditDeleteRoundTrip() = runTest {
        val repo = ActivityRepository(db.dao())
        val today = LocalDate.parse("2026-10-15")
        repo.save(ActivityEntry(type = "WALKING", distanceMeters = 1250, epochDay = today.toEpochDay()), today)
        val entry = db.dao().activities().single()
        assertTrue(entry.id > 0)
        repo.save(entry.copy(type = "RUNNING", distanceMeters = 4200), today)
        assertEquals(4200L, db.dao().activities().single().distanceMeters)
        repo.delete(entry.id)
        assertTrue(db.dao().activities().isEmpty())
    }
    @Test fun goalUpsertPreservesEarlierWeek() = runTest {
        val repo = GoalRepository(db.dao())
        val monday = LocalDate.parse("2026-10-12")
        repo.setGoal(10000, monday.minusWeeks(1))
        repo.setGoal(15000, monday)
        repo.setGoal(20000, monday.plusDays(2))
        val goals = db.dao().goals()
        assertEquals(2, goals.size)
        assertEquals(10000L, GoalRepository.effectiveGoal(goals, monday.minusDays(1)))
        assertEquals(20000L, GoalRepository.effectiveGoal(goals, monday.plusWeeks(1)))
    }
    @Test fun acceptedNextWeekGoalDoesNotChangeCurrentOrHistoricalTargets() = runTest {
        val repo = GoalRepository(db.dao())
        val today = LocalDate.parse("2026-12-31")
        repo.setGoal(10000, today.minusWeeks(1))
        repo.setGoal(20000, today)
        repo.setNextWeekGoal(22000, today)
        repo.setNextWeekGoal(22000, today)
        val goals = db.dao().goals()
        assertEquals(3, goals.size)
        assertEquals(10000L, GoalRepository.effectiveGoal(goals, today.minusWeeks(1)))
        assertEquals(20000L, GoalRepository.effectiveGoal(goals, today))
        assertEquals(22000L, GoalRepository.effectiveGoal(goals, LocalDate.parse("2027-01-04")))
    }
}
