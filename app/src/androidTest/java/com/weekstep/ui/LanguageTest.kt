package com.weekstep.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.weekstep.MainActivity
import com.weekstep.WeekStepApplication
import com.weekstep.data.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class LanguageTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun selectedLanguageChangesNavigationAndSurvivesRecreation() {
        val repository = (compose.activity.application as WeekStepApplication).container.preferences
        val original = runBlocking { repository.settings.first().language }
        try {
            runBlocking { repository.setLanguage(AppLanguage.ENGLISH) }
            compose.onNodeWithText("Settings").performClick()
            compose.onNodeWithText("Polski").performScrollTo().performClick()
            compose.waitUntil(10000) { compose.onAllNodesWithText("Ustawienia").fetchSemanticsNodes().isNotEmpty() }
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Język").performScrollTo().assertIsDisplayed()
            compose.onNodeWithText("Start").performClick()
            compose.onNodeWithText("Ten tydzień").assertExists()
        } finally { runBlocking { repository.setLanguage(original) } }
    }
}
