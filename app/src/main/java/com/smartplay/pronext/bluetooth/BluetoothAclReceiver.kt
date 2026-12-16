package com.smartplay.pronext.bluetooth

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Starts the reliable RFCOMM foreground service when an ACL Bluetooth link connects,
 * without the stock app's SharedPreferences MAC-skipping bug.
 */
class BluetoothAclReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED) {
            runCatching {
                SmartPlayService.start(context)
            }
        }
    }
}
