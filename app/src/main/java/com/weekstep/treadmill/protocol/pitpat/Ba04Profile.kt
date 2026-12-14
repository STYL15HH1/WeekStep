package com.weekstep.treadmill.protocol.pitpat

import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import java.util.UUID

object Ba04Profile : TreadmillDeviceProfile {
    override val id = "BA04"
    // External owner-run PoC verified. Android-native verification is a separate gate.
    override val support = DeviceSupportStatus.VERIFIED
    override val capabilities = TreadmillCapabilities(telemetry = true, distance = true, duration = true,
        calories = true, currentSpeed = true, targetSpeed = true, maxSpeed = true,
        start = true, pause = true, resume = true, stop = true, speedControl = true)
    val service: UUID = UUID.fromString("0000ffff-0000-1000-8000-00805f9b34fb")
    val write: UUID = UUID.fromString("0000ff01-0000-1000-8000-00805f9b34fb")
    val notify: UUID = UUID.fromString("0000ff02-0000-1000-8000-00805f9b34fb")
    const val FALLBACK_MAX_SPEED = 6.0
    override fun canHandle(device: TreadmillDevice) = device.name == "PitPat-T01"
        || device.advertisedServices.any { it.equals(service.toString(), ignoreCase = true) }
}
