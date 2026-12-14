package com.weekstep.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.weekstep.MainActivity
import com.weekstep.WeekStepApplication
import com.weekstep.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class GoalSuggestionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun explicitAcceptanceSchedulesNextMondayOnly() {
        val container = (compose.activity.application as WeekStepApplication).container
        val original = runBlocking { container.preferences.settings.first() }
        val today = LocalDate.now()
        try {
            runBlocking {
                container.database.clearAllTables()
                container.preferences.setLanguage(AppLanguage.ENGLISH)
                container.preferences.setSuggestions(false)
                container.preferences.dismissGoalWeek(null)
                container.goals.setGoal(20000, today.minusWeeks(4))
                (1L..4L).forEach { container.activities.save(ActivityEntry(type = "WALKING", distanceMeters = 20000, epochDay = today.minusWeeks(it).toEpochDay())) }
            }
            compose.onNodeWithText("Statistics").performClick()
            compose.onNodeWithText("Suggested goal for next week: 22 km").performScrollTo().assertIsDisplayed()
            runBlocking { assertEquals(1, container.database.dao().goals().size) }
            compose.onNodeWithText("Set 22 km").performScrollTo().performClick()
            compose.waitUntil(10000) { compose.onAllNodesWithText("Next week: 22 km", substring = true).fetchSemanticsNodes().isNotEmpty() }
            runBlocking {
                val goals = container.database.dao().goals()
                assertEquals(20000L, GoalRepository.effectiveGoal(goals, today))
                assertEquals(22000L, GoalRepository.effectiveGoal(goals, GoalRepository.weekStart(today).plusWeeks(1)))
            }
        } finally {
            runBlocking {
                container.database.clearAllTables()
                container.preferences.setLanguage(original.language)
                container.preferences.setSuggestions(original.suggestions)
                container.preferences.dismissGoalWeek(original.dismissedGoalWeek)
            }
        }
    }
    @Test fun dismissalSurvivesRecreationWithoutChangingGoals() {
        val container = (compose.activity.application as WeekStepApplication).container
        val original = runBlocking { container.preferences.settings.first() }
        val today = LocalDate.now()
        try {
            runBlocking {
                container.database.clearAllTables()
                container.preferences.setLanguage(AppLanguage.ENGLISH)
                container.preferences.dismissGoalWeek(null)
                container.goals.setGoal(20000, today.minusWeeks(4))
                (1L..4L).forEach { container.activities.save(ActivityEntry(type = "WALKING", distanceMeters = 20000, epochDay = today.minusWeeks(it).toEpochDay())) }
            }
            compose.onNodeWithText("Statistics").performClick()
            compose.onNodeWithText("Dismiss").performScrollTo().performClick()
            compose.waitUntil(10000) { compose.onAllNodesWithText("Suggested goal for next week: 22 km").fetchSemanticsNodes().isEmpty() }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Suggested goal for next week: 22 km").assertDoesNotExist()
            runBlocking {
                assertEquals(1, container.database.dao().goals().size)
                assertEquals(GoalRepository.weekStart(today).plusWeeks(1).toEpochDay(), container.preferences.settings.first().dismissedGoalWeek)
                // A dismissal for an older target week must not suppress this week's proposal.
                container.preferences.dismissGoalWeek(GoalRepository.weekStart(today).toEpochDay())
            }
            compose.onNodeWithText("Suggested goal for next week: 22 km").performScrollTo().assertIsDisplayed()
        } finally { runBlocking {
            container.database.clearAllTables()
            container.preferences.setLanguage(original.language)
            container.preferences.dismissGoalWeek(original.dismissedGoalWeek)
        } }
    }
}
