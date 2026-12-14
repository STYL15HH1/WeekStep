package com.weekstep.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.weekstep.domain.*
import java.time.LocalDate
import java.time.Month
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekstep.R
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable fun StatisticsScreen(state: AppState, busy: Boolean = false, onAccept: () -> Unit = {}, onDismiss: () -> Unit = {}) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val locale = LocalConfiguration.current.locales[0]
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var grid by rememberSaveable { mutableStateOf(false) }
    var year by rememberSaveable { mutableIntStateOf(state.today.year) }
    LaunchedEffect(tab, grid, year) { scroll.scrollTo(0) }
    val entries = state.entries.map { ActivityMetrics(LocalDate.ofEpochDay(it.epochDay), it.distanceMeters, it.durationMillis, it.caloriesKcal) }
    val goals = state.goals.map { GoalChange(LocalDate.ofEpochDay(it.weekStartEpochDay), it.targetMeters) }
    val years = (entries.map { it.date.year } + goals.map { it.monday.year } + state.today.year).filter { it <= state.today.year }.distinct().sortedDescending()
    LaunchedEffect(years) { if (year !in years) year = state.today.year }
    val annual = AnnualStatistics.calculate(entries, goals, year, state.today)
    val stats = when(tab) {
        0 -> state.stats
        1 -> periodStats(entries, state.summary.weekStart.minusWeeks(7), state.today)
        else -> annual.stats
    }
    Column(Modifier.fillMaxSize().testTag("statistics-scroll").verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.statistics), style = MaterialTheme.typography.titleMedium)
        PeriodSelector(listOf(R.string.period_week, R.string.period_eight, R.string.period_year), tab) { tab = it }
        WeeklyTiles(stats)
        if (tab == 2) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ year = years[years.indexOf(year) + 1] }, enabled = years.indexOf(year) < years.lastIndex) { Text("‹", Modifier.clearAndSetSemantics { contentDescription = context.getString(R.string.previous_year) }) }
                Text(year.toString(), style = MaterialTheme.typography.titleMedium)
                TextButton({ year = years[years.indexOf(year) - 1] }, enabled = years.indexOf(year) > 0) { Text("›", Modifier.clearAndSetSemantics { contentDescription = context.getString(R.string.next_year) }) }
            }
            PeriodSelector(listOf(R.string.period_months, R.string.period_weeks), if(grid) 1 else 0) { grid = it == 1 }
        }
        SportPanel(padding = 12.dp, spacing = 6.dp) {
            when(tab) {
                0 -> {
                    DistanceBars(state.chart.days.map { day -> BarData(day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), day.meters,
                        "${day.date}: ${context.getString(R.string.distance_value, context.distance(day.meters))}" + if(day.date == state.today) " · ${context.getString(R.string.today_label)}" else "",
                        highlighted = day.date == state.today) }, "daily-chart")
                    Text(stringResource(R.string.active_days, state.chart.days.count { it.meters > 0 }) + " · " + stringResource(R.string.goal_progress_short, state.summary.progressPercent.toInt()), style = MaterialTheme.typography.bodySmall)
                }
                1 -> {
                    DistanceBars(state.chart.weeks.map { week -> BarData(week.monday.format(DateTimeFormatter.ofPattern("d/M", locale)), week.meters,
                        "${week.monday}: ${context.distance(week.meters)} km · " + (week.goalMeters?.let { context.getString(R.string.week_goal_value, context.distance(it)) } ?: context.getString(R.string.goal_unavailable)) + " · " +
                        context.getString(if(!week.completed) R.string.week_incomplete else if(week.goalMeters == null) R.string.goal_unavailable else if(week.achieved) R.string.week_achieved else R.string.week_below_goal),
                        highlighted = !week.completed, achieved = week.achieved) }, "weekly-chart")
                    Text(stringResource(R.string.chart_week_legend), style = MaterialTheme.typography.labelSmall)
                    Text(pluralStringResource(R.plurals.streak, state.insights.streak, state.insights.streak), style = MaterialTheme.typography.bodySmall)
                }
                else -> if(grid) {
                    Text(stringResource(R.string.iso_year, year), style = MaterialTheme.typography.titleSmall)
                    GoalGrid(annual.weeks)
                    Text(stringResource(R.string.goals_ratio, annual.achieved, annual.eligible,
                        if(annual.eligible == 0) "—" else "${annual.achieved * 100 / annual.eligible}%"), style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.grid_legend), style = MaterialTheme.typography.labelSmall)
                } else {
                    Text(stringResource(R.string.calendar_year, year), style = MaterialTheme.typography.titleSmall)
                    DistanceBars(annual.months.map { month -> BarData(Month.of(month.month).getDisplayName(TextStyle.NARROW, locale), month.meters,
                        "${Month.of(month.month).getDisplayName(TextStyle.FULL, locale)} $year: ${context.distance(month.meters)} km") }, "monthly-chart")
                }
            }
        }
        if(tab == 2) Text(stringResource(R.string.year_summary, stats.activityCount, stats.activeDates.size, context.distance(annual.bestWeekMeters)), style = MaterialTheme.typography.bodySmall)
        if(tab == 0) GoalSuggestionCard(state, busy, onAccept, onDismiss)
    }
}

