package com.weekstep.widget

import android.appwidget.*
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.glance.appwidget.updateAll
import com.weekstep.WeekStepApplication
import com.weekstep.data.AppLanguage
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

/** Exercises real AppWidgetManager option delivery, not just isolated composition. */
class WidgetHostTest {
    @Test fun hostResizeAndLanguageRefreshUpdateExistingInstance() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = (context as WeekStepApplication).container.preferences
        val original = preferences.settings.first().language
        val manager = AppWidgetManager.getInstance(context)
        lateinit var host: AppWidgetHost
        lateinit var view: AppWidgetHostView
        var id = 0
        var hostCreated = false
        instrumentation.uiAutomation.adoptShellPermissionIdentity("android.permission.BIND_APPWIDGET")
        try {
            preferences.setLanguage(AppLanguage.ENGLISH)
            instrumentation.runOnMainSync {
                host = AppWidgetHost(context, 8231)
                hostCreated = true
                id = host.allocateAppWidgetId()
                assertTrue(manager.bindAppWidgetIdIfAllowed(id, ComponentName(context, WeekStepWidgetReceiver::class.java)))
                val info = manager.getAppWidgetInfo(id)
                assertEquals(AppWidgetProviderInfo.RESIZE_BOTH, info.resizeMode)
                assertEquals(2, info.targetCellWidth)
                assertEquals(1, info.targetCellHeight)
                host.startListening()
                view = host.createView(context, id, info)
            }
            fun labels(root: View): List<String> = when(root) {
                is TextView -> listOf(root.text.toString())
                is ViewGroup -> (0 until root.childCount).flatMap { labels(root.getChildAt(it)) }
                else -> emptyList()
            }
            fun awaitLabel(value: String, present: Boolean = true) {
                val deadline = System.currentTimeMillis() + 15000
                var matches = false
                while (!matches && System.currentTimeMillis() < deadline) {
                    instrumentation.runOnMainSync { matches = labels(view).contains(value) == present && labels(view).any { it.contains("km") } }
                    if (!matches) Thread.sleep(100)
                }
                assertTrue("Expected '$value' present=$present after host update", matches)
            }
            fun resize(width: Float, height: Float) {
                instrumentation.runOnMainSync {
                    // Modern launcher option path (S23 Ultra); no assumptions about grid cells.
                    view.updateAppWidgetSize(Bundle(), listOf(SizeF(width, height)))
                    val density = context.resources.displayMetrics.density
                    view.measure(View.MeasureSpec.makeMeasureSpec((width*density).toInt(), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec((height*density).toInt(), View.MeasureSpec.EXACTLY))
                    view.layout(0, 0, view.measuredWidth, view.measuredHeight)
                }
            }
            resize(360f, 480f)
            WeekStepWidget().updateAll(context)
            awaitLabel("+ Add")
            resize(140f, 72f)
            awaitLabel("+ Add", false)
            resize(360f, 480f)
            awaitLabel("+ Add")
            preferences.setLanguage(AppLanguage.POLISH)
            WeekStepWidget().updateAll(context)
            awaitLabel("+ Dodaj")
        } finally {
            instrumentation.runOnMainSync { if (hostCreated) { host.deleteHost(); host.stopListening() } }
            preferences.setLanguage(original)
            instrumentation.uiAutomation.dropShellPermissionIdentity()
        }
    }
}
