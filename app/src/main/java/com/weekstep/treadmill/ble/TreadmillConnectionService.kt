package com.weekstep.treadmill.ble

import android.app.*
import android.content.Intent
import android.os.IBinder
import com.weekstep.MainActivity
import com.weekstep.R
import com.weekstep.WeekStepApplication
import com.weekstep.treadmill.domain.TreadmillDevice
import com.weekstep.treadmill.protocol.ConnectionState
import com.weekstep.ui.localized
import com.weekstep.data.AppLanguage
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.dropWhile

/** User-started connected-device service; no automatic Bluetooth connection or motor writes. */
class TreadmillConnectionService : Service() {
    companion object { const val ADDRESS = "address"; const val NAME = "device_name"; const val SERVICES = "services"; const val DISCONNECT = "com.weekstep.treadmill.DISCONNECT" }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var foregroundStarted = false
    private var language = AppLanguage.SYSTEM
    private val container get() = (application as WeekStepApplication).container
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == DISCONNECT) { container.treadmills.disconnect(); stopSelf(); return START_NOT_STICKY }
        val address = intent?.getStringExtra(ADDRESS) ?: run { stopSelf(); return START_NOT_STICKY }
        if (!BlePermissionManager.granted(this)) { stopSelf(); return START_NOT_STICKY }
        showNotification(localized(language))
        foregroundStarted = true
        container.treadmills.connect(TreadmillDevice(address, intent.getStringExtra(NAME), intent.getStringArrayExtra(SERVICES)?.toSet() ?: emptySet()))
        return START_NOT_STICKY
    }
    override fun onCreate() {
        super.onCreate()
        scope.launch { container.preferences.settings.collect { language = it.language; if (foregroundStarted) showNotification(localized(language)) } }
        scope.launch {
            container.treadmills.connection.dropWhile { it.state in setOf(ConnectionState.DISCONNECTED, ConnectionState.ERROR) }.collect {
                if (it.state == ConnectionState.DISCONNECTED || it.state == ConnectionState.ERROR) stopSelf()
            }
        }
    }
    private fun showNotification(context: android.content.Context) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("treadmill", context.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        startForeground(41, Notification.Builder(context, "treadmill").setSmallIcon(R.drawable.ic_weekstep)
            .setContentTitle(context.getString(R.string.app_name)).setContentText(context.getString(R.string.notification_connected))
            .setContentIntent(open).setOngoing(true).build())
    }
    override fun onDestroy() { scope.cancel(); container.treadmills.disconnect(); super.onDestroy() }
}
