package com.weekstep.treadmill.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "treadmill_sessions", indices = [Index("deviceKey")])
data class TreadmillSession(
    @PrimaryKey val id: String,
    val deviceKey: String,
    val profileId: String,
    val startedAt: Long,
    val updatedAt: Long,
    val distanceMeters: Long,
    val durationMillis: Long,
    val state: String,
    val status: String, // OPEN, FINALIZED or REVIEW; terminal rows prevent re-import after activity deletion.
    val caloriesKcal: Long? = null,
)
