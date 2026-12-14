package com.weekstep.treadmill

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import com.weekstep.treadmill.protocol.pitpat.Ba04Profile
import com.weekstep.treadmill.ui.*
import com.weekstep.ui.WeekStepTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class ControlsUiTest {
    @get:Rule val compose = createComposeRule()
    private val device = TreadmillDevice("synthetic", "PitPat-T01")
    private fun connected(state: TreadmillState, speed: Double = 0.0) = TreadmillConnection(
        ConnectionState.READY, device, Ba04Profile.capabilities,
        TreadmillTelemetry(state, distanceMeters = 2340, durationMillis = 2058000,
            currentSpeedKmh = speed, targetSpeedKmh = speed, maxSpeedKmh = 6.0))
    private fun screenshot(name: String) {
        compose.waitForIdle()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun speedTapsAreDirectAndStopRequiresPause() {
        var calls = 0
        val speeds = mutableListOf<Double>()
        val fake = object : TreadmillControls {
            override suspend fun start() {}; override suspend fun pause() {}; override suspend fun resume() {}; override suspend fun stop() {}
            override suspend fun setSpeed(kmh: Double) { speeds += kmh }
        }
        compose.setContent { TestFrame { TreadmillControlsContent(connected(TreadmillState.RUNNING, 4.2), {}, { action -> calls++; kotlinx.coroutines.runBlocking { action(fake) } }) } }
        compose.onNodeWithText("Running", substring = true).assertExists()
        compose.onNodeWithContentDescription("Pause").assertIsEnabled()
        compose.onNodeWithText("End workout").assertIsNotEnabled()
        compose.onNodeWithTag("speed-up").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, calls) }
        compose.onNodeWithText("Apply speed").assertDoesNotExist()
        compose.onNodeWithTag("speed-5.0").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(2, calls); assertEquals(listOf(4.3, 5.0), speeds) }
        screenshot("controls-running-speed")
    }
    @Test fun decelerationDisablesResumeAndStopUntilBeltSettles() {
        val state = mutableStateOf(connected(TreadmillState.PAUSED, 0.5))
        compose.setContent { TestFrame { TreadmillControlsContent(state.value, {}, {}) } }
        compose.onNodeWithText("Stopping", substring = true).assertExists()
        compose.onNodeWithContentDescription("Resume").assertIsNotEnabled()
        compose.onNodeWithText("End workout").assertIsNotEnabled()
        compose.runOnIdle { state.value = connected(TreadmillState.PAUSED) }
        compose.onNodeWithText("Paused", substring = true).assertExists()
        compose.onNodeWithContentDescription("Resume").assertIsEnabled()
        compose.onNodeWithText("End workout").assertIsEnabled()
        compose.onNodeWithTag("speed-3.0").performScrollTo().assertIsNotEnabled()
    }
    @Test fun homeCardOpensPilotWithoutStartingMotor() {
        val state = mutableStateOf(TreadmillConnection())
        var opens = 0
        compose.setContent { TestFrame { HomeTreadmillContent(state.value, device, {}, { opens++ }, {}, {}) } }
        compose.onNodeWithText("Connect").assertExists()
        screenshot("home-treadmill-idle")
        compose.runOnIdle { state.value = connected(TreadmillState.STOPPED) }
        compose.onNodeWithText("Ready").assertExists()
        compose.onNodeWithText("2.34 km").assertDoesNotExist()
        compose.onNodeWithText("34:18").assertDoesNotExist()
        screenshot("home-treadmill-ready")
        compose.onNodeWithText("Treadmill controls").performClick()
        compose.runOnIdle { assertEquals(1, opens); state.value = connected(TreadmillState.RUNNING, 4.2) }
        compose.onNodeWithText("Treadmill controls").assertExists()
        compose.onNodeWithText("34:18").assertExists()
        screenshot("home-treadmill-running")
        compose.runOnIdle { state.value = connected(TreadmillState.RUNNING, 4.2).copy(state = ConnectionState.ERROR) }
        compose.onNodeWithText("2.34 km").assertDoesNotExist()
        compose.onNodeWithText("Connect").assertExists()
    }
    @Test fun presetHighlightRequiresActualTelemetryAndPendingDisablesCommands() {
        val state = mutableStateOf(connected(TreadmillState.RUNNING, 5.0))
        compose.setContent { TestFrame { TreadmillControlsContent(state.value, {}, {}) } }
        compose.onNodeWithTag("speed-5.0").performScrollTo().assertIsSelected()
        compose.runOnIdle { state.value = connected(TreadmillState.RUNNING, 5.3).copy(commandPending = true) }
        listOf(3.0, 4.0, 5.0, 6.0).forEach { compose.onNodeWithTag("speed-$it").assertIsNotSelected().assertIsNotEnabled() }
        compose.onNodeWithText("Apply speed").assertDoesNotExist()
    }
    @Composable private fun TestFrame(content: @Composable () -> Unit) {
        WeekStepTheme { Surface { Box(Modifier.fillMaxSize().safeDrawingPadding()) { content() } } }
    }
}
