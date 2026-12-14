package com.weekstep.treadmill.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.weekstep.R
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.protocol.*
import com.weekstep.treadmill.protocol.pitpat.*
import com.weekstep.ui.distance
import kotlin.math.round
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import com.weekstep.ui.durationText

internal fun TreadmillStatus.label(): Int = when (this) {
    TreadmillStatus.DISCONNECTED -> R.string.connection_idle
    TreadmillStatus.CONNECTING -> R.string.connection_connecting
    TreadmillStatus.CONNECTED -> R.string.status_connected
    TreadmillStatus.READY -> R.string.status_ready
    TreadmillStatus.STARTING -> R.string.state_starting
    TreadmillStatus.RUNNING -> R.string.state_running
    TreadmillStatus.PAUSED -> R.string.state_paused
    TreadmillStatus.STOPPING -> R.string.status_stopping
    TreadmillStatus.LOST -> R.string.status_lost
}

@Composable internal fun StartWorkoutDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.start_workout)) },
        text = { Text(stringResource(R.string.start_confirmation)) },
        confirmButton = { TextButton(onConfirm) { Text(stringResource(R.string.start_at_one)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable fun TreadmillControlsScreen(onBack: () -> Unit, model: TreadmillViewModel = viewModel()) {
    val connection by model.connection.collectAsStateWithLifecycle()
    TreadmillControlsContent(connection, onBack, model::command)
}

@Composable internal fun TreadmillControlsContent(connection: TreadmillConnection, onBack: () -> Unit,
    onCommand: (suspend TreadmillControls.() -> Unit) -> Unit) {
    val context = LocalContext.current
    val telemetry = connection.telemetry
    val capabilities = connection.capabilities
    var confirmStart by remember { mutableStateOf(false) }
    var showSafety by remember { mutableStateOf(false) }
    fun allowed(action: MotorAction, speed: Double = 1.0) = connection.state == ConnectionState.READY && !connection.commandPending &&
        telemetry != null && Ba04ControlPolicy.allowed(MotorCommand(action, speed), telemetry)
    val baseline = telemetry?.targetSpeedKmh?.takeIf { it.isFinite() && it >= 1.0 }
        ?: telemetry?.currentSpeedKmh?.takeIf { it.isFinite() } ?: 1.0
    val down = (round(baseline * 10) - 1) / 10
    val up = (round(baseline * 10) + 1) / 10
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onBack) { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            Column {
                Text(stringResource(R.string.pilot_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.device_status_line,
                    stringResource(if (connection.displayStatus() == TreadmillStatus.READY) R.string.status_connected else connection.displayStatus().label()),
                    connection.device?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_device)), style = MaterialTheme.typography.labelSmall,
                    color = if (connection.state == ConnectionState.READY) androidx.compose.ui.graphics.Color(0xFF26D078) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        com.weekstep.ui.SportPanel(padding = 14.dp, spacing = 8.dp) {
            Text(stringResource(R.string.live_speed), modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(telemetry?.currentSpeedKmh?.let { String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0], "%.1f", it) } ?: stringResource(R.string.unknown_metric),
                    fontSize = 60.sp, lineHeight = 64.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.speed_value, ""), Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            telemetry?.targetSpeedKmh?.let { Text(stringResource(R.string.target_speed, context.distance((it * 1000).toLong())), modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            HorizontalDivider()
            val labels = listOf(R.string.metric_time, R.string.metric_distance, R.string.metric_calories)
            val values = listOf(telemetry?.durationMillis?.let(::durationText) ?: stringResource(R.string.unknown_metric),
                telemetry?.distanceMeters?.let { stringResource(R.string.distance_value, context.distance(it)) } ?: stringResource(R.string.unknown_metric),
                telemetry?.caloriesKcal?.let { stringResource(R.string.calories_value, it) } ?: stringResource(R.string.unknown_metric))
            FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = if (androidx.compose.ui.platform.LocalConfiguration.current.fontScale > 1.2f) 1 else 3,
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { i -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(listOf(Icons.Default.Timer, Icons.Default.Route, Icons.Default.LocalFireDepartment)[i], null,
                        Modifier.size(26.dp), tint = listOf(Color(0xFFB68AFF), Color(0xFF38B9F1), Color(0xFFFF6959))[i])
                    Text(stringResource(labels[i]), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(values[i], style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                } }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton({ onCommand { setSpeed(down) } }, enabled = capabilities.speedControl && allowed(MotorAction.SPEED, down), modifier = Modifier.weight(1f).heightIn(min = 76.dp).testTag("speed-down")) { Text(stringResource(R.string.speed_down).replace(" km/h", "\nkm/h"), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
            val paused = telemetry?.state == com.weekstep.treadmill.domain.TreadmillState.PAUSED
            val stopped = telemetry?.state == com.weekstep.treadmill.domain.TreadmillState.STOPPED
            Button({ when { stopped -> confirmStart = true; paused -> onCommand { resume() }; else -> onCommand { pause() } } },
                enabled = when { stopped -> capabilities.start && allowed(MotorAction.START); paused -> capabilities.resume && allowed(MotorAction.RESUME); else -> capabilities.pause && allowed(MotorAction.PAUSE) },
                modifier = Modifier.weight(1.2f).heightIn(min = 80.dp), shape = androidx.compose.foundation.shape.RoundedCornerShape(40.dp)) {
                Icon(if (stopped || paused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = stringResource(when { stopped -> R.string.start_workout; paused -> R.string.resume_workout; else -> R.string.pause_workout }), modifier = Modifier.size(38.dp))
            }
            OutlinedButton({ onCommand { setSpeed(up) } }, enabled = capabilities.speedControl && allowed(MotorAction.SPEED, up), modifier = Modifier.weight(1f).heightIn(min = 76.dp).testTag("speed-up")) { Text(stringResource(R.string.speed_up).replace(" km/h", "\nkm/h"), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        com.weekstep.ui.SportPanel(padding = 14.dp, spacing = 8.dp) {
            Text(stringResource(R.string.quick_speeds), style = MaterialTheme.typography.titleMedium)
            FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = if (androidx.compose.ui.platform.LocalConfiguration.current.fontScale > 1.2f) 2 else 4,
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3.0, 4.0, 5.0, 6.0).forEach { speed ->
                    val active = connection.state == ConnectionState.READY && telemetry?.currentSpeedKmh == speed
                    OutlinedButton(onClick = { onCommand { setSpeed(speed) } }, enabled = capabilities.speedControl && allowed(MotorAction.SPEED, speed),
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp).testTag("speed-$speed").semantics { selected = active },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp), contentPadding = PaddingValues(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) Color(0xFFA96B3E) else Color(0xFF38434D)),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (active) Color(0xFF693B20) else Color(0xFF1B242C),
                            contentColor = if (active) Color(0xFFFFC191) else Color(0xFFE0E5EA))) {
                        Text(String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0], "%.1f", speed), style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
        if (connection.commandPending) Text(stringResource(R.string.control_pending))
        if (connection.commandError) Text(stringResource(R.string.control_error))
        OutlinedButton({ onCommand { stop() } }, enabled = capabilities.stop && allowed(MotorAction.STOP), modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.stop_workout)) }
        Text(stringResource(R.string.pause_before_stop), Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (telemetry?.state == com.weekstep.treadmill.domain.TreadmillState.PAUSED) Text(stringResource(R.string.resume_hint), style = MaterialTheme.typography.bodySmall)
        TextButton({ showSafety = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
            Icon(Icons.Default.Info, stringResource(R.string.safety_details), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.safety_compact), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showSafety) AlertDialog(onDismissRequest = { showSafety = false }, title = { Text(stringResource(R.string.safety_details)) },
        text = { Text(stringResource(R.string.start_confirmation) + "\n\n" + stringResource(R.string.remote_fallback) + "\n\n" + stringResource(R.string.pause_before_stop)) },
        confirmButton = { TextButton({ showSafety = false }) { Text(stringResource(android.R.string.ok)) } })
    if (confirmStart) StartWorkoutDialog({ confirmStart = false }) {
        confirmStart = false
        if (allowed(MotorAction.START)) onCommand { start() }
    }
}
