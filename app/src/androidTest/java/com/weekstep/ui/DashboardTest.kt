package com.weekstep.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.weekstep.domain.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class DashboardTest {
    @get:Rule val compose = createComposeRule()
    @Test fun displaysWeeklyProgressAndOpensAddActivity() {
        var added = false
        val today = LocalDate.parse("2026-10-15")
        val summary = WeeklyCalculator.calculate(listOf(DistanceEntry(today, 12400)), 20000, today)
        compose.setContent { WeekStepTheme { Dashboard(summary, emptyList(), { added = true }, {}, {}) } }
        compose.onNodeWithText("12.4 km").assertExists()
        compose.onNodeWithText("62%").assertExists()
        compose.onNodeWithText("7.6 km remaining").assertExists()
        compose.onNodeWithText("Add walk").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(added) }
    }
}
