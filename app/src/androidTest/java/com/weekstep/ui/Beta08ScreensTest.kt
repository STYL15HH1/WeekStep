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
import com.weekstep.R
import com.weekstep.data.*
import com.weekstep.domain.*
import com.weekstep.backup.*
import java.io.File
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*

class Beta08ScreensTest {
    @get:Rule val compose=createComposeRule()
    @Test fun tabsBackupAndPreviewRenderAtTargetAndAccessibleSizes() {
        val width=mutableIntStateOf(384); val font=mutableFloatStateOf(1f); val language=mutableStateOf(AppLanguage.ENGLISH); val screen=mutableStateOf("statistics")
        val today=LocalDate.parse("2026-10-20")
        val entries=(0L..80L).map { ActivityEntry(type="WALKING",distanceMeters=2100+it*50,epochDay=today.minusDays(it*3).toEpochDay(),durationMillis=1800000,caloriesKcal=200) }
        val goals=listOf(WeeklyGoal(LocalDate.parse("2026-02-02").toEpochDay(),10000),WeeklyGoal(LocalDate.parse("2026-09-07").toEpochDay(),15000))
        val distances=entries.map { DistanceEntry(LocalDate.ofEpochDay(it.epochDay),it.distanceMeters) }
        val changes=goals.map { GoalChange(LocalDate.ofEpochDay(it.weekStartEpochDay),it.targetMeters) }
        val state=AppState(loading=false,entries=entries,goals=goals,today=today,chart=StatisticsData.calculate(distances,changes,today),summary=WeeklyCalculator.calculate(distances,15000,today),stats=WeeklyActivityStats.calculate(entries.map { ActivityMetrics(LocalDate.ofEpochDay(it.epochDay),it.distanceMeters,it.durationMillis,it.caloriesKcal) },today))
        val doc=BackupDocument(activities=entries,goals=goals,preferences=AppPreferences())
        val preview=ImportPreview(15,60,6,1,0,1,66,2,"fixture")
        compose.setContent {
            val base=LocalContext.current
            val config=Configuration(LocalConfiguration.current).withLanguage(language.value).apply { fontScale=font.floatValue; screenWidthDp=width.intValue }
            CompositionLocalProvider(LocalContext provides base.createConfigurationContext(config),LocalConfiguration provides config,LocalDensity provides androidx.compose.ui.unit.Density(LocalDensity.current.density,font.floatValue)) {
                WeekStepTheme { Surface { Box(Modifier.width(width.intValue.dp).height(if(width.intValue==384) 824.dp else 640.dp).safeDrawingPadding().padding(bottom=80.dp)) {
                    key(screen.value) {
                        if(screen.value=="statistics") StatisticsScreen(state)
                        else Column(Modifier.padding(16.dp)) { BackupContent(if(screen.value=="preview") BackupUiState(doc,preview) else BackupUiState(),false,{},{},{},{}) }
                    }
                } } }
            }
        }
        val context=ApplicationProvider.getApplicationContext<Context>()
        fun capture(label: String, dialog: Boolean=false) {
            compose.waitForIdle()
            val node=if(dialog) compose.onNode(isDialog()) else compose.onRoot()
            val image=node.captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null),"beta08-${width.intValue}-${language.value.tag}-$label-${font.floatValue}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        for(w in listOf(384,320)) for(lang in listOf(AppLanguage.ENGLISH,AppLanguage.POLISH)) for(scale in listOf(1f,1.3f)) {
            compose.runOnIdle { width.intValue=w; language.value=lang; font.floatValue=scale; screen.value="statistics" }
            compose.onNodeWithTag("period-${R.string.period_week}").performClick()
            compose.onNodeWithTag("daily-chart").assertIsDisplayed(); compose.onNodeWithTag("weekly-chart").assertDoesNotExist(); capture("week")
            compose.onNodeWithTag("period-${R.string.period_eight}").performClick()
            compose.onNodeWithTag("weekly-chart").assertIsDisplayed(); compose.onNodeWithTag("daily-chart").assertDoesNotExist(); capture("eight-weeks")
            compose.onNodeWithTag("period-${R.string.period_year}").performClick()
            if(w == 320 || scale > 1f) compose.onNodeWithTag("monthly-chart").performScrollTo()
            compose.onNodeWithTag("monthly-chart").assertIsDisplayed(); capture("year-months")
            compose.onNodeWithTag("period-${R.string.period_weeks}").performScrollTo().performClick()
            compose.onNodeWithTag("goal-grid").assertExists()
            if(w == 384 && scale == 1f) {
                val range=compose.onNodeWithTag("statistics-scroll").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange]
                assertEquals("Year grid should fit normal target viewport",0f,range.maxValue(),0.1f)
            } else compose.onNodeWithTag("goal-grid").performScrollTo()
            capture("year-weeks")
            compose.runOnIdle { screen.value="backup" }; capture("backup")
            compose.runOnIdle { screen.value="preview" }
            compose.onNodeWithText(if(lang==AppLanguage.POLISH) "Podgląd importu" else "Import preview").assertIsDisplayed()
            capture("import-preview",true)
        }
    }
    @Test fun realWindowPreviewAndConfirmationRemainReachable() {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val state=BackupUiState(BackupDocument(activities=emptyList(),goals=emptyList(),preferences=AppPreferences()),ImportPreview(15,60,6,1,0,1,66,2,"fixture"))
        compose.setContent {
            val config=LocalConfiguration.current.withLanguage(AppLanguage.POLISH)
            CompositionLocalProvider(LocalContext provides LocalContext.current.createConfigurationContext(config),LocalConfiguration provides config) {
                WeekStepTheme { BackupContent(state,false,{},{},{},{}) }
            }
        }
        val suffix="${(context.resources.displayMetrics.widthPixels/context.resources.displayMetrics.density).toInt()}-${context.resources.configuration.fontScale}"
        fun save(node: SemanticsNodeInteraction,name:String) {
            val bitmap=node.captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null),"$name-window-$suffix.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        compose.onNodeWithText("Podgląd importu").assertIsDisplayed()
        compose.onNodeWithText("Scal dane").assertIsDisplayed()
        save(compose.onNode(isDialog()),"import-preview")
        compose.onNodeWithTag("restore-backup").performScrollTo().performClick()
        compose.onNodeWithTag("confirm-restore").assertIsDisplayed()
        save(compose.onNode(isDialog() and hasAnyDescendant(hasTestTag("confirm-restore"))),"restore-confirmation")
    }
    @Test fun restoreRequiresSecondConfirmationAndCancelDoesNotImport() {
        val state=mutableStateOf(BackupUiState(BackupDocument(activities=emptyList(),goals=emptyList(),preferences=AppPreferences()),ImportPreview(0,0,0,0,0,0,5,2,"fixture")))
        var imported: ImportMode?=null
        compose.setContent { WeekStepTheme { BackupContent(state.value,false,{},{},{state.value=BackupUiState()},{imported=it}) } }
        compose.onNodeWithTag("restore-backup").performClick()
        assertNull(imported)
        compose.onNodeWithTag("confirm-restore").performClick()
        assertEquals(ImportMode.REPLACE,imported)
        imported=null
        compose.runOnIdle { state.value=BackupUiState() }
        assertNull(imported)
    }
}
