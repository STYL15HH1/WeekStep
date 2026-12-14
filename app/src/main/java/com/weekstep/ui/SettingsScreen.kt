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
import com.weekstep.domain.InputValidator

@Composable fun SettingsScreen(state: AppState, busy: Boolean, model: WeekStepViewModel, onWidget: () -> Unit, onTreadmill: () -> Unit, onAbout: () -> Unit) {
    val targetMeters = state.summary.targetMeters
    var goal by rememberSaveable(targetMeters) { mutableStateOf(editableKm(targetMeters)) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val meters = InputValidator.distanceMeters(goal)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.weekly_goal), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(goal, { goal = it; saved = false }, label = { Text(stringResource(R.string.weekly_target)) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            enabled = !busy, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = attempted && meters == null,
            supportingText = { Text(if (attempted && meters == null) stringResource(R.string.distance_error) else stringResource(R.string.goal_hint)) })
        Button(onClick = { attempted = true; if (meters != null) model.setGoal(meters) { saved = true } }, enabled = !busy) { Text(stringResource(R.string.save_goal)) }
        if (saved) Text(stringResource(R.string.goal_saved), color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        LanguageSettings(state.preferences, busy, model)
        HorizontalDivider()
        BackupSettings(model, busy)
        HorizontalDivider()
        Text(stringResource(R.string.treadmill), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onTreadmill, Modifier.fillMaxWidth()) { Text(stringResource(R.string.manage_treadmills)) }
        Text(stringResource(R.string.widget_settings), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onWidget, Modifier.fillMaxWidth()) { Text(stringResource(R.string.customize_widget)) }
        Text(stringResource(R.string.about), style = MaterialTheme.typography.titleLarge)
        OutlinedButton(onAbout, Modifier.fillMaxWidth()) { Text(stringResource(R.string.weekstep_information)) }
    }
}
