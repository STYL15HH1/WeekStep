package com.weekstep.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.weekstep.BuildConfig
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class AboutTest {
    @get:Rule val compose = createComposeRule()
    @Test fun versionComesFromBuildAndAuthorOpensCorrectProfile() {
        var opened: String? = null
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides object : UriHandler { override fun openUri(uri: String) { opened = uri } }) {
                WeekStepTheme { AboutScreen {} }
            }
        }
        compose.onNodeWithText("Version: ${BuildConfig.VERSION_NAME}").assertExists()
        compose.onNodeWithText("STYL15HH1").performClick()
        compose.runOnIdle { assertEquals("https://github.com/STYL15HH1", opened) }
        compose.onNodeWithText("Privacy").performScrollTo().assertIsDisplayed()
    }
}
