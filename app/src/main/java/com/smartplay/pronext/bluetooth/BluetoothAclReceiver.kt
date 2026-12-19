package com.smartplay.pronext.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.smartplay.pronext.SmartPlayApp
import java.util.Locale

/**
 * Starts the RFCOMM foreground service only when a paired Maruti/Suzuki head unit
 * connects (ignoring earbuds/watches), guarded against Android 12-17 FGS/permission restrictions.
 */
class BluetoothAclReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val device: BluetoothDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        val name = runCatching { device.name }.getOrNull().orEmpty().lowercase(Locale.US)
        val mac = runCatching { device.address }.getOrNull().orEmpty()
        val app = context.applicationContext as? SmartPlayApp
        val savedMac = app?.repository?.snapshot?.value?.pairedDeviceMac.orEmpty()

        val looksLikeCar = name.contains("maruti") ||
            name.contains("suzuki") ||
            name.contains("smartplay") ||
            (savedMac.isNotBlank() && mac.equals(savedMac, ignoreCase = true))

        if (!looksLikeCar) return

        runCatching {
            SmartPlayService.start(context)
        }
    }
}
