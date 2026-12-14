package com.weekstep.treadmill.protocol.pitpat

import com.weekstep.treadmill.domain.TreadmillTelemetry
import com.weekstep.treadmill.protocol.TreadmillControls
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** One command, one notification slot, no retry. Write completion is not motor confirmation. */
class PitPatControlTransport(
    private val write: suspend (ByteArray) -> Unit,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
) : TreadmillControls {
    private data class Sample(val sequence: Long, val time: Long, val value: TreadmillTelemetry)
    private class Request(val command: MotorCommand) {
        val dispatched = AtomicBoolean(false)
        val written = CompletableDeferred<Long>()
    }
    private val latest = MutableStateFlow<Sample?>(null)
    private val pending = AtomicReference<Request?>(null)
    private val commandLock = Mutex()
    private val heartbeat = PitPatHeartbeat()
    @Volatile private var connected = true
    private var sequence = 0L
    @Volatile private var resumeSpeed: Double? = null
    fun fresh(): Boolean = latest.value?.let { connected && now() - it.time <= 5000 } == true

    suspend fun notification(value: TreadmillTelemetry?) {
        if (!connected) return
        value?.let {
            when (it.state) {
                com.weekstep.treadmill.domain.TreadmillState.RUNNING -> it.currentSpeedKmh?.takeIf { speed -> speed.isFinite() && speed >= 1.0 && (it.targetSpeedKmh ?: speed) >= 1.0 && pending.get()?.command?.action != MotorAction.PAUSE }?.let { speed -> resumeSpeed = speed }
                com.weekstep.treadmill.domain.TreadmillState.STOPPED -> resumeSpeed = null
                else -> Unit
            }
        }
        val sample = value?.let { Sample(++sequence, now(), it).also { latest.value = it } }
        val request = pending.get()?.takeIf { it.written.isActive && it.dispatched.compareAndSet(false, true) }
        val valid = request != null && sample != null && Ba04ControlPolicy.allowed(request.command, sample.value)
        if (request != null && !valid) request.written.completeExceptionally(IllegalStateException("Telemetry changed before dispatch"))
        try {
            write(heartbeat.next(if (valid) PitPatCommandEncoder.encode(request!!.command) else null))
            if (valid) request!!.written.complete(sample!!.sequence)
        } catch (error: Exception) { request?.written?.completeExceptionally(error); throw error }
    }
    private suspend fun execute(command: MotorCommand) {
        check(commandLock.tryLock()) { "Command already pending" }
        val request = Request(command)
        try {
            val sample = checkNotNull(latest.value)
            check(fresh() && Ba04ControlPolicy.allowed(command, sample.value))
            pending.set(request)
            withTimeout(10000) {
                val sentAt = request.written.await()
                val confirmed = latest.first { it == null || (it.sequence > sentAt && Ba04ControlPolicy.confirmed(command, it.value)) }
                check(connected && confirmed != null) { "Disconnected before confirmation" }
            }
        } finally { pending.compareAndSet(request, null); request.written.cancel(); commandLock.unlock() }
    }
    fun close() {
        connected = false
        resumeSpeed = null
        pending.getAndSet(null)?.written?.completeExceptionally(IllegalStateException("Disconnected"))
        latest.value = null
    }
    override suspend fun start() = execute(MotorCommand(MotorAction.START))
    override suspend fun pause() = execute(MotorCommand(MotorAction.PAUSE))
    override suspend fun resume() {
        val sample = checkNotNull(latest.value)
        val maximum = kotlin.math.floor(Ba04ControlPolicy.maximum(sample.value) * 1000) / 1000
        execute(MotorCommand(MotorAction.RESUME, (resumeSpeed ?: 1.0).coerceAtMost(maximum)))
    }
    override suspend fun stop() = execute(MotorCommand(MotorAction.STOP))
    override suspend fun setSpeed(kmh: Double) = execute(MotorCommand(MotorAction.SPEED, kmh))
}
