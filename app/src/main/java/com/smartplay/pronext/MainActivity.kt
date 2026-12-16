package com.smartplay.pronext

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartplay.pronext.ui.SmartPlayRootScreen
import com.smartplay.pronext.ui.theme.SmartPlayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartPlayTheme {
                val vm: SmartPlayViewModel = viewModel()
                var hasBtPermissions by remember { mutableStateOf(checkPermissions()) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasBtPermissions = checkPermissions()
                    if (hasBtPermissions) {
                        vm.startService()
                    }
                }

                LaunchedEffect(Unit) {
                    if (hasBtPermissions) {
                        vm.startService()
                    } else {
                        permissionLauncher.launch(requiredPermissions())
                    }
                }

                SmartPlayRootScreen(
                    viewModel = vm,
                    hasBluetoothPermissions = hasBtPermissions,
                    onRequestPermissions = { permissionLauncher.launch(requiredPermissions()) }
                )
            }
        }
    }

    private fun requiredPermissions(): Array<String> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    private fun checkPermissions(): Boolean {
        val btOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return btOk
    }
}
