package com.weekstep.treadmill.protocol.pitpat

import com.weekstep.treadmill.domain.*

/** Independently implemented from the documented PoC facts; see docs/BA04-PROTOCOL.md. */
object PitPatTelemetryParser {
    fun parse(notification: ByteArray): Result<TreadmillTelemetry> = runCatching {
        require(notification.size >= 35) { "Short notification" }
        val payload = notification.copyOfRange(4, notification.size)
        fun u8(i: Int) = payload[i].toInt() and 255
        fun u16(i: Int) = (u8(i) shl 8) or u8(i + 1)
        fun u32(i: Int) = (0..3).fold(0L) { result, offset -> (result shl 8) or u8(i + offset).toLong() }
        val checksum = (1 until payload.size - 2).fold(0) { value, i -> value xor u8(i) }
        require(checksum == u8(payload.size - 2)) { "Checksum mismatch" }
        val flags = u8(26)
        require(flags and 128 == 0) { "Imperial telemetry is not verified for this profile" }
        val state = when (flags and 24) {
            24 -> TreadmillState.STARTING; 8 -> TreadmillState.RUNNING
            16 -> TreadmillState.PAUSED; else -> TreadmillState.STOPPED
        }
        val firmware = u8(25)
        TreadmillTelemetry(state, distanceMeters = u32(7), durationMillis = u32(20) * if (firmware > 19) 1 else 1000,
            currentSpeedKmh = u16(3) / 1000.0, targetSpeedKmh = u16(5) / 1000.0,
            maxSpeedKmh = (u16(27) / 1000.0).takeIf { it > 0 } ?: Ba04Profile.FALLBACK_MAX_SPEED,
            firmwareVersion = firmware, deviceType = u8(30) and 31, cycle = u8(24), caloriesKcal = u16(18).toLong())
    }
}
