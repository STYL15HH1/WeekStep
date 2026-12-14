package com.weekstep.treadmill.protocol

import android.content.Context
import com.weekstep.treadmill.domain.TreadmillDevice
import com.weekstep.treadmill.protocol.pitpat.Ba04Profile
import com.weekstep.treadmill.protocol.pitpat.PitPatFfDriver

data class DriverRegistration(val profile: TreadmillDeviceProfile, val create: (Context) -> TreadmillDriver)

/** Discovery and connection share one registry; only the selected driver is instantiated. */
class TreadmillRegistry(private val registrations: List<DriverRegistration> = listOf(
    DriverRegistration(Ba04Profile) { PitPatFfDriver(it) },
)) {
    fun match(device: TreadmillDevice): DriverRegistration? = registrations.firstOrNull { it.profile.canHandle(device) }
}
