package com.weekstep.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.weekstep.MainActivity
import com.weekstep.R
import com.weekstep.WeekStepApplication
import com.weekstep.data.GoalRepository
import com.weekstep.data.AppPreferences
import com.weekstep.data.WidgetField
import com.weekstep.domain.*
import com.weekstep.ui.editableKm
import com.weekstep.ui.km
import com.weekstep.ui.localized
import com.weekstep.ui.distance
import java.time.LocalDate
import kotlinx.coroutines.flow.combine

class WeekStepWidget : GlanceAppWidget() {
    // Exact supplies the host's actual dimensions, including intermediate resize sizes.
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as WeekStepApplication).container
        val summaries = combine(container.activities.entries, container.goals.goals, container.preferences.settings) { entries, goals, preferences ->
            val today = LocalDate.now()
            val distances = entries.map { DistanceEntry(LocalDate.ofEpochDay(it.epochDay), it.distanceMeters) }
            Triple(WeeklyCalculator.calculate(distances, GoalRepository.effectiveGoal(goals, today), today),
                WeeklyInsights.calculate(distances, goals.map { GoalChange(LocalDate.ofEpochDay(it.weekStartEpochDay), it.targetMeters) }, today), preferences)
        }
        provideContent {
            val summary by summaries.collectAsState(initial = null)
            val intent = Intent(context, MainActivity::class.java).setAction(MainActivity.ADD_ACTIVITY)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            WidgetContent(summary?.first, intent, summary?.second, summary?.third ?: AppPreferences())
        }
    }
}

// Glance has no Compose UI LocalConfiguration; host updates supply its Android context.
@android.annotation.SuppressLint("LocalContextConfigurationRead")
@Composable internal fun WidgetContent(summary: WeeklySummary?, addIntent: Intent, insights: WeeklyInsights? = null, preferences: AppPreferences = AppPreferences()) {
    val size = LocalSize.current
    val context = LocalContext.current.localized(preferences.language)
    fun text(id: Int, vararg args: Any) = context.getString(id, *args)
    fun distance(meters: Long) = context.distance(meters)
    val mode = WidgetLayout.choose(size.width.value, size.height.value, LocalContext.current.resources.configuration.fontScale)
    val padding = if (mode == WidgetLayout.COMPACT) 6.dp else 12.dp
    val ink = ColorProvider(Color(0xFFF4F7F8))
    Box(GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_background)).appWidgetBackground().padding(padding), contentAlignment = Alignment.Center) {
    Column(GlanceModifier.width((size.width - padding * 2).coerceAtMost(420.dp)), horizontalAlignment = Alignment.CenterHorizontally) {
        if (summary == null) {
            Text(text(R.string.loading), style = TextStyle(color = ink, fontSize = 12.sp))
        } else if (mode == WidgetLayout.COMPACT) {
            val narrow = size.width < 160.dp
            val label = text(R.string.distance_pair, distance(summary.currentMeters), distance(summary.targetMeters))
            val baseSp = if (narrow) 12f else 14f
            val metrics = context.resources.displayMetrics
            val paint = android.graphics.Paint().apply { textSize = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, baseSp, metrics) }
            val available = (size.width.value - 12 - if (narrow) 0 else 44) * metrics.density
            // Reserve the progress row and line padding before fitting tiny host heights.
            val heightLimitSp = ((size.height.value - 32) / 1.4f / context.resources.configuration.fontScale).coerceAtLeast(1f)
            val labelSp = (baseSp * (available / paint.measureText(label)).coerceAtMost(1f)).coerceAtMost(heightLimitSp)
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(color = ink, fontSize = labelSp.sp), maxLines = 1)
                if (!narrow) Text(text(R.string.percent, summary.progressPercent.toInt()), style = TextStyle(color = ink, fontSize = 12f.coerceAtMost(heightLimitSp).sp))
            }
            Spacer(GlanceModifier.height(4.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(summary.progressFraction, GlanceModifier.defaultWeight(), color = ColorProvider(Color(0xFFFF790A)), backgroundColor = ColorProvider(Color(0xFF63707D)))
                if (narrow) { Spacer(GlanceModifier.width(4.dp)); Text(text(R.string.percent, summary.progressPercent.toInt()), style = TextStyle(color = ink, fontSize = 11f.coerceAtMost(heightLimitSp).sp)) }
            }
        } else {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text(R.string.this_week), modifier = GlanceModifier.defaultWeight(), style = TextStyle(color = ink, fontSize = 14.sp))
            Text(text(R.string.add_short), modifier = GlanceModifier.background(ImageProvider(R.drawable.widget_add_background))
                .clickable(actionStartActivity(addIntent)).padding(horizontal = 8.dp, vertical = 8.dp),
                style = TextStyle(color = ColorProvider(Color(0xFF201005)), fontSize = 14.sp))
        }
        Spacer(GlanceModifier.height(8.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text(R.string.distance_pair, distance(summary.currentMeters), distance(summary.targetMeters)), style = TextStyle(color = ink, fontSize = if (mode == WidgetLayout.LARGE) 28.sp else 22.sp))
            Spacer(GlanceModifier.height(8.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(progress = summary.progressFraction, modifier = GlanceModifier.defaultWeight(),
                    color = ColorProvider(Color(0xFFFF790A)), backgroundColor = ColorProvider(Color(0xFF63707D)))
                Spacer(GlanceModifier.width(12.dp))
                Text(text(R.string.percent, summary.progressPercent.toInt()), style = TextStyle(color = ink, fontSize = 18.sp))
            }
            Spacer(GlanceModifier.height(8.dp))
            if (WidgetField.PREVIOUS in preferences.widgetFields) Text(text(R.string.previous_value, distance(summary.previousMeters)), style = TextStyle(color = ColorProvider(Color(0xFFCBD3DB)), fontSize = 12.sp))
            if (mode == WidgetLayout.LARGE) {
                Spacer(GlanceModifier.height(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (WidgetField.REMAINING in preferences.widgetFields) Text(text(R.string.remaining, distance(summary.remainingMeters)), style = TextStyle(color = ink, fontSize = 16.sp))
                    if (WidgetField.DAILY in preferences.widgetFields) {
                        Spacer(GlanceModifier.height(8.dp))
                        Text(text(R.string.daily, distance(kotlin.math.ceil(summary.dailyMeters).toLong())), style = TextStyle(color = ink, fontSize = 16.sp))
                    }
                    if (insights != null && WidgetField.COMPARISON in preferences.widgetFields) {
                        Spacer(GlanceModifier.height(8.dp))
                        val delta = (if (insights.differenceMeters > 0) "+" else "") + distance(insights.differenceMeters)
                        val percent = insights.differencePercent?.let { (if (it > 0) "+" else "") + kotlin.math.round(it).toInt() }
                        Text(if (percent == null) text(R.string.comparison, delta) else text(R.string.comparison_percent, delta, percent), style = TextStyle(color = ink, fontSize = 12.sp))
                    }
                    if (insights != null && WidgetField.STREAK in preferences.widgetFields) {
                        Spacer(GlanceModifier.height(8.dp))
                        Text(context.resources.getQuantityString(R.plurals.streak, insights.streak, insights.streak), style = TextStyle(color = ink, fontSize = 14.sp))
                    }
                }
            }
        }
        }
    }
    }
}

class WeekStepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WeekStepWidget()
}
