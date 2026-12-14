package com.weekstep.treadmill

import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.pitpat.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MotorControlTest {
    private fun telemetry(state: TreadmillState, speed: Double = 0.0, target: Double = speed, max: Double? = 6.0) =
        TreadmillTelemetry(state, currentSpeedKmh = speed, targetSpeedKmh = target, maxSpeedKmh = max)
    @Test fun encoderMatchesReferenceFieldsChecksumAndEnvelope() {
        val bytes = PitPatCommandEncoder.encode(MotorCommand(MotorAction.START))
        assertEquals(23, bytes.size)
        assertEquals(1000, (bytes[6].toInt() and 255) * 256 + (bytes[7].toInt() and 255))
        assertEquals(4, bytes[12].toInt()); assertEquals(1, bytes[8].toInt())
        assertEquals((1..20).fold(0) { x, i -> x xor (bytes[i].toInt() and 255) }, bytes[21].toInt() and 255)
        assertArrayEquals(byteArrayOf(0x4D, 0, 0, 23) + bytes, PitPatHeartbeat().next(bytes))
        assertEquals(2, PitPatCommandEncoder.encode(MotorCommand(MotorAction.PAUSE))[12].toInt())
        assertEquals(0, PitPatCommandEncoder.encode(MotorCommand(MotorAction.STOP))[12].toInt())
        assertEquals(5, PitPatCommandEncoder.encode(MotorCommand(MotorAction.SPEED, 2.5))[8].toInt())
    }
    @Test fun limitsAndPauseBeforeStopAreEnforced() {
        val running = telemetry(TreadmillState.RUNNING, 2.0)
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.STOP), running))
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.SPEED, 6.1), running))
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.SPEED, Double.NaN), running))
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.SPEED, 5.9999), telemetry(TreadmillState.RUNNING, 2.0, max = 5.9999)))
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.STOP), telemetry(TreadmillState.PAUSED, 0.5)))
        assertTrue(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.STOP), telemetry(TreadmillState.PAUSED)))
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.SPEED, 2.0), telemetry(TreadmillState.PAUSED)))
        assertEquals(6.0, Ba04ControlPolicy.maximum(telemetry(TreadmillState.STOPPED, max = null)), 0.0)
        assertFalse(Ba04ControlPolicy.allowed(MotorCommand(MotorAction.START), telemetry(TreadmillState.STOPPED, max = 0.8)))
    }
    @Test fun writeWaitsForNotificationAndLaterTelemetryConfirms() = runTest {
        val writes = mutableListOf<ByteArray>()
        val transport = PitPatControlTransport({ writes += it }, { testScheduler.currentTime })
        val stopped = telemetry(TreadmillState.STOPPED)
        transport.notification(stopped)
        val command = async { transport.start() }
        runCurrent(); assertEquals(1, writes.size)
        transport.notification(stopped)
        runCurrent(); assertFalse(command.isCompleted)
        assertEquals(27, writes.last().size)
        transport.notification(telemetry(TreadmillState.STARTING, target = 1.0))
        runCurrent(); assertFalse(command.isCompleted)
        transport.notification(telemetry(TreadmillState.RUNNING, 1.0))
        command.await()
        assertEquals(9, writes.last().size)
    }
    @Test fun cancelledAndTimedOutCommandsNeverReplay() = runTest {
        val writes = mutableListOf<ByteArray>()
        val transport = PitPatControlTransport({ writes += it }, { testScheduler.currentTime })
        val stopped = telemetry(TreadmillState.STOPPED)
        transport.notification(stopped)
        val command = launch { transport.start() }
        runCurrent(); command.cancelAndJoin()
        transport.notification(stopped); assertEquals(9, writes.last().size)
        val timed = async { runCatching { transport.start() } }
        runCurrent(); advanceTimeBy(10001); runCurrent()
        assertTrue(timed.await().isFailure)
        transport.notification(stopped); assertEquals(9, writes.last().size)
        advanceTimeBy(5001)
        assertTrue(runCatching { transport.start() }.isFailure)
    }
    @Test fun maxIsRecheckedAtDispatchAndDisconnectFailsPendingCommand() = runTest {
        val writes = mutableListOf<ByteArray>()
        val transport = PitPatControlTransport({ writes += it }, { testScheduler.currentTime })
        transport.notification(telemetry(TreadmillState.RUNNING, 2.0))
        val command = async { runCatching { transport.setSpeed(5.0) } }
        runCurrent()
        transport.notification(telemetry(TreadmillState.RUNNING, 2.0, max = 4.0))
        assertTrue(command.await().isFailure); assertEquals(9, writes.last().size)
        val pause = async { runCatching { transport.pause() } }; runCurrent()
        transport.close(); assertTrue(pause.await().isFailure)
    }
    @Test fun resumeRestoresTelemetrySpeedAndRespectsReducedMaximum() = runTest {
        val writes = mutableListOf<ByteArray>()
        val transport = PitPatControlTransport({ writes += it }, { testScheduler.currentTime })
        transport.notification(telemetry(TreadmillState.RUNNING, 4.2))
        transport.notification(telemetry(TreadmillState.RUNNING, 2.0, target = 0.0))
        transport.notification(telemetry(TreadmillState.PAUSED))
        val resume = async { transport.resume() }; runCurrent()
        transport.notification(telemetry(TreadmillState.PAUSED))
        assertEquals(4200, (writes.last()[10].toInt() and 255) * 256 + (writes.last()[11].toInt() and 255))
        transport.notification(telemetry(TreadmillState.RUNNING, 4.2)); resume.await()
        transport.notification(telemetry(TreadmillState.PAUSED, max = 4.0))
        val limited = async { transport.resume() }; runCurrent()
        transport.notification(telemetry(TreadmillState.PAUSED, max = 4.0))
        assertEquals(4000, (writes.last()[10].toInt() and 255) * 256 + (writes.last()[11].toInt() and 255))
        transport.notification(telemetry(TreadmillState.RUNNING, 4.0, max = 4.0)); limited.await()
    }
}
