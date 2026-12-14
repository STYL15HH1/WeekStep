package com.weekstep.widget

import android.content.Intent
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.assertHasStartActivityClickAction
import androidx.glance.testing.unit.hasText
import androidx.test.core.app.ApplicationProvider
import com.weekstep.MainActivity
import com.weekstep.domain.DistanceEntry
import com.weekstep.domain.WeeklyCalculator
import com.weekstep.ui.km
import java.time.LocalDate
import org.junit.Test
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.LocalContext
import androidx.glance.LocalSize

class WidgetTest {
    @Test fun minimalPresetHidesOptionalInformationEvenWhenLarge() = runGlanceAppWidgetUnitTest {
        val date = LocalDate.parse("2026-10-15")
        val summary = WeeklyCalculator.calculate(listOf(DistanceEntry(date, 12400)), 20000, date)
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).setAction(MainActivity.ADD_ACTIVITY)
        provideComposable {
            CompositionLocalProvider(LocalContext provides ApplicationProvider.getApplicationContext(), LocalSize provides DpSize(360.dp, 480.dp)) {
                WidgetContent(summary, intent, preferences = com.weekstep.data.AppPreferences(widgetFields = emptySet()))
            }
        }
        onNode(hasText("62%")).assertExists()
        onNode(hasText("Previous week: 0 km")).assertDoesNotExist()
        onNode(hasText("7.6 km remaining")).assertDoesNotExist()
        onNode(hasText("+ Add")).assertHasStartActivityClickAction(intent)
    }
    @Test fun rendersCurrentGoalPercentagePreviousAndAddAction() = runGlanceAppWidgetUnitTest {
        val date = LocalDate.parse("2026-10-15")
        val summary = WeeklyCalculator.calculate(listOf(DistanceEntry(date, 12400), DistanceEntry(date.minusWeeks(1), 16800)), 20000, date)
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).setAction(MainActivity.ADD_ACTIVITY)
        provideComposable {
            CompositionLocalProvider(LocalContext provides ApplicationProvider.getApplicationContext(), LocalSize provides DpSize(250.dp, 180.dp)) {
                WidgetContent(summary, intent)
            }
        }
        onNode(hasText("${km(12400)} / 20 km")).assertExists()
        onNode(hasText("62%")).assertExists()
        onNode(hasText("Previous week: ${km(16800)} km")).assertExists()
        onNode(hasText("+ Add")).assertHasStartActivityClickAction(intent)
    }
}
