package com.weekstep.treadmill.protocol.pitpat

/** Called once per notification, including rejected packets, never by a periodic timer. */
class PitPatHeartbeat {
    private var counter = 0
    @Synchronized fun next(command: ByteArray? = null): ByteArray {
        val payload = command ?: byteArrayOf(0x6A, 5, 0xFD.toByte(), 0xF8.toByte(), 0x43)
        val frame = byteArrayOf(0x4D, 0, counter.toByte(), payload.size.toByte()) + payload
        counter = (counter + 1) and 255
        return frame
    }
}
