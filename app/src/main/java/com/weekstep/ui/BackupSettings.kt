package com.weekstep.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.weekstep.R
import com.weekstep.backup.*
import java.time.LocalDate

@Composable fun BackupSettings(model: WeekStepViewModel, busy: Boolean) {
    val context=LocalContext.current
    val state by model.backupState.collectAsState()
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { model.exportBackup(context.contentResolver,it) } }
    val load=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { model.previewBackup(context.contentResolver,it) } }
    BackupContent(state,busy,{ export.launch("WeekStep-backup-${LocalDate.now()}.json") },{ load.launch(arrayOf("application/json","text/plain","application/octet-stream")) },model::cancelBackup,model::importBackup)
}

@Composable internal fun BackupContent(state: BackupUiState, busy: Boolean, onExport: () -> Unit, onLoad: () -> Unit, onCancel: () -> Unit, onImport: (ImportMode) -> Unit) {
    val context = LocalContext.current
    var confirm by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().testTag("backup-section"), verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(context.getString(R.string.backup_title),style=MaterialTheme.typography.titleLarge)
        Text(context.getString(R.string.backup_privacy),style=MaterialTheme.typography.bodySmall)
        OutlinedButton(onExport,Modifier.fillMaxWidth(),enabled=!busy) { Text(context.getString(R.string.backup_export)) }
        OutlinedButton(onLoad,Modifier.fillMaxWidth(),enabled=!busy) { Text(context.getString(R.string.backup_import)) }
        state.message?.let { Text(context.getString(it),style=MaterialTheme.typography.bodySmall) }
    }
    val preview=state.preview
    if(preview != null) AlertDialog(onDismissRequest={ if(!busy) onCancel() }, title={ Text(context.getString(R.string.backup_preview)) }, text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(context.getString(R.string.backup_counts,preview.activityAdds,preview.activitySkips,preview.activityConflicts,preview.goalAdds,preview.goalSkips,preview.goalConflicts))
            Text(context.getString(R.string.backup_policy))
            Text(context.getString(R.string.backup_guard),style=MaterialTheme.typography.bodySmall)
            OutlinedButton({ confirm=true },enabled=!busy,modifier=Modifier.testTag("restore-backup")) { Text(context.getString(R.string.backup_restore)) }
        }
    }, confirmButton={ TextButton({ onImport(ImportMode.MERGE) },enabled=!busy) { Text(context.getString(R.string.backup_merge)) } }, dismissButton={ TextButton(onCancel,enabled=!busy) { Text(context.getString(R.string.cancel)) } })
    if(confirm && preview != null) AlertDialog(onDismissRequest={ if(!busy) confirm=false },title={ Text(context.getString(R.string.backup_restore)) },text={
        Text(context.getString(R.string.backup_replace_warning,preview.existingActivities,preview.existingGoals,state.document!!.activities.size,state.document.goals.size), Modifier.verticalScroll(rememberScrollState()))
    },confirmButton={ TextButton({ confirm=false; onImport(ImportMode.REPLACE) },enabled=!busy,modifier=Modifier.testTag("confirm-restore")) { Text(context.getString(R.string.backup_confirm)) } },dismissButton={ TextButton({ confirm=false },enabled=!busy) { Text(context.getString(R.string.cancel)) } })
}
