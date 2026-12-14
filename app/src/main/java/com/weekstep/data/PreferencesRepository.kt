package com.weekstep.data

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import com.weekstep.treadmill.domain.TreadmillDevice

private val Context.preferences by preferencesDataStore("settings")
enum class AppLanguage(val tag: String) {
    SYSTEM(""), ENGLISH("en"), POLISH("pl"), SPANISH("es"), GERMAN("de"), PORTUGUESE("pt"), ITALIAN("it"), KOREAN("ko"), JAPANESE("ja")
}
enum class WidgetField { REMAINING, PREVIOUS, COMPARISON, STREAK, DAILY }
enum class WidgetPreset(val fields: Set<WidgetField>) {
    MINIMAL(emptySet()), STANDARD(setOf(WidgetField.REMAINING, WidgetField.PREVIOUS)), DETAILED(WidgetField.entries.toSet())
}
data class AppPreferences(val language: AppLanguage = AppLanguage.SYSTEM,
    val widgetFields: Set<WidgetField> = WidgetPreset.DETAILED.fields, val suggestions: Boolean = false, val dismissedGoalWeek: Long? = null)
class PreferencesRepository(private val context: Context, private val dao: WeekStepDao? = null) {
    private val languageKey = stringPreferencesKey("language")
    private val fieldsKey = stringSetPreferencesKey("widget_fields")
    private val dismissedGoalWeekKey = longPreferencesKey("dismissed_goal_week")
    private val suggestionsKey = booleanPreferencesKey("suggestions")
    private val deviceAddress = stringPreferencesKey("treadmill_address")
    private val deviceName = stringPreferencesKey("treadmill_name")
    private val deviceServices = stringSetPreferencesKey("treadmill_services")
    val homeTreadmill = context.preferences.data.map { prefs ->
        prefs[deviceAddress]?.let { TreadmillDevice(it, prefs[deviceName], prefs[deviceServices] ?: emptySet()) }
    }
    suspend fun rememberTreadmill(device: TreadmillDevice?) { context.preferences.edit {
        if (device == null) { it.remove(deviceAddress); it.remove(deviceName); it.remove(deviceServices) }
        else {
            it[deviceAddress] = device.address
            it[deviceName] = device.name ?: ""
            it[deviceServices] = device.advertisedServices
        }
    } }
    private val legacySettings = context.preferences.data.map { prefs ->
        AppPreferences(AppLanguage.entries.firstOrNull { it.name == prefs[languageKey] } ?: AppLanguage.SYSTEM,
            prefs[fieldsKey]?.let { names -> WidgetField.entries.filter { it.name in names }.toSet() } ?: WidgetPreset.DETAILED.fields,
            prefs[suggestionsKey] ?: false, prefs[dismissedGoalWeekKey])
    }
    val settings = if (dao == null) legacySettings else combine(legacySettings, dao.observePortableSettings()) { legacy, stored -> stored?.preferences() ?: legacy }
    private suspend fun portable(change: (AppPreferences) -> AppPreferences): Boolean {
        val storage = dao ?: return false
        storage.updatePortableSettings(PortableSettings.from(legacySettings.first()), change)
        return true
    }
    suspend fun dismissGoalWeek(week: Long?) { if (portable { it.copy(dismissedGoalWeek = week) }) return; context.preferences.edit { if (week == null) it.remove(dismissedGoalWeekKey) else it[dismissedGoalWeekKey] = week } }
    suspend fun setLanguage(language: AppLanguage) { if (portable { it.copy(language = language) }) return; context.preferences.edit { it[languageKey] = language.name } }
    suspend fun setWidgetFields(fields: Set<WidgetField>) { if (portable { it.copy(widgetFields = fields) }) return; context.preferences.edit { it[fieldsKey] = fields.map { field -> field.name }.toSet() } }
    suspend fun setSuggestions(enabled: Boolean) { if (portable { it.copy(suggestions = enabled) }) return; context.preferences.edit { it[suggestionsKey] = enabled } }
}
