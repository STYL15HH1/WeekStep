package com.weekstep.treadmill.data

import androidx.room.*

@Dao interface TreadmillSessionDao {
    @Query("SELECT * FROM treadmill_sessions WHERE deviceKey = :deviceKey ORDER BY updatedAt DESC, startedAt DESC, rowid DESC LIMIT 1")
    suspend fun latest(deviceKey: String): TreadmillSession?
    @Upsert suspend fun put(session: TreadmillSession)
}
