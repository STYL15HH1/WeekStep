package com.weekstep.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import android.content.Context
import android.graphics.Bitmap
import com.weekstep.data.ActivityEntry
import com.weekstep.domain.*
import com.weekstep.MainActivity
import com.weekstep.WeekStepApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.io.File

class VisualReferenceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun captureReferenceDashboard() {
        val date = LocalDate.now()
        val recent = listOf(ActivityEntry(3, "RUNNING", 4200, date.toEpochDay()), ActivityEntry(2, "WALKING", 3000, date.minusDays(1).toEpochDay()), ActivityEntry(1, "RUNNING", 5200, date.minusDays(2).toEpochDay()))
        val container = (compose.activity.application as WeekStepApplication).container
        runBlocking {
            container.database.clearAllTables()
            // Keep all sample entries in this ISO week, even when this test runs on Monday.
            recent.forEach { container.activities.save(it.copy(id = 0, epochDay = date.toEpochDay())) }
            container.activities.save(ActivityEntry(type = "WALKING", distanceMeters = 16800, epochDay = date.minusWeeks(1).toEpochDay()))
            container.goals.setGoal(20000)
        }
        try {
            compose.waitUntil(10000) { compose.onNodeWithText("62%").runCatching { assertExists(); true }.getOrDefault(false) }
            val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            val context = ApplicationProvider.getApplicationContext<Context>()
            File(context.getExternalFilesDir(null), "dashboard.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally { runBlocking { container.database.clearAllTables() } }
    }
}
