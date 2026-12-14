package com.weekstep.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.weekstep.data.*
import com.weekstep.R
import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CompactFormTest {
    @get:Rule val compose = createComposeRule()
    @Test fun populatedFormAndSaveFitWithoutScrollingAtTargetViewport() {
        val language = mutableStateOf(AppLanguage.ENGLISH)
        compose.setContent {
            val config = LocalConfiguration.current.withLanguage(language.value)
            val context = LocalContext.current.createConfigurationContext(config)
            CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides config) {
                WeekStepTheme { Surface { Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    ActivityForm(ActivityEntry(42, "WALKING", 5200, LocalDate.now().toEpochDay(),
                        durationMillis = 2912000, caloriesKcal = 420), false, {}, {})
                } } }
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (lang in listOf(AppLanguage.ENGLISH, AppLanguage.POLISH)) {
            compose.runOnIdle { language.value = lang }
            compose.waitForIdle()
            val form = compose.onNodeWithTag("activity-form").fetchSemanticsNode()
            val range = form.config[SemanticsProperties.VerticalScrollAxisRange]
            assertEquals("Form must fit without scrolling", 0f, range.maxValue(), 0.1f)
            compose.onNodeWithTag("save-activity").assertIsDisplayed()
            assertTrue(compose.onNodeWithTag("save-activity").fetchSemanticsNode().boundsInRoot.bottom <= form.boundsInRoot.bottom)
            val presets = listOf(1, 3, 5, 10, 12).map { compose.onNodeWithTag("distance-preset-$it").fetchSemanticsNode().boundsInRoot }
            assertTrue(presets.all { kotlin.math.abs(it.top - presets.first().top) < 1f })
            assertTrue(presets.all { kotlin.math.abs(it.width - presets.first().width) < 2f })
            assertTrue("Save should be near the bottom", form.boundsInRoot.bottom - compose.onNodeWithTag("save-activity").fetchSemanticsNode().boundsInRoot.bottom < 32f)
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(context.getExternalFilesDir(null), "compact-form-${lang.tag}.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
