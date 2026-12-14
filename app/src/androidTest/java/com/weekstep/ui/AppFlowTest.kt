package com.weekstep.ui

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.weekstep.MainActivity
import com.weekstep.WeekStepApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun addEditDeleteAndGoalPersist() {
        val container = (compose.activity.application as WeekStepApplication).container
        runBlocking { container.database.clearAllTables() }
        compose.onNodeWithText("Add walk").performScrollTo().performClick()
        compose.onNodeWithText("Running").performClick()
        compose.onNodeWithContentDescription("Duration (hh:mm:ss)").performScrollTo().performTextInput("00:45:00")
        compose.onNodeWithContentDescription("Distance (km)").performTextInput("4.2")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("This week").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("4.2 km").performClick()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Distance (km)").performTextReplacement("5.25")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("This week").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Weekly target (km)").performTextReplacement("30")
        compose.onNodeWithText("Save goal").performScrollTo().performClick()
        compose.onNodeWithText("Weekly goal saved.").assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("30").assertExists()
        compose.onNodeWithText("History").performClick()
        compose.onNodeWithText("5.25 km").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Delete activity?").assertExists()
        compose.onNodeWithText("Delete", substring = false).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("No activities yet. Add your first walk or run from Home.").fetchSemanticsNodes().isNotEmpty() }
        runBlocking { assertTrue(container.database.dao().activities().isEmpty()); container.database.clearAllTables() }
    }
    @Test fun widgetIntentOpensFormAndDraftSurvivesRecreation() {
        compose.activityRule.scenario.onActivity { activity ->
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(
                activity, Intent(activity, MainActivity::class.java).setAction(MainActivity.ADD_ACTIVITY))
        }
        compose.onNodeWithContentDescription("Distance (km)").performTextInput("2.75")
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("2.75").assertExists()
        compose.onNodeWithContentDescription("Cancel").performScrollTo().performClick()
    }
}