@Composable private fun PeriodSelector(labels: List<Int>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(selected == index, { onSelect(index) }, label = { Text(stringResource(label), style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.weight(1f).testTag("period-$label"))
        }
    }
}

@Composable private fun GoalGrid(weeks: List<GoalWeek>) {
    val context = LocalContext.current
    val symbols = mapOf(GoalStatus.ACHIEVED to "✓", GoalStatus.MISSED to "−", GoalStatus.IN_PROGRESS to "•", GoalStatus.FUTURE to "·", GoalStatus.UNAVAILABLE to "?")
    Column(Modifier.testTag("goal-grid"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        weeks.chunked(8).forEach { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            row.forEach { week ->
                val label = when(week.status) { GoalStatus.ACHIEVED -> R.string.week_achieved; GoalStatus.MISSED -> R.string.week_below_goal; GoalStatus.IN_PROGRESS -> R.string.week_incomplete; GoalStatus.FUTURE -> R.string.future_week; GoalStatus.UNAVAILABLE -> R.string.goal_unavailable }
                Text("${weeks.indexOf(week)+1}${symbols.getValue(week.status)}", Modifier.weight(1f).background(if(week.status == GoalStatus.ACHIEVED) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small).padding(vertical = 4.dp)
                    .clearAndSetSemantics { contentDescription = "${week.monday}: ${context.getString(label)}, ${context.distance(week.meters)} km" }, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp, lineHeight = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            repeat(8-row.size) { Spacer(Modifier.weight(1f)) }
        } }
    }
}

@Composable internal fun GoalSuggestionCard(state: AppState, busy: Boolean, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val week = state.summary.weekStart.plusWeeks(1)
    val target = state.insights.suggestedTargetMeters
    if (state.nextWeekGoal != null) Text(stringResource(R.string.scheduled_goal, context.distance(state.nextWeekGoal), week.toString()))
    else if (target != null && state.preferences.dismissedGoalWeek != week.toEpochDay()) {
        SportPanel(padding = 14.dp, spacing = 8.dp) {
            Text(stringResource(R.string.suggested_goal, context.distance(target)), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onDismiss, enabled = !busy) { Text(stringResource(R.string.dismiss_suggestion)) }
                Button(onAccept, enabled = !busy) { Text(stringResource(R.string.set_goal, context.distance(target))) }
            }
        }
    }
}

private data class BarData(val label: String, val meters: Long, val description: String, val highlighted: Boolean = false, val achieved: Boolean = false)

@Composable private fun DistanceBars(bars: List<BarData>, tag: String) {
    val config = LocalConfiguration.current
    val max = bars.maxOfOrNull { it.meters }?.coerceAtLeast(1) ?: 1
    BoxWithConstraints(Modifier.fillMaxWidth().testTag(tag)) {
        val chartWidth = if (config.fontScale > 1.2f) maxOf(maxWidth, 480.dp) else maxWidth
        Box(Modifier.horizontalScroll(rememberScrollState())) {
        // Scroll at large type instead of shrinking labels or clipping values.
        Row(Modifier.width(chartWidth), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            bars.forEach { bar ->
                Column(Modifier.weight(1f).clearAndSetSemantics { contentDescription = bar.description }
                    .background(if (bar.highlighted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small)
                    .padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (tag != "monthly-chart") Text(java.text.DecimalFormat("0.#", java.text.DecimalFormatSymbols(config.locales[0])).format(bar.meters / 1000.0), fontSize = 10.sp)
                    Box(Modifier.height(90.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.width(14.dp).height(if (bar.meters == 0L) 2.dp else (bar.meters.toFloat() / max * 84).coerceAtLeast(3f).dp)
                            .background(if (bar.meters == 0L) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small))
                    }
                    Text(bar.label, fontSize = 10.sp)
                    Text(if (bar.achieved) "✓" else if (bar.highlighted && tag == "weekly-chart") "*" else "", fontSize = 10.sp)
                }
            }
        }
    }
}
}
