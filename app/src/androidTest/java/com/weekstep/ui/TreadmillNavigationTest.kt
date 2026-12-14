package com.weekstep.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.weekstep.MainActivity
import com.weekstep.WeekStepApplication
import com.weekstep.data.AppLanguage
import com.weekstep.R
import com.weekstep.treadmill.ble.BlePermissionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeFalse
import androidx.test.platform.app.InstrumentationRegistry
import android.accessibilityservice.AccessibilityService

class TreadmillNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun englishNavigationSurvivesRecreation() = verifyNavigation(AppLanguage.ENGLISH)
    @Test fun polishNavigationSurvivesRecreation() = verifyNavigation(AppLanguage.POLISH)
    @Test fun permissionDialogCanBeCancelledWithoutCrashing() {
        assumeFalse(BlePermissionManager.granted(compose.activity))
        val preferences = (compose.activity.application as WeekStepApplication).container.preferences
        val original = runBlocking { preferences.settings.first().language }
        try {
            runBlocking { preferences.setLanguage(AppLanguage.ENGLISH) }
            compose.waitUntil(10000) { compose.onAllNodesWithText("Settings").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Manage treadmills").performScrollTo().performClick()
            compose.onNodeWithText(compose.activity.localized(AppLanguage.ENGLISH).getString(R.string.grant_permission)).performScrollTo().performClick()
            val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
            compose.waitUntil(10000) { automation.rootInActiveWindow?.packageName?.toString()?.contains("permissioncontroller") == true }
            automation.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            compose.waitUntil(10000) { automation.rootInActiveWindow?.packageName?.toString() == "com.weekstep" }
            assertFalse(BlePermissionManager.granted(compose.activity))
            compose.onNodeWithText("Manage treadmills").assertExists()
        } finally { runBlocking { preferences.setLanguage(original) } }
    }
    private fun verifyNavigation(language: AppLanguage) {
        val container = (compose.activity.application as WeekStepApplication).container
        val original = runBlocking { container.preferences.settings.first().language }
        val localized = compose.activity.localized(language)
        fun label(id: Int) = localized.getString(id)
        try {
            runBlocking { container.preferences.setLanguage(language) }
            compose.waitUntil(10000) { compose.onAllNodesWithText(label(R.string.settings)).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(label(R.string.settings)).performClick()
            compose.onNodeWithText(label(R.string.manage_treadmills)).performScrollTo().performClick()
            compose.onNodeWithText(label(R.string.manage_treadmills)).assertExists()
            val action = if (BlePermissionManager.granted(compose.activity)) R.string.scan else R.string.grant_permission
            compose.onNodeWithText(label(action)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(label(R.string.connection_idle)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(label(R.string.telemetry_counters).format(0L, 0L, 0L)).assertExists()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText(label(R.string.manage_treadmills)).assertExists()
            compose.onNodeWithText(label(action)).performScrollTo().assertIsDisplayed()
            compose.onNodeWithText(label(R.string.back)).performScrollTo().performClick()
            compose.onNodeWithText(label(R.string.manage_treadmills)).performScrollTo().performClick()
            compose.onNodeWithText(label(R.string.manage_treadmills)).assertExists()
        } finally { runBlocking { container.preferences.setLanguage(original) } }
    }
}
