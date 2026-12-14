package com.weekstep.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.weekstep.backup.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class BackupTest {
    private val day = LocalDate.parse("2026-10-19").toEpochDay()
    @Test fun roundtripMergeTwiceConflictsAndRestoreAreAtomic() = runTest {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,WeekStepDatabase::class.java).build()
        try {
            val prefs=PreferencesRepository(context,db.dao())
            val repo=BackupRepository(db,prefs) { false }
            val row=ActivityEntry(type="WALKING",distanceMeters=2000,epochDay=day,source="TREADMILL",sourceSessionId="session-1",deviceProfile="BA04",durationMillis=120000,caloriesKcal=null)
            db.dao().insert(row)
            db.dao().setGoal(WeeklyGoal(day,20000))
            val decoded=BackupCodec.decode(BackupCodec.encode(repo.export()))
            assertNull(decoded.activities.single().caloriesKcal)
            db.dao().clearActivities(); db.dao().clearGoals()
            repo.apply(decoded,ImportMode.MERGE)
            repo.apply(decoded,ImportMode.MERGE)
            repo.apply(decoded.copy(activities=decoded.activities.map { it.copy(portableId=it.portableId.replace("-", "").uppercase()) }),ImportMode.MERGE)
            assertEquals(1,db.dao().activities().size)
            assertEquals(120000L,db.dao().activities().single().durationMillis)
            val conflict=decoded.copy(activities=listOf(row.copy(distanceMeters=3000)))
            assertEquals(1,repo.preview(conflict).activityConflicts)
            repo.apply(conflict,ImportMode.MERGE)
            assertEquals(2000L,db.dao().activities().single().distanceMeters)
            val duplicate=decoded.copy(activities=listOf(row.copy(portableId=java.util.UUID.randomUUID().toString())))
            repo.apply(duplicate,ImportMode.MERGE)
            assertEquals(1,db.dao().activities().size)
            repo.apply(conflict,ImportMode.REPLACE)
            assertEquals(3000L,db.dao().activities().single().distanceMeters)
            val invalid=decoded.copy(goals=listOf(WeeklyGoal(day,0)))
            try { repo.apply(invalid,ImportMode.REPLACE); fail() } catch (_: IllegalArgumentException) {}
            assertEquals(3000L,db.dao().activities().single().distanceMeters)
        } finally { db.close() }
    }
    @Test fun freshDatabaseRestorePreservesPortablePreferencesAndRollbackOnWriteFailure() = runTest {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val first=Room.inMemoryDatabaseBuilder(context,WeekStepDatabase::class.java).build()
        val second=Room.inMemoryDatabaseBuilder(context,WeekStepDatabase::class.java).build()
        try {
            val sourcePrefs=PreferencesRepository(context,first.dao())
            val targetPrefs=PreferencesRepository(context,second.dao())
            sourcePrefs.setLanguage(AppLanguage.POLISH)
            sourcePrefs.setWidgetFields(setOf(WidgetField.DAILY))
            sourcePrefs.dismissGoalWeek(day+7)
            first.dao().insert(ActivityEntry(type="RUNNING",distanceMeters=3000,epochDay=day,caloriesKcal=0))
            first.dao().setGoal(WeeklyGoal(day-7,10000)); first.dao().setGoal(WeeklyGoal(day+7,22000))
            val doc=BackupCodec.decode(BackupCodec.encode(BackupRepository(first,sourcePrefs) { false }.export()))
            val target=BackupRepository(second,targetPrefs) { false }
            target.apply(doc,ImportMode.REPLACE)
            assertEquals(doc.preferences,target.export().preferences)
            assertEquals(doc.activities.map { it.copy(id=0) },second.dao().activities().map { it.copy(id=0) })
            assertEquals(doc.goals,second.dao().goals())
            // A database error after DELETE must roll back activities, goals and preferences together.
            second.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_goal BEFORE INSERT ON weekly_goals BEGIN SELECT RAISE(ABORT, 'test failure'); END")
            try { target.apply(doc.copy(activities=emptyList()),ImportMode.REPLACE); fail() } catch (_: android.database.SQLException) {}
            assertEquals(1,second.dao().activities().size)
            assertEquals(doc.preferences,target.export().preferences)
            second.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_goal")
            val preview=target.preview(doc)
            second.dao().setGoal(WeeklyGoal(day,30000))
            try { target.apply(doc,ImportMode.REPLACE,preview.revision); fail() } catch (_: IllegalStateException) {}
            assertEquals(3,second.dao().goals().size)
            val conflict=doc.copy(goals=listOf(WeeklyGoal(day,50000)))
            assertEquals(1,target.preview(conflict).goalConflicts)
            target.apply(conflict,ImportMode.MERGE)
            assertEquals(30000L,second.dao().goals().single { it.weekStartEpochDay==day }.targetMeters)
        } finally { first.close(); second.close() }
    }
    @Test fun brokenStreamAndStrictFieldTypesNeverMutateData() = runTest {
        val row=ActivityEntry(type="WALKING",distanceMeters=1000,epochDay=day)
        val json=BackupCodec.encode(BackupDocument(activities=listOf(row),goals=emptyList(),preferences=AppPreferences()))
        val invalid=listOf(json.replace("\"distanceMeters\": 1000","\"distanceMeters\": \"1000\""),json.replace("\"durationMillis\": null","\"durationMillis\": false"),json.replace("\"schemaVersion\": 1","\"schemaVersion\": 2"),json.dropLast(1),json+"{}")
        for(text in invalid) { try { BackupCodec.decode(text); fail("Invalid field accepted") } catch (_: Exception) {} }
        val stream=object: java.io.InputStream() { override fun read(): Int = throw java.io.IOException("interrupted") }
        try { BackupCodec.read(stream); fail() } catch (_: java.io.IOException) {}
    }
    @Test fun malformedFutureVersionDuplicateKeysAndOversizeAreRejected() {
        for (text in listOf("{", "{\"schemaVersion\":99}", "{\"schemaVersion\":1,\"schemaVersion\":1}", "[]", " ".repeat(BackupCodec.MAX_BYTES+1))) {
            try { BackupCodec.decode(text); fail("Accepted invalid backup") } catch (_: Exception) {}
        }
    }
    @Test fun activeWorkoutBlocksImport() = runTest {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,WeekStepDatabase::class.java).build()
        try {
            val repo=BackupRepository(db,PreferencesRepository(context,db.dao())) { true }
            val backup=BackupDocument(activities=emptyList(),goals=emptyList(),preferences=AppPreferences())
            try { repo.apply(backup,ImportMode.REPLACE); fail() } catch (_: IllegalStateException) {}
            val localSession=com.weekstep.treadmill.data.TreadmillSession("open-session","fixture-device","BA04",1000,2000,500,1000,"PAUSED","OPEN")
            db.sessions().put(localSession)
            val disconnected=BackupRepository(db,PreferencesRepository(context,db.dao())) { false }
            try { disconnected.apply(backup,ImportMode.REPLACE); fail() } catch (_: IllegalStateException) {}
            db.sessions().put(localSession.copy(state="STOPPED",status="FINALIZED"))
            disconnected.apply(backup,ImportMode.REPLACE)
            assertEquals("FINALIZED",db.sessions().latest(localSession.deviceKey)!!.status)
            assertFalse(BackupCodec.encode(disconnected.export()).contains(localSession.deviceKey))
        } finally { db.close() }
    }
}
