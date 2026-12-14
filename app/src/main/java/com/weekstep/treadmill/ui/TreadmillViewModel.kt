package com.weekstep.treadmill.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.weekstep.WeekStepApplication
import com.weekstep.treadmill.ble.*
import com.weekstep.treadmill.domain.TreadmillDevice
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class TreadmillViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as WeekStepApplication).container
    val connection = container.treadmills.connection
    val homeDevice = container.preferences.homeTreadmill.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun command(action: suspend com.weekstep.treadmill.protocol.TreadmillControls.() -> Unit) {
        viewModelScope.launch { container.treadmills.control(action) }
    }
    val devices = MutableStateFlow<List<TreadmillDevice>>(emptyList())
    val scanning = MutableStateFlow(false)
    val scanError = MutableStateFlow(false)
    private var scanJob: Job? = null
    fun supports(device: TreadmillDevice) = container.treadmills.supports(device)
    fun scan() {
        stopScan(); devices.value = emptyList(); scanError.value = false
        scanJob = viewModelScope.launch {
            scanning.value = true
            try {
                withTimeoutOrNull(12000) {
                    TreadmillScanner(getApplication()).scan().collect { device ->
                        devices.update { list -> (list.filterNot { it.address == device.address } + device).sortedBy { it.name ?: "" } }
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { scanError.value = true }
            finally { scanning.value = false }
        }
    }
    fun stopScan() { scanJob?.cancel(); scanJob = null; scanning.value = false }
    fun connect(device: TreadmillDevice) {
        stopScan()
        try {
            ContextCompat.startForegroundService(getApplication(), Intent(getApplication(), TreadmillConnectionService::class.java)
                .putExtra(TreadmillConnectionService.ADDRESS, device.address).putExtra(TreadmillConnectionService.NAME, device.name)
                .putExtra(TreadmillConnectionService.SERVICES, device.advertisedServices.toTypedArray()))
        } catch (_: Exception) { scanError.value = true }
    }
    fun disconnect() { container.treadmills.disconnect() }
    override fun onCleared() { stopScan() }
}
