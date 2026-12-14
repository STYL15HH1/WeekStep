package com.weekstep.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WeekStepDao {
    @Query("SELECT * FROM activities WHERE id = :id") suspend fun activity(id: Long): ActivityEntry?
    @Query("DELETE FROM activities") suspend fun clearActivities()
    @Query("DELETE FROM weekly_goals") suspend fun clearGoals()
    @Query("SELECT COUNT(*) FROM treadmill_sessions WHERE status = 'OPEN' OR (status = 'REVIEW' AND state != 'STOPPED')") suspend fun unfinishedSessions(): Int
    @Query("SELECT * FROM portable_settings WHERE id = 1") fun observePortableSettings(): Flow<PortableSettings?>
    @Query("SELECT * FROM portable_settings WHERE id = 1") suspend fun portableSettings(): PortableSettings?
    @Upsert suspend fun setPortableSettings(settings: PortableSettings)
    @Transaction suspend fun updatePortableSettings(fallback: PortableSettings, change: (AppPreferences) -> AppPreferences) {
        setPortableSettings(PortableSettings.from(change((portableSettings() ?: fallback).preferences())))
    }

    @Query("SELECT * FROM activities ORDER BY epochDay DESC, id DESC")
    fun observeActivities(): Flow<List<ActivityEntry>>
    @Query("SELECT * FROM activities ORDER BY epochDay DESC, id DESC")
    suspend fun activities(): List<ActivityEntry>
    @Insert suspend fun insert(entry: ActivityEntry): Long
    @Update suspend fun update(entry: ActivityEntry): Int
    @Query("DELETE FROM activities WHERE id = :id") suspend fun delete(id: Long): Int
    @Query("SELECT * FROM weekly_goals ORDER BY weekStartEpochDay DESC")
    fun observeGoals(): Flow<List<WeeklyGoal>>
    @Query("SELECT * FROM weekly_goals ORDER BY weekStartEpochDay DESC")
    suspend fun goals(): List<WeeklyGoal>
    @Upsert suspend fun setGoal(goal: WeeklyGoal)
}
