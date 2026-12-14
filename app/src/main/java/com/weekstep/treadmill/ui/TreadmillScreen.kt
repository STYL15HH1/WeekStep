package com.weekstep.treadmill.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.weekstep.R
import com.weekstep.treadmill.ble.BlePermissionManager
import com.weekstep.treadmill.data.SessionResult
import com.weekstep.treadmill.data.displayStatus
import com.weekstep.treadmill.domain.TreadmillState
import com.weekstep.treadmill.protocol.ConnectionState
import com.weekstep.ui.distance

@Composable fun TreadmillScreen(onBack: () -> Unit, onControls: () -> Unit = {}, model: TreadmillViewModel = viewModel()) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var permitted by remember { mutableStateOf(BlePermissionManager.granted(context)) }
    var confirmedProfile by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permitted = BlePermissionManager.granted(context) }
    val connection by model.connection.collectAsStateWithLifecycle()
    val devices by model.devices.collectAsStateWithLifecycle()
    val scanning by model.scanning.collectAsStateWithLifecycle()
    val scanError by model.scanError.collectAsStateWithLifecycle()
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) model.stopScan()
            if (event == Lifecycle.Event.ON_RESUME) permitted = BlePermissionManager.granted(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); model.stopScan() }
    }
    val idle = connection.state in setOf(ConnectionState.DISCONNECTED, ConnectionState.ERROR)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.manage_treadmills), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.telemetry_test_info))
        Text(stringResource(R.string.profile_verified), style = MaterialTheme.typography.bodySmall)
        if (!permitted) {
            Text(stringResource(R.string.permission_needed))
            Button({ request.launch(BlePermissionManager.required + if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()) }) {
                Text(stringResource(R.string.grant_permission))
            }
        } else if (idle) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(confirmedProfile, { confirmedProfile = it })
                Text(stringResource(R.string.profile_confirmation))
            }
            Button(model::scan, enabled = !scanning) { Text(stringResource(if (scanning) R.string.scanning else R.string.scan)) }
        }
        if (scanError) Text(stringResource(R.string.bluetooth_unavailable))
        Text(stringResource(connection.displayStatus().label()))
        if (connection.state == ConnectionState.READY) TextButton(onControls) { Text(stringResource(R.string.open_controls)) }
        if (!idle) OutlinedButton(model::disconnect) { Text(stringResource(R.string.disconnect)) }
        if (idle && permitted) {
            if (devices.isEmpty()) Text(stringResource(R.string.no_devices), style = MaterialTheme.typography.bodySmall)
            devices.forEach { device ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(device.name ?: stringResource(R.string.unknown_device))
                        Text(device.address, style = MaterialTheme.typography.bodySmall)
                        if (model.supports(device)) {
                            Button({ model.connect(device) }, enabled = confirmedProfile) { Text(stringResource(R.string.connect)) }
                        } else Text(stringResource(R.string.unsupported_device))
                    }
                }
            }
        }
        val counters = connection.diagnostics
        Text(stringResource(R.string.telemetry_counters, counters.notifications, counters.validPackets, counters.heartbeats), style = MaterialTheme.typography.bodySmall)
        if (counters.rejectedPackets > 0) Text(stringResource(R.string.packet_rejected))
        connection.telemetry?.let { telemetry ->
            Text(stringResource(when (telemetry.state) {
                TreadmillState.STARTING -> R.string.state_starting; TreadmillState.RUNNING -> R.string.state_running
                TreadmillState.PAUSED -> R.string.state_paused; TreadmillState.STOPPED -> R.string.state_stopped
            }), style = MaterialTheme.typography.titleLarge)
            val capabilities = connection.capabilities
            if (capabilities.currentSpeed) telemetry.currentSpeedKmh?.let { Text(stringResource(R.string.current_speed, context.distance((it * 1000).toLong()))) }
            if (capabilities.targetSpeed) telemetry.targetSpeedKmh?.let { Text(stringResource(R.string.target_speed, context.distance((it * 1000).toLong()))) }
            if (capabilities.maxSpeed) telemetry.maxSpeedKmh?.let { Text(stringResource(R.string.maximum_speed, context.distance((it * 1000).toLong()))) }
            if (capabilities.distance) telemetry.distanceMeters?.let { Text(stringResource(R.string.workout_distance, context.distance(it))) }
            if (capabilities.duration) telemetry.durationMillis?.let { Text(stringResource(R.string.duration_value, it / 1000)) }
            if (telemetry.firmwareVersion != null && telemetry.deviceType != null) Text(stringResource(R.string.firmware_value, telemetry.firmwareVersion, telemetry.deviceType))
        }
        if (connection.saveError) Text(stringResource(R.string.session_error))
        when (connection.session) {
            SessionResult.OPEN -> Text(stringResource(R.string.session_open))
            SessionResult.SAVED -> Text(stringResource(R.string.session_saved))
            SessionResult.REVIEW -> Text(stringResource(R.string.session_review))
            SessionResult.NONE -> Unit
        }
    }
}
