package com.weekstep.treadmill.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.Build
import com.weekstep.treadmill.protocol.ConnectionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import java.util.UUID

/** One GATT operation at a time. A transport acknowledgement never changes workout state. */
@SuppressLint("MissingPermission")
class TreadmillGattClient(private val context: Context) {
    val connection = MutableStateFlow(ConnectionState.DISCONNECTED)
    val notifications = Channel<ByteArray>(64)
    @Volatile private var gatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    @Volatile private var notifyId: UUID? = null
    private val connected = CompletableDeferred<Unit>()
    private val services = CompletableDeferred<Unit>()
    private val mtu = CompletableDeferred<Unit>()
    @Volatile private var operation: CompletableDeferred<Unit>? = null
    private val mutex = Mutex()
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (g !== gatt) return
            if (status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED) connected.complete(Unit)
            else if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) fail()
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== gatt) return
            if (status == BluetoothGatt.GATT_SUCCESS) services.complete(Unit) else fail()
        }
        override fun onMtuChanged(g: BluetoothGatt, value: Int, status: Int) { if (g === gatt) mtu.complete(Unit) }
        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) { if (g === gatt) completeOperation(status) }
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) { if (g === gatt) completeOperation(status) }
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) { receive(g, c, value) }
        @Deprecated("Legacy Android callback")
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT < 33) receive(g, c, c.value ?: return)
        }
    }
    private fun receive(g: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
        if (g === gatt && c.uuid == notifyId && notifications.trySend(value.copyOf()).isFailure) fail()
    }
    private fun completeOperation(status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) operation?.complete(Unit)
        else operation?.completeExceptionally(IllegalStateException("GATT operation failed: $status"))
    }
    private fun fail() {
        connection.value = ConnectionState.ERROR
        val error = IllegalStateException("GATT connection lost")
        connected.completeExceptionally(error); services.completeExceptionally(error); mtu.completeExceptionally(error)
        operation?.completeExceptionally(error)
        notifications.close(error)
        val old = gatt; gatt = null
        runCatching { old?.disconnect(); old?.close() }
    }
    suspend fun connect(address: String, serviceId: UUID, writeId: UUID, notificationId: UUID) {
        check(BlePermissionManager.granted(context))
        connection.value = ConnectionState.CONNECTING
        try {
            val adapter = checkNotNull(context.getSystemService(BluetoothManager::class.java)?.adapter)
            check(adapter.isEnabled)
            notifyId = notificationId
            gatt = checkNotNull(adapter.getRemoteDevice(address).connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE))
            withTimeout(15000) { connected.await() }
            val client = checkNotNull(gatt)
            connection.value = ConnectionState.DISCOVERING
            check(client.discoverServices())
            withTimeout(10000) { services.await() }
            val service = checkNotNull(client.getService(serviceId))
            writeCharacteristic = checkNotNull(service.getCharacteristic(writeId))
            val notify = checkNotNull(service.getCharacteristic(notificationId))
            check(notify.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0)
            check(writeCharacteristic!!.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0)
            // Request enough ATT capacity; notification framing itself is not reinterpreted.
            if (client.requestMtu(185)) withTimeout(10000) { mtu.await() }
            connection.value = ConnectionState.SUBSCRIBING
            check(client.setCharacteristicNotification(notify, true))
            val descriptor = checkNotNull(notify.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")))
            mutex.withLock {
                operation = CompletableDeferred()
                val bytes = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                val submitted = if (Build.VERSION.SDK_INT >= 33) client.writeDescriptor(descriptor, bytes) == BluetoothStatusCodes.SUCCESS
                    else { descriptor.value = bytes; client.writeDescriptor(descriptor) }
                check(submitted)
                try { withTimeout(10000) { operation!!.await() } } finally { operation = null }
            }
            connection.value = ConnectionState.READY
        } catch (error: Exception) { fail(); throw error }
    }
    suspend fun write(bytes: ByteArray) = mutex.withLock {
        val client = checkNotNull(gatt)
        val characteristic = checkNotNull(writeCharacteristic)
        val type = if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0)
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT else BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        operation = CompletableDeferred()
        try {
            val submitted = if (Build.VERSION.SDK_INT >= 33) client.writeCharacteristic(characteristic, bytes, type) == BluetoothStatusCodes.SUCCESS
                else { characteristic.writeType = type; characteristic.value = bytes; client.writeCharacteristic(characteristic) }
            check(submitted)
            withTimeout(10000) { operation!!.await() }
        } finally { operation = null }
    }
    fun disconnect() {
        val old = gatt; gatt = null
        runCatching { old?.disconnect(); old?.close() }
        operation?.cancel(); connected.cancel(); services.cancel(); mtu.cancel()
        notifications.close()
        connection.value = ConnectionState.DISCONNECTED
    }
}
