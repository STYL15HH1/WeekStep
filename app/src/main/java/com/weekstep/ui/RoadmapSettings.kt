package com.weekstep.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.weekstep.R
import com.weekstep.data.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable internal fun LanguageSettings(preferences: AppPreferences, busy: Boolean, model: WeekStepViewModel) {
    LanguageOptions(preferences, busy, model::setLanguage)
}

@Composable internal fun LanguageOptions(preferences: AppPreferences, busy: Boolean, onLanguage: (AppLanguage) -> Unit) {
    Text(stringResource(R.string.language), style = MaterialTheme.typography.titleLarge)
    FlowRow(Modifier.fillMaxWidth().testTag("language-options"), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        AppLanguage.entries.forEach { language ->
            FilterChip(preferences.language == language, { onLanguage(language) }, enabled = !busy, modifier = Modifier.testTag("language-${language.name}"),
                label = { Text(stringResource(when(language) {
                    AppLanguage.SYSTEM -> R.string.system_default; AppLanguage.ENGLISH -> R.string.english; AppLanguage.POLISH -> R.string.polish
                    AppLanguage.SPANISH -> R.string.spanish; AppLanguage.GERMAN -> R.string.german; AppLanguage.PORTUGUESE -> R.string.portuguese
                    AppLanguage.ITALIAN -> R.string.italian; AppLanguage.KOREAN -> R.string.korean; AppLanguage.JAPANESE -> R.string.japanese
                })) })
        }
    }
}

@Composable internal fun WidgetSettingsScreen(preferences: AppPreferences, busy: Boolean, model: WeekStepViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    TextButton(onBack) { Text(stringResource(R.string.back)) }
    Text(stringResource(R.string.widget_settings), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(R.string.widget_help), style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WidgetPreset.entries.forEach { preset ->
            FilterChip(preferences.widgetFields == preset.fields, { model.setWidgetFields(preset.fields) }, enabled = !busy,
                label = { Text(stringResource(when(preset) { WidgetPreset.MINIMAL -> R.string.minimal; WidgetPreset.STANDARD -> R.string.standard; WidgetPreset.DETAILED -> R.string.detailed })) })
        }
    }
    WidgetField.entries.forEach { field ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(when(field) {
                WidgetField.REMAINING -> R.string.remaining_label; WidgetField.PREVIOUS -> R.string.previous_week
                WidgetField.COMPARISON -> R.string.comparison_label; WidgetField.STREAK -> R.string.streak_label; WidgetField.DAILY -> R.string.daily_label
            }), Modifier.weight(1f))
            Switch(field in preferences.widgetFields, { checked -> model.setWidgetFields(if (checked) preferences.widgetFields + field else preferences.widgetFields - field) }, enabled = !busy)
        }
    }
    }
}


