package com.weekstep.treadmill

import com.weekstep.treadmill.protocol.pitpat.*
import com.weekstep.treadmill.domain.*
import org.junit.Assert.*
import org.junit.Test

class PitPatProtocolTest {
    private fun notification(flags: Int = 8): ByteArray {
        val p = ByteArray(35)
        p[3] = 0x0B; p[4] = 0xB8.toByte() // 3 km/h
        p[5] = 0x0F; p[6] = 0xA0.toByte() // 4 km/h
        p[9] = 0x04; p[10] = 0xD2.toByte() // 1234 m
        p[22] = 0xEA.toByte(); p[23] = 0x60 // 60000 ms
        p[25] = 27; p[26] = flags.toByte(); p[27] = 0x17; p[28] = 0x70
        p[30] = 0xE5.toByte()
        p[p.lastIndex - 1] = p.sliceArray(1 until p.size - 2).fold(0) { a,b -> a xor (b.toInt() and 255) }.toByte()
        return byteArrayOf(1,2,3,4) + p
    }
    @Test fun metricFirmware27OffsetsAndUnits() {
        val t = PitPatTelemetryParser.parse(notification()).getOrThrow()
        assertEquals(3.0, t.currentSpeedKmh!!, 0.0)
        assertEquals(4.0, t.targetSpeedKmh!!, 0.0)
        assertEquals(6.0, t.maxSpeedKmh!!, 0.0)
        assertEquals(1234L, t.distanceMeters)
        assertEquals(60000L, t.durationMillis)
        assertEquals(5, t.deviceType)
        assertEquals(TreadmillState.RUNNING, t.state)
    }
    @Test fun stateFlagsAreNotWriteAcknowledgments() {
        listOf(24 to TreadmillState.STARTING, 8 to TreadmillState.RUNNING, 16 to TreadmillState.PAUSED, 0 to TreadmillState.STOPPED).forEach { (flags,state) ->
            assertEquals(state, PitPatTelemetryParser.parse(notification(flags)).getOrThrow().state)
        }
    }
    @Test fun badChecksumShortFramesAndImperialDoNotGenerateDistances() {
        assertTrue(PitPatTelemetryParser.parse(byteArrayOf(1,2,3)).isFailure)
        assertTrue(PitPatTelemetryParser.parse(notification().apply { this[10] = 0 }).isFailure)
        assertTrue(PitPatTelemetryParser.parse(notification(128)).isFailure)
    }
    @Test fun heartbeatMatchesVerifiedBytesAndWraps() {
        val heartbeat = PitPatHeartbeat()
        assertArrayEquals(byteArrayOf(0x4D,0,0,5,0x6A,5,0xFD.toByte(),0xF8.toByte(),0x43), heartbeat.next())
        repeat(255) { heartbeat.next() }
        assertEquals(0, heartbeat.next()[2].toInt())
    }
}
