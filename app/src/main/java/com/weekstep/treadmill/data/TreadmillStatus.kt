package com.weekstep.treadmill.data

import com.weekstep.treadmill.domain.TreadmillState
import com.weekstep.treadmill.protocol.ConnectionState

enum class TreadmillStatus { DISCONNECTED, CONNECTING, CONNECTED, READY, STARTING, RUNNING, PAUSED, STOPPING, LOST }
fun TreadmillConnection.displayStatus(): TreadmillStatus = when (state) {
    ConnectionState.DISCONNECTED -> TreadmillStatus.DISCONNECTED
    ConnectionState.ERROR -> TreadmillStatus.LOST
    ConnectionState.CONNECTING -> TreadmillStatus.CONNECTING
    ConnectionState.DISCOVERING, ConnectionState.SUBSCRIBING -> TreadmillStatus.CONNECTED
    ConnectionState.READY -> when (telemetry?.state) {
        null -> TreadmillStatus.CONNECTED
        TreadmillState.STOPPED -> TreadmillStatus.READY
        TreadmillState.STARTING -> TreadmillStatus.STARTING
        TreadmillState.RUNNING -> TreadmillStatus.RUNNING
        TreadmillState.PAUSED -> if ((telemetry.currentSpeedKmh ?: 0.0) > 0.01) TreadmillStatus.STOPPING else TreadmillStatus.PAUSED
    }
}
