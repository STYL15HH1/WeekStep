package com.weekstep.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.weekstep.data.ActivityEntry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ActivityFormTest {
    @get:Rule val compose = createComposeRule()
    @Test fun adjustmentFromEmptyAndZeroDoesNotSaveInvalidDistance() {
        var saved: ActivityEntry? = null
        compose.setContent { WeekStepTheme { ActivityForm(null, false, { saved = it }, {}) } }
        compose.onNodeWithContentDescription("+0.5 km").performScrollTo().performClick()
        compose.onNodeWithText("0.5").assertExists()
        compose.onNodeWithContentDescription("−0.5 km").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Duration (hh:mm:ss)").performScrollTo().performTextReplacement("00:30:00")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.runOnIdle { assertNull(saved) }
        compose.onNodeWithContentDescription("+0.5 km").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Distance (km)").performTextReplacement("1000")
        compose.onNodeWithContentDescription("+0.5 km").performScrollTo().performClick()
        compose.onNodeWithText("1000").assertExists()
    }
    @Test fun presetsAndHalfKilometreAdjustmentsKeepManualEntry() {
        var saved: ActivityEntry? = null
        compose.setContent { WeekStepTheme { ActivityForm(null, false, { saved = it }, {}) } }
        compose.onNodeWithTag("distance-preset-12").performScrollTo().performClick()
        compose.onNodeWithText("12").assertExists()
        compose.onNodeWithText("3 km").performScrollTo().performClick()
        compose.onNodeWithContentDescription("+0.5 km").performScrollTo().performClick()
        compose.onNodeWithText("3.5").assertExists()
        compose.onNodeWithContentDescription("−0.5 km").performScrollTo().performClick()
        compose.onNodeWithText("3").assertExists()
        compose.onNodeWithContentDescription("Distance (km)").performTextReplacement("4.125")
        compose.onNodeWithContentDescription("Duration (hh:mm:ss)").performScrollTo().performTextReplacement("00:30:00")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(4125L, saved?.distanceMeters) }
    }
    @Test fun invalidInputCannotSaveThenWalkingActivitySaves() {
        var saved: ActivityEntry? = null
        compose.setContent { WeekStepTheme { ActivityForm(null, false, { saved = it }, {}) } }
        compose.onNodeWithContentDescription("Duration (hh:mm:ss)").performScrollTo().performTextReplacement("00:30:00")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.onNodeWithText("Enter 0.001–1000 km, up to 3 decimals.").assertExists()
        compose.runOnIdle { assertNull(saved) }
        compose.onNodeWithContentDescription("Distance (km)").performTextInput("3.25")
        compose.onNodeWithContentDescription("Duration (hh:mm:ss)").performScrollTo().performTextReplacement("00:30:00")
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(3250L, saved?.distanceMeters); assertEquals("WALKING", saved?.type) }
    }
    @Test fun editingPrepopulatesAndPreservesId() {
        var saved: ActivityEntry? = null
        val entry = ActivityEntry(42, "RUNNING", 1001, java.time.LocalDate.now().toEpochDay(),
            source = "TREADMILL", deviceProfile = "BA04", sourceSessionId = "workout-42")
        compose.setContent { WeekStepTheme { ActivityForm(entry, false, { saved = it }, {}) } }
        compose.onNodeWithText("1.001").assertExists()
        compose.onNodeWithText("Save activity").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(entry, saved) }
    }
}
