package com.weekstep.treadmill

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.weekstep.data.WeekStepDatabase
import com.weekstep.treadmill.data.*
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class RepositoryTest {
    @Test fun genericDriverFeedsOneActivityAndDisconnectClearsLiveTelemetry() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, WeekStepDatabase::class.java).build()
        val fake = FakeDriver()
        val refreshes = AtomicInteger()
        val repository = TreadmillRepository(context, TreadmillSessionRepository(db), {
            refreshes.incrementAndGet()
            error("Simulated launcher refresh failure after committed workout")
        }, TreadmillRegistry(listOf(DriverRegistration(fake.profile) { fake })))
        try {
            assertFalse(repository.supports(TreadmillDevice("unknown", null)))
            repository.connect(TreadmillDevice("fake", "Test treadmill"))
            withTimeout(5000) { repository.connection.first { it.state == ConnectionState.READY } }
            fake.values.emit(TreadmillTelemetry(TreadmillState.RUNNING, distanceMeters = 100, durationMillis = 60000))
            withTimeout(5000) { repository.connection.first { it.session == SessionResult.OPEN } }
            assertTrue(db.dao().activities().isEmpty())
            fake.values.emit(TreadmillTelemetry(TreadmillState.STOPPED, distanceMeters = 125, durationMillis = 65000))
            withTimeout(5000) { while (refreshes.get() == 0) delay(10) }
            assertEquals(125L, db.dao().activities().single().distanceMeters)
            assertEquals("fake-profile", db.dao().activities().single().deviceProfile)
            assertFalse(repository.connection.value.saveError)
            repository.disconnect()
            assertEquals(ConnectionState.DISCONNECTED, repository.connection.value.state)
            assertNull(repository.connection.value.telemetry)
            assertTrue(fake.disconnected)
        } finally { repository.disconnect(); db.close() }
    }

    private class FakeDriver : TreadmillDriver {
        override val profile = object : TreadmillDeviceProfile {
            override val id = "fake-profile"
            override val support = DeviceSupportStatus.EXPERIMENTAL
            override val capabilities = TreadmillCapabilities(telemetry = true, distance = true, duration = true)
            override fun canHandle(device: TreadmillDevice) = device.address == "fake"
        }
        val values = MutableSharedFlow<TreadmillTelemetry>()
        override val telemetry = values.asSharedFlow()
        override val connection = MutableStateFlow(ConnectionState.DISCONNECTED)
        override val diagnostics = MutableStateFlow(TransportDiagnostics())
        var disconnected = false
        override suspend fun connect(device: TreadmillDevice) { connection.value = ConnectionState.READY }
        override fun disconnect() { disconnected = true; connection.value = ConnectionState.DISCONNECTED }
    }
}
