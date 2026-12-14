package com.weekstep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.weekstep.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.weekstep.data.ActivityEntry
import com.weekstep.domain.InputValidator
import java.time.LocalDate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.shape.RoundedCornerShape


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityForm(entry: ActivityEntry?, busy: Boolean, onSave: (ActivityEntry) -> Unit, onCancel: () -> Unit, initialType: String = "WALKING") {
    var type by rememberSaveable(entry?.id) { mutableStateOf(entry?.type ?: initialType) }
    var distance by rememberSaveable(entry?.id) { mutableStateOf(entry?.let { editableKm(it.distanceMeters) } ?: "") }
    var date by rememberSaveable(entry?.id) { mutableStateOf(entry?.let { LocalDate.ofEpochDay(it.epochDay).toString() } ?: LocalDate.now().toString()) }
    var duration by rememberSaveable(entry?.id) { mutableStateOf(entry?.durationMillis?.let(::durationText) ?: "") }
    var calories by rememberSaveable(entry?.id) { mutableStateOf(entry?.caloriesKcal?.toString() ?: "") }
    val durationMillis = com.weekstep.domain.ActivityMetrics.duration(duration)
    val kcal = com.weekstep.domain.ActivityMetrics.calories(calories)
    val validDuration = durationMillis != null || (entry != null && entry.durationMillis == null && duration.isBlank())
    val validCalories = calories.isBlank() || kcal != null
    var showDatePicker by remember { mutableStateOf(false) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val meters = InputValidator.distanceMeters(distance)
    val day = InputValidator.activityDate(date, LocalDate.now())
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    Column(Modifier.fillMaxWidth().testTag("activity-form").verticalScroll(rememberScrollState()).heightIn(min = viewportHeight).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            IconButton(onCancel, enabled = !busy, modifier = Modifier.align(Alignment.CenterStart)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cancel)) }
            Text(if (entry == null) stringResource(R.string.add_activity) else stringResource(R.string.edit_activity), modifier = Modifier.padding(horizontal = 48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("WALKING" to stringResource(R.string.walking), "RUNNING" to stringResource(R.string.running)).forEach { (value, label) ->
                FilterChip(selected = type == value, onClick = { type = value }, label = { Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(if (value == "RUNNING") Icons.AutoMirrored.Filled.DirectionsRun else Icons.AutoMirrored.Filled.DirectionsWalk, null, Modifier.size(26.dp))
                    Text(label, style = MaterialTheme.typography.titleSmall)
                } }, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 64.dp), shape = RoundedCornerShape(12.dp))
            }
        }
        Spacer(Modifier.weight(0.2f))
        FormFieldRow(Icons.Default.DateRange, stringResource(R.string.date_short)) {
            val fieldDescription = stringResource(R.string.date_label)
        OutlinedTextField(date, { date = it }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription }, shape = RoundedCornerShape(12.dp), colors = formInputColors(), singleLine = true,
            trailingIcon = { IconButton({ showDatePicker = true }, enabled = !busy) { Icon(Icons.Default.ExpandMore, fieldDescription) } },
            enabled = !busy, isError = attempted && day == null,
            supportingText = if (attempted && day == null) { { Text(stringResource(R.string.date_error)) } } else null)
        }
        FormFieldRow(Icons.Default.Route, stringResource(R.string.distance_label)) {
            val fieldDescription = stringResource(R.string.distance_label)
        OutlinedTextField(distance, { distance = it }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription },
            shape = RoundedCornerShape(12.dp), colors = formInputColors(), singleLine = true, enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = attempted && meters == null,
            trailingIcon = { Row {
                IconButton(onClick = { distance = editableKm(((meters ?: 0) - 500).coerceAtLeast(0)) }, enabled = !busy && meters != null) { Icon(Icons.Default.Remove, stringResource(R.string.decrease)) }
                IconButton(onClick = { distance = editableKm(((meters ?: 0) + 500).coerceAtMost(1_000_000)) }, enabled = !busy && (meters != null || distance.isBlank() || distance == "0")) { Icon(Icons.Default.Add, stringResource(R.string.increase)) }
            } },
            supportingText = if (attempted && meters == null) { { Text(stringResource(R.string.distance_error)) } } else null)
        }
        FlowRow(Modifier.fillMaxWidth().testTag("distance-presets"), maxItemsInEachRow = if (LocalConfiguration.current.fontScale > 1.2f || LocalConfiguration.current.screenWidthDp < 360) 3 else 5, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1L, 3L, 5L, 10L, 12L).forEach { value ->
                OutlinedButton(onClick = { distance = value.toString() }, enabled = !busy,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("distance-preset-$value"),
                    shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 2.dp)) {
                    Text(stringResource(R.string.distance_value, value.toString()), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.weight(0.2f))
        FormFieldRow(Icons.Default.Timer, stringResource(R.string.duration_label)) {
            val fieldDescription = stringResource(R.string.duration_label)
        OutlinedTextField(duration, { duration = it }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription }, placeholder = { Text("00:00:00") }, shape = RoundedCornerShape(12.dp), colors = formInputColors(), singleLine = true, enabled = !busy,
            isError = attempted && !validDuration,
            supportingText = if (attempted && !validDuration) { { Text(stringResource(R.string.duration_error)) } } else null)
        }
        FormFieldRow(Icons.Default.LocalFireDepartment, stringResource(R.string.calories_label)) {
            val fieldDescription = stringResource(R.string.calories_label)
        OutlinedTextField(calories, { calories = it }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = fieldDescription }, shape = RoundedCornerShape(12.dp), colors = formInputColors(), singleLine = true, enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = attempted && !validCalories,
            supportingText = if (attempted && !validCalories) { { Text(stringResource(R.string.calories_error)) } } else null)
        }
        Spacer(Modifier.weight(0.2f))
        if (meters != null) {
            val metrics = com.weekstep.domain.ActivityMetrics(day ?: LocalDate.now(), meters, durationMillis, kcal)
            SportPanel(padding = 12.dp, spacing = 4.dp) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.activity_summary), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(if (type == "RUNNING") R.string.running else R.string.walking), style = MaterialTheme.typography.bodySmall)
                }
                FormSummaryLine(stringResource(R.string.metric_distance), stringResource(R.string.distance_value, LocalContext.current.distance(meters)))
                FormSummaryLine(stringResource(R.string.metric_time), durationMillis?.let(::durationText) ?: stringResource(R.string.unknown_metric))
                metrics.paceSeconds?.let { FormSummaryLine(stringResource(R.string.average_pace), stringResource(R.string.pace_value, "%d:%02d".format(it / 60, it % 60))) }
                metrics.averageSpeedKmh?.let { FormSummaryLine(stringResource(R.string.average_speed), stringResource(R.string.speed_value, LocalContext.current.distance((it * 1000).toLong()))) }
                FormSummaryLine(stringResource(R.string.metric_calories), kcal?.let { stringResource(R.string.calories_value, it) } ?: stringResource(R.string.unknown_metric))
            }
        }
        Spacer(Modifier.weight(0.4f))
        Button(onClick = {
            attempted = true
            if (meters != null && day != null && validDuration && validCalories) onSave(entry?.copy(type = type, distanceMeters = meters, epochDay = day.toEpochDay(), durationMillis = durationMillis, caloriesKcal = kcal)
                ?: ActivityEntry(type = type, distanceMeters = meters, epochDay = day.toEpochDay(), durationMillis = durationMillis, caloriesKcal = kcal))
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("save-activity"), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(8.dp)); Text(if (busy) stringResource(R.string.saving) else stringResource(R.string.save_activity)) }
    }
    }
    if (showDatePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = (day ?: LocalDate.now()).toEpochDay() * 86400000,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / 86400000 <= LocalDate.now().toEpochDay()
            })
        DatePickerDialog(onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton({ picker.selectedDateMillis?.let { date = LocalDate.ofEpochDay(it / 86400000).toString() }; showDatePicker = false }) { Text(stringResource(android.R.string.ok)) } },
            dismissButton = { TextButton({ showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }) { DatePicker(picker) }
    }

}

fun editableKm(meters: Long): String = java.math.BigDecimal.valueOf(meters, 3).stripTrailingZeros().toPlainString()

fun durationText(millis: Long): String = "%02d:%02d:%02d".format(java.util.Locale.ROOT, millis / 3600000, millis / 60000 % 60, millis / 1000 % 60)

@Composable private fun FormSummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
    }
}

@Composable fun SummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
    }
}


@Composable private fun formInputColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)

@Composable private fun FormFieldRow(icon: ImageVector, label: String, field: @Composable () -> Unit) {
    val stacked = LocalConfiguration.current.fontScale > 1.2f || LocalConfiguration.current.screenWidthDp < 360
    val caption: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { caption(); field() }
    else Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.width(116.dp)) { caption() }
        Box(Modifier.weight(1f)) { field() }
    }
}
