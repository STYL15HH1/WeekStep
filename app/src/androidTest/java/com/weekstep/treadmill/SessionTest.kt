package com.weekstep.treadmill

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.weekstep.data.*
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.domain.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class SessionTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WeekStepDatabase::class.java).build()
    private val sessions = TreadmillSessionRepository(db)
    @After fun close() = db.close()
    private fun t(state: TreadmillState, meters: Long, millis: Long = meters * 1000) = TreadmillTelemetry(state, distanceMeters = meters, durationMillis = millis, caloriesKcal = 120)
    @Test fun pauseResumeStopSavesExactlyOnceEvenAfterDeletion() = runTest {
        assertEquals(SessionResult.NONE, sessions.accept("device", "test-profile", t(TreadmillState.STOPPED, 999)))
        sessions.accept("device", "test-profile", t(TreadmillState.STARTING, 0))
        sessions.accept("device", "test-profile", t(TreadmillState.RUNNING, 100))
        sessions.accept("device", "test-profile", t(TreadmillState.PAUSED, 150))
        assertTrue(db.dao().activities().isEmpty())
        val id = db.sessions().latest("device")!!.id
        sessions.accept("device", "test-profile", t(TreadmillState.RUNNING, 200))
        coroutineScope { repeat(5) { launch { sessions.accept("device", "test-profile", t(TreadmillState.STOPPED, 250)) } } }
        val entry = db.dao().activities().single()
        assertEquals(id, entry.sourceSessionId)
        assertEquals("TREADMILL", entry.source)
        assertEquals("test-profile", entry.deviceProfile)
        assertEquals(250L, entry.distanceMeters)
        assertEquals(250000L, entry.durationMillis)
        assertEquals(120L, entry.caloriesKcal)
        assertNotNull(entry.startedAtMillis)
        assertNotNull(entry.endedAtMillis)
        db.dao().delete(entry.id)
        sessions.accept("device", "test-profile", t(TreadmillState.STOPPED, 250))
        assertTrue(db.dao().activities().isEmpty())
    }
    @Test fun resetDoesNotInventDistanceAndRepositoryRecreationKeepsSession() = runTest {
        sessions.accept("device", "test-profile", t(TreadmillState.RUNNING, 100))
        val restored = TreadmillSessionRepository(db)
        assertEquals(SessionResult.REVIEW, restored.accept("device", "test-profile", t(TreadmillState.RUNNING, 1)))
        restored.accept("device", "test-profile", t(TreadmillState.STOPPED, 2))
        assertTrue(db.dao().activities().isEmpty())
        restored.accept("device", "test-profile", t(TreadmillState.STARTING, 0))
        restored.accept("device", "test-profile", t(TreadmillState.RUNNING, 50))
        restored.accept("device", "test-profile", t(TreadmillState.STOPPED, 0))
        assertEquals(50L, db.dao().activities().single().distanceMeters)
    }
    @Test fun sourceSessionUniquenessIsEnforcedByDatabase() = runTest {
        val entry = ActivityEntry(type = "WALKING", distanceMeters = 100, epochDay = 1, source = "TREADMILL", sourceSessionId = "same")
        db.dao().insert(entry)
        assertTrue(runCatching { db.dao().insert(entry) }.isFailure)
        assertEquals(1, db.dao().activities().size)
    }
}
