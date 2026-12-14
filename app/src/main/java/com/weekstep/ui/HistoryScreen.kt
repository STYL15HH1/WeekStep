package com.weekstep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.weekstep.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.weekstep.data.ActivityEntry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.ui.Alignment

@Composable fun ActivityRow(entry: ActivityEntry, onClick: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer) {
                Icon(if (entry.type == "RUNNING") Icons.AutoMirrored.Filled.DirectionsRun else Icons.AutoMirrored.Filled.DirectionsWalk,
                    contentDescription = null, modifier = Modifier.padding(12.dp).size(24.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Column(Modifier.weight(1f)) {
                Text(if (entry.type == "RUNNING") stringResource(R.string.running) else stringResource(R.string.walking), style = MaterialTheme.typography.titleMedium)
                entry.durationMillis?.let { Text(durationText(it), style = MaterialTheme.typography.bodySmall) }
                entry.caloriesKcal?.let { Text(stringResource(R.string.calories_value, it), style = MaterialTheme.typography.bodySmall) }
                if (entry.source == "TREADMILL") Text(stringResource(R.string.treadmill_source), style = MaterialTheme.typography.bodySmall)
                Text(LocalDate.ofEpochDay(entry.epochDay).format(DateTimeFormatter.ofPattern("d MMM yyyy", LocalConfiguration.current.locales[0])),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(R.string.distance_value, LocalContext.current.distance(entry.distanceMeters)), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable fun HistoryScreen(entries: List<ActivityEntry>, busy: Boolean, onEdit: (ActivityEntry) -> Unit, onDelete: (ActivityEntry, () -> Unit) -> Unit) {
    var selected by remember { mutableStateOf<ActivityEntry?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.activity_history), style = MaterialTheme.typography.titleMedium) }
        if (entries.isEmpty()) item { Text(stringResource(R.string.empty_history)) }
        items(entries, key = { it.id }) { entry -> ActivityRow(entry) { selected = entry } }
    }
    selected?.let { entry ->
        AlertDialog(onDismissRequest = { if (!busy) { selected = null; confirmDelete = false } },
            title = { Text(if (confirmDelete) stringResource(R.string.delete_title) else stringResource(R.string.activity_options)) },
            text = { Text(if (confirmDelete) stringResource(R.string.delete_body, LocalContext.current.distance(entry.distanceMeters)) else stringResource(R.string.activity_details, LocalContext.current.distance(entry.distanceMeters), LocalDate.ofEpochDay(entry.epochDay).toString())) },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    if (confirmDelete) onDelete(entry) { selected = null; confirmDelete = false }
                    else { selected = null; onEdit(entry) }
                }) { Text(if (confirmDelete) stringResource(R.string.delete) else stringResource(R.string.edit)) }
            },
            dismissButton = {
                Row {
                    if (!confirmDelete) TextButton(enabled = !busy, onClick = { confirmDelete = true }) { Text(stringResource(R.string.delete)) }
                    TextButton(enabled = !busy, onClick = { selected = null; confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
                }
            })
    }
}
