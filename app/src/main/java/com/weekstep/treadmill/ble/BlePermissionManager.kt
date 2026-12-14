package com.weekstep.treadmill.ble

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object BlePermissionManager {
    val required: Array<String> get() = if (Build.VERSION.SDK_INT >= 31)
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    fun granted(context: Context) = required.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}
