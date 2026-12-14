package com.weekstep.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.weekstep.data.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class LanguageAlignmentTest {
    @get:Rule val compose = createComposeRule()
    @Test fun everyLanguageRowIsCenteredIncludingLastRow() {
        val width = mutableStateOf(384)
        val selected = mutableStateOf(AppLanguage.POLISH)
        compose.setContent { WeekStepTheme { Surface {
            Column(Modifier.width(width.value.dp)) {
                LanguageOptions(AppPreferences(language = selected.value), false) { selected.value = it }
            }
        } } }
        for (size in listOf(384, 320)) {
            compose.runOnIdle { width.value = size }
            val parent = compose.onNodeWithTag("language-options").fetchSemanticsNode().boundsInRoot
            val chips = AppLanguage.entries.map { compose.onNodeWithTag("language-${it.name}").fetchSemanticsNode().boundsInRoot }
            chips.groupBy { it.top.toInt() }.values.forEach { row ->
                assertTrue(abs((row.minOf { it.left } + row.maxOf { it.right }) / 2 - parent.center.x) < 2f)
            }
            compose.onNodeWithTag("language-POLISH").assertIsSelected()
        }
        compose.onNodeWithTag("language-JAPANESE").performClick().assertIsSelected()
    }
}
