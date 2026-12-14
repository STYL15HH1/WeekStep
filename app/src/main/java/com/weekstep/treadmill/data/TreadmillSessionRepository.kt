package com.weekstep.treadmill.data

import androidx.room.withTransaction
import com.weekstep.data.ActivityEntry
import com.weekstep.data.WeekStepDatabase
import com.weekstep.treadmill.domain.*
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

enum class SessionResult { NONE, OPEN, SAVED, REVIEW }

class TreadmillSessionRepository(private val database: WeekStepDatabase) {
    suspend fun accept(deviceKey: String, profileId: String, telemetry: TreadmillTelemetry, now: Long = System.currentTimeMillis()): SessionResult = database.withTransaction {
        val distance = telemetry.distanceMeters ?: return@withTransaction SessionResult.NONE
        val duration = telemetry.durationMillis ?: return@withTransaction SessionResult.NONE
        require(distance >= 0 && duration >= 0)
        val dao = database.sessions()
        val old = dao.latest(deviceKey)
        val stopped = telemetry.state == TreadmillState.STOPPED
        if (old?.status == "REVIEW" && old.state != TreadmillState.STOPPED.name) {
            dao.put(old.copy(state = telemetry.state.name, updatedAt = now))
            return@withTransaction SessionResult.REVIEW
        }
        val active = old?.takeIf { it.status == "OPEN" }
        if (active == null && stopped) return@withTransaction SessionResult.NONE
        val session = active ?: TreadmillSession(UUID.randomUUID().toString(), deviceKey, profileId, now, now, 0, 0, telemetry.state.name, "OPEN")
        // A reset before STOP is ambiguous (power cycle, missed workout boundary); never sum it.
        if (!stopped && (distance < session.distanceMeters || duration < session.durationMillis)) {
            dao.put(session.copy(updatedAt = now, state = telemetry.state.name, status = "REVIEW"))
            return@withTransaction SessionResult.REVIEW
        }
        val updated = session.copy(updatedAt = now, state = telemetry.state.name,
            distanceMeters = maxOf(distance, session.distanceMeters), durationMillis = maxOf(duration, session.durationMillis),
            caloriesKcal = listOfNotNull(session.caloriesKcal, telemetry.caloriesKcal).maxOrNull())
        if (!stopped) {
            dao.put(updated)
            return@withTransaction SessionResult.OPEN
        }
        // STOP may clear device counters. Preserve the last valid cumulative distance.
        if (updated.distanceMeters > 1_000_000) {
            dao.put(updated.copy(status = "REVIEW"))
            return@withTransaction SessionResult.REVIEW
        }
        if (updated.distanceMeters > 0) {
            database.dao().insert(ActivityEntry(type = "WALKING", distanceMeters = updated.distanceMeters,
                epochDay = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay(),
                source = "TREADMILL", deviceProfile = profileId, sourceSessionId = session.id, durationMillis = updated.durationMillis, caloriesKcal = updated.caloriesKcal,
                startedAtMillis = updated.startedAt, endedAtMillis = now))
        }
        dao.put(updated.copy(status = "FINALIZED"))
        if (updated.distanceMeters > 0) SessionResult.SAVED else SessionResult.NONE
    }
}
