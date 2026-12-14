package com.weekstep.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.weekstep.treadmill.data.*

@Database(entities = [ActivityEntry::class, WeeklyGoal::class, TreadmillSession::class, PortableSettings::class], version = 4, exportSchema = true)
abstract class WeekStepDatabase : RoomDatabase() {
    abstract fun dao(): WeekStepDao
    abstract fun sessions(): TreadmillSessionDao
    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activities ADD COLUMN portableId TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE activities SET portableId = lower(hex(randomblob(16)))")
                db.execSQL("CREATE UNIQUE INDEX index_activities_portableId ON activities(portableId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS portable_settings (id INTEGER NOT NULL PRIMARY KEY, language TEXT NOT NULL, fields TEXT NOT NULL, suggestions INTEGER NOT NULL, dismissedGoalWeek INTEGER)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("durationMillis", "caloriesKcal", "startedAtMillis", "endedAtMillis").forEach {
                    db.execSQL("ALTER TABLE activities ADD COLUMN $it INTEGER")
                }
                db.execSQL("ALTER TABLE treadmill_sessions ADD COLUMN caloriesKcal INTEGER")
                db.execSQL("UPDATE activities SET durationMillis = (SELECT durationMillis FROM treadmill_sessions WHERE id = activities.sourceSessionId), startedAtMillis = (SELECT startedAt FROM treadmill_sessions WHERE id = activities.sourceSessionId), endedAtMillis = (SELECT updatedAt FROM treadmill_sessions WHERE id = activities.sourceSessionId) WHERE source = 'TREADMILL' AND EXISTS (SELECT 1 FROM treadmill_sessions WHERE id = activities.sourceSessionId)")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activities ADD COLUMN source TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE activities ADD COLUMN deviceProfile TEXT")
                db.execSQL("ALTER TABLE activities ADD COLUMN sourceSessionId TEXT")
                db.execSQL("CREATE UNIQUE INDEX index_activities_sourceSessionId ON activities(sourceSessionId)")
                db.execSQL("CREATE TABLE IF NOT EXISTS treadmill_sessions (id TEXT NOT NULL PRIMARY KEY, deviceKey TEXT NOT NULL, profileId TEXT NOT NULL, startedAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, distanceMeters INTEGER NOT NULL, durationMillis INTEGER NOT NULL, state TEXT NOT NULL, status TEXT NOT NULL)")
                db.execSQL("CREATE INDEX index_treadmill_sessions_deviceKey ON treadmill_sessions(deviceKey)")
            }
        }
    }
}
