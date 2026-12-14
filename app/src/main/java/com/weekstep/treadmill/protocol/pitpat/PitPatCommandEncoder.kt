package com.weekstep.treadmill.protocol.pitpat

import com.weekstep.treadmill.domain.*
import kotlin.math.roundToInt

enum class MotorAction { START, PAUSE, RESUME, STOP, SPEED }
data class MotorCommand(val action: MotorAction, val speedKmh: Double = 1.0)

/** Independently encoded from the MIT PoC's 23-byte metric control payload. */
object PitPatCommandEncoder {
    fun encode(command: MotorCommand): ByteArray {
        val speed = when (command.action) {
            MotorAction.START -> 1000
            MotorAction.SPEED, MotorAction.RESUME -> { require(command.speedKmh.isFinite() && command.speedKmh in 1.0..65.535); (command.speedKmh * 1000).roundToInt() }
            else -> 0
        }
        return ByteArray(23).apply {
            this[0] = 0x6A; this[1] = 0x17
            this[6] = (speed shr 8).toByte(); this[7] = speed.toByte()
            this[8] = if (command.action == MotorAction.SPEED) 5 else 1
            this[10] = 80 // Protocol reference's fixed profile field, not collected personal data.
            this[12] = when (command.action) { MotorAction.PAUSE -> 2; MotorAction.STOP -> 0; else -> 4 }
            val referenceId = 58965456623L
            for (i in 0..7) this[13 + i] = (referenceId ushr (56 - i * 8)).toByte()
            this[21] = (1..20).fold(0) { xor, i -> xor xor (this[i].toInt() and 255) }.toByte()
            this[22] = 0x43
        }
    }
}

object Ba04ControlPolicy {
    fun maximum(t: TreadmillTelemetry): Double = t.maxSpeedKmh?.takeIf { it.isFinite() && it > 0 } ?: Ba04Profile.FALLBACK_MAX_SPEED
    fun allowed(command: MotorCommand, t: TreadmillTelemetry): Boolean {
        val stoppedBelt = t.currentSpeedKmh?.let { it.isFinite() && it >= 0 && it <= 0.01 } == true
        return when (command.action) {
            MotorAction.START -> t.state == TreadmillState.STOPPED && stoppedBelt && maximum(t) >= 1.0
            MotorAction.RESUME -> t.state == TreadmillState.PAUSED && stoppedBelt && command.speedKmh.isFinite() && command.speedKmh in 1.0..maximum(t) && kotlin.math.round(command.speedKmh * 1000) / 1000 <= maximum(t)
            MotorAction.PAUSE -> t.state in setOf(TreadmillState.RUNNING, TreadmillState.STARTING)
            MotorAction.STOP -> t.state == TreadmillState.PAUSED && stoppedBelt
            MotorAction.SPEED -> t.state == TreadmillState.RUNNING && command.speedKmh.isFinite() &&
                command.speedKmh in 1.0..maximum(t) && kotlin.math.round(command.speedKmh * 1000) / 1000 <= maximum(t)
        }
    }
    fun confirmed(command: MotorCommand, t: TreadmillTelemetry): Boolean = when (command.action) {
        MotorAction.START -> t.state == TreadmillState.RUNNING && t.targetSpeedKmh?.let { kotlin.math.abs(it - 1.0) < 0.01 } == true
        MotorAction.RESUME -> t.state == TreadmillState.RUNNING && t.targetSpeedKmh?.let { kotlin.math.abs(it - command.speedKmh) < 0.01 } == true
        MotorAction.PAUSE -> t.state == TreadmillState.PAUSED
        MotorAction.STOP -> t.state == TreadmillState.STOPPED
        MotorAction.SPEED -> t.state == TreadmillState.RUNNING && t.targetSpeedKmh?.let { kotlin.math.abs(it - command.speedKmh) < 0.01 } == true
    }
}
