package com.weekstep.treadmill.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import com.weekstep.treadmill.domain.TreadmillDevice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

class TreadmillScanner(private val context: Context) {
    @SuppressLint("MissingPermission")
    fun scan() = callbackFlow {
        check(BlePermissionManager.granted(context)) { "Bluetooth permissions missing" }
        val scanner = context.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner
        checkNotNull(scanner) { "Bluetooth unavailable" }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                trySend(TreadmillDevice(result.device.address, result.scanRecord?.deviceName ?: result.device.name,
                    result.scanRecord?.serviceUuids?.map { it.toString() }?.toSet() ?: emptySet()))
            }
            override fun onScanFailed(errorCode: Int) { close(IllegalStateException("BLE scan failed: $errorCode")) }
        }
        scanner.startScan(emptyList(), ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
        awaitClose { runCatching { scanner.stopScan(callback) } }
    }
}
