package com.weekstep.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.view.ViewGroup
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.weekstep.MainActivity
import com.weekstep.domain.*
import com.weekstep.data.*
import com.weekstep.ui.localized
import com.weekstep.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
class WidgetRenderTest {
    @Test fun responsiveSizesRenderWithoutClippingAndCenterContent() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val date = LocalDate.parse("2026-10-15")
        val summary = WeeklyCalculator.calculate(listOf(DistanceEntry(date, 12400), DistanceEntry(date.minusWeeks(1), 16800)), 20000, date)
        val insights = WeeklyInsights(-4400, -26.19, 4, 3, 22000)
        val intent = Intent(context, MainActivity::class.java).setAction(MainActivity.ADD_ACTIVITY)
        val sizes = listOf("minimum" to DpSize(110.dp, 48.dp), "compact" to DpSize(140.dp, 72.dp),
            "standard" to DpSize(250.dp, 180.dp), "large" to DpSize(320.dp, 400.dp),
            "narrow-tall" to DpSize(150.dp, 480.dp), "wide-short" to DpSize(440.dp, 80.dp),
            "oneui-portrait" to DpSize(360.dp, 480.dp), "oneui-landscape" to DpSize(480.dp, 240.dp))
        for (fontScale in listOf(1f, 1.3f)) {
        val renderContext = context.createConfigurationContext(android.content.res.Configuration(context.resources.configuration).apply { this.fontScale = fontScale })
        for (language in AppLanguage.entries.filter { it != AppLanguage.SYSTEM }) {
        for ((sizeName, size) in sizes + listOf("standard-boundary" to DpSize(200.dp, 180.dp), "large-boundary" to DpSize(250.dp, 320.dp))) {
        val name = "${language.tag}-$sizeName-font$fontScale"
        val localized = context.localized(language)
        val result = GlanceRemoteViews().compose(renderContext, size) { WidgetContent(summary, intent, insights, AppPreferences(language = language)) }
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val view = result.remoteViews.apply(renderContext, FrameLayout(renderContext))
            val density = context.resources.displayMetrics.density
            val width = (size.width.value * density).toInt()
            val height = (size.height.value * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, width, height)
            fun texts(root: View): List<String> = when (root) {
                is TextView -> listOf(root.text.toString())
                is ViewGroup -> (0 until root.childCount).flatMap { texts(root.getChildAt(it)) }
                else -> emptyList()
            }
            assertTrue(texts(view).contains("62%"))
            val compact = WidgetLayout.choose(size.width.value, size.height.value, fontScale) == WidgetLayout.COMPACT
            assertEquals(!compact, texts(view).contains(localized.getString(R.string.add_short)))
            if (compact) assertFalse(texts(view).any { it.contains(localized.getString(R.string.previous_week)) })
            val boxes = mutableListOf<android.graphics.Rect>()
            fun checkBounds(node: View, x: Int = 0, y: Int = 0) {
                val left = x + node.left
                val top = y + node.top
                if (node is TextView && node.text.isNotEmpty()) {
                    val box = android.graphics.Rect(left, top, left + node.width, top + node.height)
                    assertTrue("$name: text outside widget: ${node.text} $box", box.left >= 0 && box.top >= 0 && box.right <= width && box.bottom <= height)
                    node.layout?.let { layout ->
                        assertTrue("$name: vertically clipped text ${node.text}: ${layout.height} > ${node.height}", layout.height <= node.height - node.paddingTop - node.paddingBottom + 1)
                        for (line in 0 until layout.lineCount) {
                            assertEquals("$name: ellipsis in ${node.text}", 0, layout.getEllipsisCount(line))
                            assertTrue("$name: clipped text ${node.text}", layout.getLineWidth(line) <= node.width - node.paddingLeft - node.paddingRight + 2)
                        }
                    }
                    boxes.forEach { assertFalse("$name: overlapping labels", android.graphics.Rect.intersects(it, box)) }
                    boxes += box
                }
                if (node is ViewGroup) (0 until node.childCount).forEach { checkBounds(node.getChildAt(it), left, top) }
            }
            checkBounds(view)
            if (size.height.value >= 300) {
                val center = (boxes.minOf { it.top } + boxes.maxOf { it.bottom }) / 2f
                assertTrue("$name: content remains at top ($center of $height)", kotlin.math.abs(center - height / 2f) < 28 * density)
            }
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val file = File(context.getExternalFilesDir(null), "widget-$name.png")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        }
        }
        }
    }
}
