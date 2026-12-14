package com.weekstep.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class MigrationTest {
    @Test fun versionOneActivitiesAndGoalsSurviveUpgrade() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL("CREATE TABLE activities (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, distanceMeters INTEGER NOT NULL, epochDay INTEGER NOT NULL)")
            old.execSQL("CREATE INDEX index_activities_epochDay ON activities(epochDay)")
            old.execSQL("CREATE TABLE weekly_goals (weekStartEpochDay INTEGER NOT NULL PRIMARY KEY, targetMeters INTEGER NOT NULL)")
            old.execSQL("INSERT INTO activities VALUES (1, 'WALKING', 3250, 20742)")
            old.execSQL("INSERT INTO weekly_goals VALUES (20738, 20000)")
            old.version = 1
        }
        val migrated = Room.databaseBuilder(context, WeekStepDatabase::class.java, name).addMigrations(WeekStepDatabase.MIGRATION_1_2, WeekStepDatabase.MIGRATION_2_3, WeekStepDatabase.MIGRATION_3_4).build()
        try {
            val entry = migrated.dao().activities().single()
            assertTrue(entry.portableId.matches(Regex("[0-9a-f]{32}")))
            val identity=entry.portableId
            ActivityRepository(migrated.dao()).save(entry.copy(distanceMeters=4000,portableId=java.util.UUID.randomUUID().toString()))
            assertEquals(identity,migrated.dao().activities().single().portableId)
            assertEquals(3250L, entry.distanceMeters)
            assertEquals("MANUAL", entry.source)
            assertNull(entry.sourceSessionId)
            assertNull(entry.durationMillis)
            assertNull(entry.caloriesKcal)
            assertEquals(20000L, migrated.dao().goals().single().targetMeters)
        } finally { migrated.close(); context.deleteDatabase(name) }
    }
    @Test fun versionTwoBackfillsOnlyMatchedTreadmillSessions() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-two.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name); file.parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL("CREATE TABLE activities (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, distanceMeters INTEGER NOT NULL, epochDay INTEGER NOT NULL, source TEXT NOT NULL DEFAULT 'MANUAL', deviceProfile TEXT, sourceSessionId TEXT)")
            old.execSQL("CREATE INDEX index_activities_epochDay ON activities(epochDay)")
            old.execSQL("CREATE UNIQUE INDEX index_activities_sourceSessionId ON activities(sourceSessionId)")
            old.execSQL("CREATE TABLE weekly_goals (weekStartEpochDay INTEGER NOT NULL PRIMARY KEY, targetMeters INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE treadmill_sessions (id TEXT NOT NULL PRIMARY KEY, deviceKey TEXT NOT NULL, profileId TEXT NOT NULL, startedAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, distanceMeters INTEGER NOT NULL, durationMillis INTEGER NOT NULL, state TEXT NOT NULL, status TEXT NOT NULL)")
            old.execSQL("CREATE INDEX index_treadmill_sessions_deviceKey ON treadmill_sessions(deviceKey)")
            old.execSQL("INSERT INTO activities VALUES (1, 'WALKING', 3250, 20742, 'MANUAL', NULL, NULL)")
            old.execSQL("INSERT INTO activities VALUES (2, 'WALKING', 2000, 20742, 'TREADMILL', 'BA04', 'session')")
            old.execSQL("INSERT INTO treadmill_sessions VALUES ('session', 'device', 'BA04', 1000, 1801000, 2000, 1800000, 'STOPPED', 'FINALIZED')")
            old.execSQL("INSERT INTO weekly_goals VALUES (20738, 20000)")
            old.version = 2
        }
        val db = Room.databaseBuilder(context, WeekStepDatabase::class.java, name).addMigrations(WeekStepDatabase.MIGRATION_2_3, WeekStepDatabase.MIGRATION_3_4).build()
        try {
            val rows = db.dao().activities()
            val manual = rows.single { it.id == 1L }; val treadmill = rows.single { it.id == 2L }
            assertNull(manual.durationMillis); assertNull(manual.caloriesKcal)
            assertEquals(1800000L, treadmill.durationMillis); assertNull(treadmill.caloriesKcal)
            assertEquals(1000L, treadmill.startedAtMillis); assertEquals(1801000L, treadmill.endedAtMillis)
            assertEquals("session", treadmill.sourceSessionId)
            assertEquals(20000L, db.dao().goals().single().targetMeters)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
