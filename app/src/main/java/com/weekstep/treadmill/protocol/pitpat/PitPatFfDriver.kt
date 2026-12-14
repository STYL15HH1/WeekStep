package com.weekstep.treadmill.protocol.pitpat

import android.content.Context
import com.weekstep.treadmill.ble.TreadmillGattClient
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class PitPatFfDriver(context: Context) : TreadmillDriver {
    override val profile = Ba04Profile
    private val client = TreadmillGattClient(context)
    private val transport = PitPatControlTransport({ client.write(it) })
    override val controls: TreadmillControls = transport
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val values = MutableSharedFlow<TreadmillTelemetry>()
    override val telemetry = values.asSharedFlow()
    override val connection = client.connection.asStateFlow()
    private val counters = MutableStateFlow(TransportDiagnostics())
    override val diagnostics = counters.asStateFlow()
    override suspend fun connect(device: TreadmillDevice) {
        check(canHandle(device))
        client.connect(device.address, profile.service, profile.write, profile.notify)
        scope.launch {
            try {
                for (bytes in client.notifications) {
                    val parsed = PitPatTelemetryParser.parse(bytes)
                    counters.update { it.copy(notifications = it.notifications + 1,
                        validPackets = it.validPackets + if (parsed.isSuccess) 1 else 0,
                        rejectedPackets = it.rejectedPackets + if (parsed.isFailure) 1 else 0) }
                    // Transport heartbeat is independent of user controls and session storage.
                    transport.notification(parsed.getOrNull())
                    counters.update { it.copy(heartbeats = it.heartbeats + 1) }
                    parsed.getOrNull()?.let { values.emit(it) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { transport.close(); client.disconnect(); client.connection.value = ConnectionState.ERROR }
        }
        scope.launch {
            // Local freshness guard only; heartbeat writes remain notification-driven.
            delay(5000)
            while (isActive) {
                if (!transport.fresh()) {
                    transport.close(); client.disconnect(); client.connection.value = ConnectionState.ERROR
                    break
                }
                delay(1000)
            }
        }
    }
    override fun disconnect() { transport.close(); scope.cancel(); client.disconnect() }
}
