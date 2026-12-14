package com.weekstep.treadmill.protocol

import com.weekstep.treadmill.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class TreadmillCapabilities(
    val telemetry: Boolean = false, val distance: Boolean = false, val duration: Boolean = false,
    val currentSpeed: Boolean = false, val targetSpeed: Boolean = false, val maxSpeed: Boolean = false,
    val calories: Boolean = false,
    val start: Boolean = false, val pause: Boolean = false, val resume: Boolean = false,
    val stop: Boolean = false, val speedControl: Boolean = false,
)
interface TreadmillDeviceProfile {
    val id: String
    val support: DeviceSupportStatus
    val capabilities: TreadmillCapabilities
    fun canHandle(device: TreadmillDevice): Boolean
}
enum class ConnectionState { DISCONNECTED, CONNECTING, DISCOVERING, SUBSCRIBING, READY, ERROR }
data class TransportDiagnostics(val notifications: Long = 0, val validPackets: Long = 0, val heartbeats: Long = 0, val rejectedPackets: Long = 0)

/** Optional control contract: no implementation is exposed before native verification. */
interface TreadmillControls {
    suspend fun start()
    suspend fun pause()
    suspend fun resume()
    suspend fun stop()
    suspend fun setSpeed(kmh: Double)
}
interface TreadmillDriver {
    val profile: TreadmillDeviceProfile
    val capabilities: TreadmillCapabilities get() = profile.capabilities
    val telemetry: Flow<TreadmillTelemetry>
    val connection: StateFlow<ConnectionState>
    val diagnostics: StateFlow<TransportDiagnostics>
    val controls: TreadmillControls? get() = null
    fun canHandle(device: TreadmillDevice): Boolean = profile.canHandle(device)
    suspend fun connect(device: TreadmillDevice)
    fun disconnect()
}
