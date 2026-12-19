package com.smartplay.pronext.bluetooth

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.smartplay.pronext.MainActivity
import com.smartplay.pronext.SmartPlayApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class SmartPlayService : Service() {

    companion object {
        const val CHANNEL_ID = "smartplay_link_channel"
        const val NOTIF_ID = 1001
        const val ACTION_START = "com.smartplay.pronext.ACTION_START"
        const val ACTION_STOP = "com.smartplay.pronext.ACTION_STOP"
        const val ACTION_SYNC = "com.smartplay.pronext.ACTION_SYNC"

        fun start(context: Context) {
            val intent = Intent(context, SmartPlayService::class.java).apply { action = ACTION_START }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SmartPlayService::class.java).apply { action = ACTION_STOP }
            runCatching {
                context.startService(intent)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var btReceiverRegistered = false

    private val btStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            val manager = (application as SmartPlayApp).smartPlayManager
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
                BluetoothAdapter.STATE_ON -> manager.onBluetoothTurnedOn()
                BluetoothAdapter.STATE_TURNING_OFF, BluetoothAdapter.STATE_OFF -> manager.onBluetoothTurnedOff()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        promoteForeground("Listening for Maruti Head Unit...")
        registerBtStateReceiver()
        val manager = (application as SmartPlayApp).smartPlayManager
        serviceScope.launch {
            manager.connectionStatus.collect { status ->
                val text = when (status.state) {
                    ConnectionState.CONNECTED ->
                        if (status.isSyncing) "Syncing with ${status.remoteName}..."
                        else "Connected to ${status.remoteName}"
                    ConnectionState.LISTENING -> "Ready — waiting for SmartPlay Head Unit"
                    ConnectionState.ERROR -> status.message
                    ConnectionState.STOPPED -> "Link stopped"
                }
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(NOTIF_ID, buildNotification(text))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = (application as SmartPlayApp).smartPlayManager
        when (intent?.action) {
            ACTION_STOP -> {
                manager.stopAll()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC -> {
                promoteForeground("Syncing vehicle telemetry...")
                manager.startListening()
                manager.triggerSyncNow()
            }
            else -> {
                promoteForeground("Ready — waiting for SmartPlay Head Unit")
                manager.startListening()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (btReceiverRegistered) {
            runCatching { unregisterReceiver(btStateReceiver) }
            btReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerBtStateReceiver() {
        if (btReceiverRegistered) return
        runCatching {
            val filter = IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED)
            ContextCompat.registerReceiver(this, btStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            btReceiverRegistered = true
        }
    }

    private fun promoteForeground(statusText: String) {
        val notification = buildNotification(statusText)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
        }.onFailure {
            // Avoid crash if Android 14+ rejects connectedDevice FGS before BLUETOOTH_CONNECT grant
            runCatching { stopSelf() }
        }
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SmartPlay Pro Bluetooth Link",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Persistent RFCOMM/SPP connection & car telemetry sync"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val syncIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SmartPlayService::class.java).apply { action = ACTION_SYNC },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SmartPlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("SmartPlay Pro Next")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_popup_sync, "Sync Car", syncIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .build()
    }
}
