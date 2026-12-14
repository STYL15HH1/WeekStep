package com.weekstep.treadmill

import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.ConnectionState
import org.junit.Assert.*
import org.junit.Test

class TreadmillStatusTest {
    @Test fun statusFollowsTelemetryInsteadOfStayingConnected() {
        val connected = TreadmillConnection(ConnectionState.READY)
        assertEquals(TreadmillStatus.CONNECTED, connected.displayStatus())
        for ((state, expected) in listOf(TreadmillState.STOPPED to TreadmillStatus.READY,
            TreadmillState.STARTING to TreadmillStatus.STARTING, TreadmillState.RUNNING to TreadmillStatus.RUNNING,
            TreadmillState.PAUSED to TreadmillStatus.PAUSED)) {
            assertEquals(expected, connected.copy(telemetry = TreadmillTelemetry(state, currentSpeedKmh = 0.0)).displayStatus())
        }
        assertEquals(TreadmillStatus.STOPPING, connected.copy(telemetry = TreadmillTelemetry(TreadmillState.PAUSED, currentSpeedKmh = 0.5)).displayStatus())
        assertEquals(TreadmillStatus.LOST, connected.copy(state = ConnectionState.ERROR).displayStatus())
        assertEquals(TreadmillStatus.DISCONNECTED, connected.copy(state = ConnectionState.DISCONNECTED).displayStatus())
    }
}
