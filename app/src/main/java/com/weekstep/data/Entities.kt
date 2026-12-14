package com.weekstep.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import androidx.room.ColumnInfo

@Entity(tableName = "activities", indices = [Index("epochDay"), Index(value = ["portableId"], unique = true), Index(value = ["sourceSessionId"], unique = true)])
data class ActivityEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val distanceMeters: Long,
    val epochDay: Long,
    @ColumnInfo(defaultValue = "'MANUAL'") val source: String = "MANUAL",
    val deviceProfile: String? = null,
    val sourceSessionId: String? = null,
    val durationMillis: Long? = null,
    val caloriesKcal: Long? = null,
    val startedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
    @ColumnInfo(defaultValue = "''") val portableId: String = java.util.UUID.randomUUID().toString(),
)

/** Effective from this Monday until the next stored goal; older weeks keep their goal. */
@Entity(tableName = "weekly_goals")
data class WeeklyGoal(@PrimaryKey val weekStartEpochDay: Long, val targetMeters: Long)

/** Transactional portable preference overlay; device pairing remains in DataStore. */
@Entity(tableName = "portable_settings")
data class PortableSettings(@PrimaryKey val id: Int = 1, val language: String, val fields: String, val suggestions: Boolean, val dismissedGoalWeek: Long?) {
    fun preferences() = AppPreferences(AppLanguage.valueOf(language), fields.split(",").filter { it.isNotEmpty() }.map { WidgetField.valueOf(it) }.toSet(), suggestions, dismissedGoalWeek)
    companion object {
        fun from(p: AppPreferences) = PortableSettings(language = p.language.name, fields = p.widgetFields.map { it.name }.sorted().joinToString(","), suggestions = p.suggestions, dismissedGoalWeek = p.dismissedGoalWeek)
    }
}
