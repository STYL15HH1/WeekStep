package com.weekstep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import com.weekstep.R
import com.weekstep.domain.*
import com.weekstep.data.ActivityEntry
import java.time.LocalDate
import java.time.format.TextStyle

fun km(meters: Long): String = java.text.DecimalFormat("0.###").format(meters / 1000.0)

@Composable fun Dashboard(summary: WeeklySummary, recent: List<ActivityEntry>, onAdd: () -> Unit,
    onHistory: () -> Unit, onEdit: (ActivityEntry) -> Unit, treadmillCard: @Composable () -> Unit = {},
    stats: WeeklyActivityStats = WeeklyActivityStats.calculate(emptyList(), LocalDate.now()),
    today: LocalDate = LocalDate.now(), onRun: () -> Unit = onAdd) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row { Text("Week", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            Text("Step", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.primary) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { index ->
                val day = summary.weekStart.plusDays(index.toLong())
                val active = day <= today && day in stats.activeDates
                Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                    color = if (day == today) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent) {
                    Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(if (locale.language == "pl") androidx.compose.ui.res.stringArrayResource(R.array.week_days)[index] else day.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).replace(".", "").uppercase(locale), style = MaterialTheme.typography.labelSmall)
                        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                            Icon(if (active) Icons.Default.CheckCircle else Icons.Default.Circle, null,
                                Modifier.size(if (active) 24.dp else 8.dp), tint = if (active) Color(0xFF26D078) else MaterialTheme.colorScheme.outline)
                        }
                        Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        SportPanel(padding = 14.dp, spacing = 6.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.this_week), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.AutoMirrored.Filled.DirectionsRun, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            }
            Text(stringResource(R.string.distance_value, context.distance(summary.currentMeters)), fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.distance_target, context.distance(summary.targetMeters)), color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { summary.progressFraction }, modifier = Modifier.fillMaxWidth().height(8.dp), gapSize = 0.dp, drawStopIndicator = {})
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.activity_count, stats.activityCount), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.percent, summary.progressPercent.toInt()), color = MaterialTheme.colorScheme.primary)
            }
            Text(if (summary.remainingMeters > 0) stringResource(R.string.remaining, context.distance(summary.remainingMeters)) else stringResource(R.string.goal_reached), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        WeeklyTiles(stats)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onAdd, modifier = Modifier.weight(1f).heightIn(min = 58.dp)) { Icon(Icons.AutoMirrored.Filled.DirectionsWalk, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_walk)) }
            Button(onRun, modifier = Modifier.weight(1f).heightIn(min = 58.dp)) { Icon(Icons.AutoMirrored.Filled.DirectionsRun, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_run)) }
        }
        treadmillCard()
    }
}

@Composable fun WeeklyTiles(stats: WeeklyActivityStats) {
    val context = LocalContext.current
    val labels = listOf(R.string.metric_distance, R.string.metric_time, R.string.metric_calories)
    val values = listOf(stringResource(R.string.distance_value, context.distance(stats.distanceMeters)),
        stats.durationMillis?.let(::durationText) ?: stringResource(R.string.unknown_metric),
        stats.caloriesKcal?.let { stringResource(R.string.calories_value, it) } ?: stringResource(R.string.unknown_metric))
    val icons = listOf(Icons.Default.Route, Icons.Default.Timer, Icons.Default.LocalFireDepartment)
    val colors = listOf(Color(0xFF38B9F1), Color(0xFFB68AFF), Color(0xFFFF6959))
    FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = if (LocalConfiguration.current.fontScale > 1.2f) 1 else 3,
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(3) { i -> SportPanel(Modifier.weight(1f), padding = 10.dp, spacing = 6.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icons[i], null, Modifier.size(18.dp), tint = colors[i])
                Text(stringResource(labels[i]), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(values[i], style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        } }
    }
}

