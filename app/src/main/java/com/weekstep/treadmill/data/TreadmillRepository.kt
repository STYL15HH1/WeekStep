package com.weekstep.treadmill.data

import android.content.Context
import com.weekstep.treadmill.domain.*
import com.weekstep.treadmill.protocol.*
import com.weekstep.treadmill.protocol.pitpat.PitPatFfDriver
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class TreadmillConnection(
    val state: ConnectionState = ConnectionState.DISCONNECTED,
    val device: TreadmillDevice? = null,
    val capabilities: TreadmillCapabilities = TreadmillCapabilities(),
    val telemetry: TreadmillTelemetry? = null,
    val diagnostics: TransportDiagnostics = TransportDiagnostics(),
    val session: SessionResult = SessionResult.NONE,
    val saveError: Boolean = false,
    val commandPending: Boolean = false,
    val commandError: Boolean = false,
)
class TreadmillRepository(
    private val context: Context,
    private val sessions: TreadmillSessionRepository,
    private val refreshWidgets: suspend () -> Unit,
    private val registry: TreadmillRegistry = TreadmillRegistry(),
    private val rememberDevice: suspend (TreadmillDevice) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val current = MutableStateFlow(TreadmillConnection())
    val connection = current.asStateFlow()
    private var driver: TreadmillDriver? = null
    private var job: Job? = null
    private val controlLock = kotlinx.coroutines.sync.Mutex()
    suspend fun control(action: suspend TreadmillControls.() -> Unit) {
        if (!controlLock.tryLock()) return
        val selected = driver
        try {
            check(current.value.state == ConnectionState.READY && current.value.telemetry != null)
            val controls = checkNotNull(selected?.controls)
            current.update { it.copy(commandPending = true, commandError = false) }
            controls.action()
        } catch (e: CancellationException) {
            // Timeout is a failed command, not a confirmed motor transition.
            if (e is TimeoutCancellationException && driver === selected) current.update { it.copy(commandError = true) }
            else throw e
        } catch (_: Exception) { if (driver === selected) current.update { it.copy(commandError = true) } }
        finally {
            if (driver === selected) current.update { it.copy(commandPending = false) }
            controlLock.unlock()
        }
    }
    fun supports(device: TreadmillDevice) = registry.match(device) != null
    fun connect(device: TreadmillDevice) {
        if (current.value.state !in setOf(ConnectionState.DISCONNECTED, ConnectionState.ERROR)) return
        job?.cancel()
        driver?.disconnect()
        val chosen = registry.match(device)?.create?.invoke(context)
        if (chosen == null) { current.update { it.copy(state = ConnectionState.ERROR) }; return }
        driver = chosen
        current.value = TreadmillConnection(ConnectionState.CONNECTING, device, chosen.capabilities)
        job = scope.launch {
            try {
                coroutineScope {
                    launch { chosen.connection.collect { state ->
                        // The driver's initial idle value precedes connect(); do not end the service for it.
                        if (state != ConnectionState.DISCONNECTED) current.update { it.copy(state = state,
                            telemetry = if (state == ConnectionState.ERROR) null else it.telemetry) }
                    } }
                    launch { chosen.diagnostics.collect { value -> current.update { it.copy(diagnostics = value) } } }
                    launch(start = CoroutineStart.UNDISPATCHED) {
                        chosen.telemetry.collect { value ->
                            current.update { it.copy(telemetry = value) }
                            try {
                                val result = sessions.accept(device.address, chosen.profile.id, value)
                                current.update { it.copy(session = if (result == SessionResult.NONE) it.session else result, saveError = false) }
                                // A widget refresh failure must not report a successfully committed workout as lost.
                                if (result == SessionResult.SAVED) {
                                    try { refreshWidgets() }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { /* Periodic widget work retries the refresh. */ }
                                }
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { current.update { it.copy(saveError = true) } }
                        }
                    }
                    chosen.connect(device)
                    try { rememberDevice(device) }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { /* Remembering a shortcut must not interrupt telemetry. */ }
                    awaitCancellation()
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { current.update { it.copy(state = ConnectionState.ERROR) }; chosen.disconnect() }
        }
    }
    fun disconnect() {
        job?.cancel(); job = null
        driver?.disconnect(); driver = null
        current.update { it.copy(state = if (it.state == ConnectionState.ERROR) ConnectionState.ERROR else ConnectionState.DISCONNECTED, telemetry = null, commandPending = false) }
    }
}
