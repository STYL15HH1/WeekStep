package com.weekstep.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.weekstep.data.*
import com.weekstep.domain.*
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import com.weekstep.treadmill.protocol.pitpat.Ba04Profile
import com.weekstep.treadmill.ui.*
import java.io.File
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class DarkScreensTest {
    @get:Rule val compose = createComposeRule()
    @Test fun referencesRenderInEnglishPolishAndLargeFonts() {
        val page = mutableStateOf("home")
        val viewport = mutableStateOf(384)
        val language = mutableStateOf(AppLanguage.ENGLISH)
        val scale = mutableFloatStateOf(1f)
        val today = LocalDate.parse("2026-10-17")
        val metrics = listOf(ActivityMetrics(today, 24800, 11565000, 1920))
        val stats = WeeklyActivityStats.calculate(metrics, today)
        val summary = WeeklyCalculator.calculate(listOf(DistanceEntry(today, 24800)), 30000, today)
        val distances = listOf(DistanceEntry(today, 4800), DistanceEntry(today.minusDays(2), 6000), DistanceEntry(today.minusDays(4), 14000)) +
            (1L..7L).map { DistanceEntry(today.minusWeeks(it), 16000 + it * 2000) }
        val goals = listOf(GoalChange(GoalRepository.weekStart(today).minusWeeks(7), 20000), GoalChange(GoalRepository.weekStart(today), 30000))
        val fixture = AppState(loading = false, summary = summary, today = today, stats = stats,
            chart = StatisticsData.calculate(distances, goals, today), insights = WeeklyInsights.calculate(distances, goals, today))
        val app = ApplicationProvider.getApplicationContext<Context>().applicationContext as com.weekstep.WeekStepApplication
        val model = WeekStepViewModel(app.container) {}
        val connected = TreadmillConnection(ConnectionState.READY, TreadmillDevice("fixture", "PitPat-T01"), Ba04Profile.capabilities,
            TreadmillTelemetry(TreadmillState.RUNNING, 2810, 1574000, 5.0, 5.0, 6.0, caloriesKcal = 213))
        compose.setContent {
            val registry = checkNotNull(androidx.activity.compose.LocalActivityResultRegistryOwner.current)
            val base = LocalContext.current
            val config = Configuration(LocalConfiguration.current).withLanguage(language.value).apply { fontScale = scale.floatValue; screenWidthDp = viewport.value; screenHeightDp = if (viewport.value == 384) 824 else 640 }
            val context = base.createConfigurationContext(config)
            CompositionLocalProvider(androidx.activity.compose.LocalActivityResultRegistryOwner provides registry, LocalContext provides context, LocalConfiguration provides config,
                LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density, scale.floatValue)) {
                WeekStepTheme { Surface {
                    Box(Modifier.width(viewport.value.dp).height(if (viewport.value == 384) 824.dp else 640.dp).safeDrawingPadding()) {
                        when (page.value) {
                            "history" -> HistoryScreen(distances.take(6).mapIndexed { i, a -> ActivityEntry(i+1L, if(i%2==0) "WALKING" else "RUNNING",a.meters,a.date.toEpochDay(), durationMillis=a.meters*600) },false,{}, {_,_->})
                            "home" -> Dashboard(summary, emptyList(), {}, {}, {}, stats = stats, today = today,
                                treadmillCard = { HomeTreadmillContent(connected, connected.device, {}, {}, {}, {}) })
                            "statistics" -> StatisticsScreen(fixture)
                            "settings" -> SettingsScreen(fixture.copy(preferences = AppPreferences(language = language.value)), false, model, {}, {}, {})
                            "pilot" -> TreadmillControlsContent(connected, {}, {})
                            else -> ActivityForm(ActivityEntry(42, "WALKING", 5200, today.toEpochDay(), durationMillis = 2912000, caloriesKcal = 420), false, {}, {})
                        }
                    }
                } }
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (width in listOf(384, 320)) for (lang in listOf(AppLanguage.ENGLISH, AppLanguage.POLISH)) for (font in listOf(1f, 1.3f)) for (screen in listOf("home", "history", "statistics", "pilot", "add", "settings")) {
            compose.runOnIdle { viewport.value = width; language.value = lang; scale.floatValue = font; page.value = screen }
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null), "dark-$width-${lang.tag}-$screen-$font.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (screen == "statistics" || screen == "add") {
                if (screen == "statistics") compose.onNodeWithTag("period-${com.weekstep.R.string.period_eight}").performClick()
                compose.onNodeWithTag(if (screen == "statistics") "weekly-chart" else "save-activity").performScrollTo().assertIsDisplayed()
                val lower = compose.onRoot().captureToImage().asAndroidBitmap()
                File(context.getExternalFilesDir(null), "dark-$width-${lang.tag}-$screen-$font-bottom.png").outputStream().use { lower.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            if (screen == "pilot") {
                compose.onNodeWithTag("speed-5.0").performScrollTo().assertIsSelected().assertIsDisplayed()
                compose.onNodeWithTag("speed-6.0").assertIsDisplayed()
            }
        }
    }
}
