package com.weekstep.treadmill.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.weekstep.R
import com.weekstep.treadmill.ble.BlePermissionManager
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.protocol.ConnectionState
import com.weekstep.treadmill.protocol.pitpat.*
import com.weekstep.ui.distance
import com.weekstep.treadmill.domain.TreadmillDevice

@Composable fun HomeTreadmillCard(onManage: () -> Unit, onControls: () -> Unit, model: TreadmillViewModel = viewModel()) {
    val context = LocalContext.current
    val connection by model.connection.collectAsStateWithLifecycle()
    val remembered by model.homeDevice.collectAsStateWithLifecycle()
    val device = connection.device ?: remembered
    HomeTreadmillContent(connection, device, onManage, onControls,
        onConnect = { if (device != null && BlePermissionManager.granted(context)) model.connect(device) else onManage() },
        onStart = { model.command { start() }; onControls() })
}

@Composable internal fun HomeTreadmillContent(connection: TreadmillConnection, device: TreadmillDevice?,
    onManage: () -> Unit, onControls: () -> Unit, onConnect: () -> Unit, onStart: () -> Unit) {
    val context = LocalContext.current
    val idle = connection.state in setOf(ConnectionState.DISCONNECTED, ConnectionState.ERROR)
    val telemetry = connection.telemetry.takeIf { connection.state == ConnectionState.READY &&
        it?.state in setOf(com.weekstep.treadmill.domain.TreadmillState.RUNNING, com.weekstep.treadmill.domain.TreadmillState.PAUSED) }

    com.weekstep.ui.SportPanel(padding = 12.dp, spacing = 6.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.home_treadmill), style = MaterialTheme.typography.titleMedium)
                    device?.let { Text(it.name?.takeIf(String::isNotBlank) ?: stringResource(R.string.unknown_device), style = MaterialTheme.typography.bodySmall) }
                    Text(stringResource(connection.displayStatus().label()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.ble_label), style = MaterialTheme.typography.labelSmall)
                    if (telemetry != null) {
                        telemetry.distanceMeters?.let { Text(stringResource(R.string.distance_value, context.distance(it)), style = MaterialTheme.typography.titleMedium) }
                        telemetry.currentSpeedKmh?.let { Text(stringResource(R.string.speed_value, context.distance((it * 1000).toLong())), style = MaterialTheme.typography.bodySmall) }
                        telemetry.durationMillis?.let { Text(stringResource(R.string.workout_time, it / 60000, (it / 1000) % 60), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            when {
                device == null -> TextButton(onManage) { Text(stringResource(R.string.configure_treadmill)) }
                idle -> Button(onConnect) { Text(stringResource(R.string.connect)) }
                else -> Button(onControls, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.open_controls)) }
            }
        }
    }
}

