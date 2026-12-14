package com.weekstep.treadmill.domain

enum class TreadmillState { STARTING, RUNNING, PAUSED, STOPPED }
enum class DeviceSupportStatus { VERIFIED, COMPATIBLE, EXPERIMENTAL, UNSUPPORTED }
data class TreadmillDevice(val address: String, val name: String?, val advertisedServices: Set<String> = emptySet())
data class TreadmillTelemetry(
    val state: TreadmillState,
    val distanceMeters: Long? = null,
    val durationMillis: Long? = null,
    val currentSpeedKmh: Double? = null,
    val targetSpeedKmh: Double? = null,
    val maxSpeedKmh: Double? = null,
    val firmwareVersion: Int? = null,
    val deviceType: Int? = null,
    val cycle: Int? = null,
    val caloriesKcal: Long? = null,
)
