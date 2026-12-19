package com.smartplay.pronext.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.FileOutputStream
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartplay.pronext.R
import com.smartplay.pronext.SmartPlayViewModel
import com.smartplay.pronext.bluetooth.ConnectionState
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.MarutiCarModel
import com.smartplay.pronext.data.MarutiCatalog
import com.smartplay.pronext.data.MarutiChannel
import com.smartplay.pronext.data.ResolvedMarutiSelection
import com.smartplay.pronext.data.SavedSyncProfile
import com.smartplay.pronext.data.TelemetryJsonParser
import com.smartplay.pronext.protocol.WireLogEntry
import com.smartplay.pronext.ui.theme.CockpitBg
import com.smartplay.pronext.ui.theme.CockpitBgBottom
import com.smartplay.pronext.ui.theme.CockpitBorder
import com.smartplay.pronext.ui.theme.CockpitBorderGlow
import com.smartplay.pronext.ui.theme.CockpitSurface
import com.smartplay.pronext.ui.theme.CockpitSurfaceAlt
import com.smartplay.pronext.ui.theme.CyanAccent
import com.smartplay.pronext.ui.theme.EmeraldOk
import com.smartplay.pronext.ui.theme.RoseAlert
import com.smartplay.pronext.ui.theme.SportAmber
import com.smartplay.pronext.ui.theme.TextMuted
import com.smartplay.pronext.ui.theme.TextPrimary
import com.smartplay.pronext.ui.theme.VioletGlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavTab(val label: String, val icon: ImageVector) {
    COCKPIT("Cockpit", Icons.Rounded.DirectionsCar),
    MEDIA("Media", Icons.Rounded.Radio),
    CABIN("Cabin", Icons.Rounded.GraphicEq),
    SETTINGS("Settings", Icons.Rounded.Tune)
}

@Composable
fun SmartPlayRootScreen(
    viewModel: SmartPlayViewModel,
    hasBluetoothPermissions: Boolean,
    onRequestPermissions: () -> Unit
) {
    val connection by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val snapshot by viewModel.carSnapshot.collectAsStateWithLifecycle()
    val profile by viewModel.savedProfile.collectAsStateWithLifecycle()
    val logs by viewModel.wireLogs.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCarPicker by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }
    var dismissedPickerOnce by remember { mutableStateOf(false) }
    var dismissedTutorialOnce by remember { mutableStateOf(false) }
    val carSelection = remember(snapshot.deviceInfo, snapshot.telemetry.tpms, profile) {
        MarutiCatalog.resolve(snapshot, profile)
    }
    LaunchedEffect(profile.hasCompletedTutorial, dismissedTutorialOnce) {
        if (!profile.hasCompletedTutorial && !dismissedTutorialOnce) {
            kotlinx.coroutines.delay(500)
            if (!profile.hasCompletedTutorial && !dismissedTutorialOnce) {
                showTutorial = true
            }
        }
    }
    LaunchedEffect(carSelection.needsUserSelection, dismissedPickerOnce, profile.hasCompletedTutorial, showTutorial) {
        if (profile.hasCompletedTutorial && !showTutorial && carSelection.needsUserSelection && !dismissedPickerOnce) {
            kotlinx.coroutines.delay(450)
            if (carSelection.needsUserSelection && !dismissedPickerOnce && !showTutorial) {
                showCarPicker = true
            }
        }
    }
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()

    val pickCarPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            uiScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: return@runCatching null
                        val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                            ?: return@runCatching null
                        val maxW = 960
                        val scale = if (bmp.width > maxW) maxW.toFloat() / bmp.width else 1f
                        val outBmp = if (scale < 1f) {
                            Bitmap.createScaledBitmap(bmp, maxW, (bmp.height * scale).toInt().coerceAtLeast(1), true)
                        } else bmp
                        val target = File(context.filesDir, "custom_car_avatar.jpg")
                        FileOutputStream(target).use { out ->
                            outBmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                        }
                        if (outBmp !== bmp) outBmp.recycle()
                        bmp.recycle()
                        target.absolutePath
                    }.getOrNull()
                }
                if (savedPath != null) {
                    viewModel.setCustomCarPhotoPath(savedPath)
                    showCarPicker = false
                    dismissedPickerOnce = true
                    Toast.makeText(context, "Custom car photo saved", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not load image", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            uiScope.launch {
                val ok = runCatching {
                    val json = viewModel.buildExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }
                }.isSuccess
                Toast.makeText(
                    context,
                    if (ok) "Exported SmartPlay data (${logs.size} logs)" else "Export failed",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val shareExportAction: () -> Unit = {
        uiScope.launch {
            runCatching {
                val intent = viewModel.buildShareIntent()
                context.startActivity(intent)
            }.onFailure { err ->
                Toast.makeText(context, "Share failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val saveExportAction: () -> Unit = {
        saveDocumentLauncher.launch(viewModel.suggestedExportFilename())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CockpitBg, CockpitBgBottom, CockpitBg)
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                Surface(
                    color = CockpitSurface.copy(alpha = 0.96f),
                    border = BorderStroke(0.8.dp, CockpitBorder),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        NavTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp)) },
                                label = {
                                    Text(
                                        tab.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanAccent,
                                    selectedTextColor = CyanAccent,
                                    indicatorColor = CyanAccent.copy(alpha = 0.14f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TopStatusBar(
                    connection = connection,
                    profile = profile,
                    hasPermissions = hasBluetoothPermissions,
                    onRequestPermissions = onRequestPermissions,
                    onStartStop = {
                        if (connection.state == ConnectionState.STOPPED || connection.state == ConnectionState.ERROR) {
                            viewModel.startService()
                        } else {
                            viewModel.stopService()
                        }
                    },
                    onSyncNow = { viewModel.syncNow() },
                    onQuickExport = shareExportAction,
                    onOpenTutorial = { showTutorial = true }
                )

                when (NavTab.entries[selectedTab]) {
                    NavTab.COCKPIT -> CockpitTab(
                        snapshot = snapshot,
                        profile = profile,
                        carSelection = carSelection,
                        onOpenCarPicker = { showCarPicker = true },
                        vm = viewModel
                    )
                    NavTab.MEDIA -> MediaTunerTab(snapshot, profile, viewModel)
                    NavTab.CABIN -> CabinAudioTab(snapshot, profile, viewModel)
                    NavTab.SETTINGS -> SettingsAndLogsTab(
                        connection = connection,
                        snapshot = snapshot,
                        profile = profile,
                        carSelection = carSelection,
                        logs = logs,
                        vm = viewModel,
                        onShareExport = shareExportAction,
                        onSaveExport = saveExportAction,
                        onOpenCarPicker = { showCarPicker = true },
                        onUploadCarPhoto = { pickCarPhotoLauncher.launch("image/*") },
                        onOpenTutorial = { showTutorial = true }
                    )
                }
            }
        }

        if (showTutorial) {
            SetupTutorialDialog(
                onFinish = {
                    viewModel.markTutorialCompleted()
                    showTutorial = false
                    dismissedTutorialOnce = true
                },
                onSkip = {
                    viewModel.markTutorialCompleted()
                    showTutorial = false
                    dismissedTutorialOnce = true
                }
            )
        }

        if (showCarPicker) {
            MarutiCarPickerDialog(
                selection = carSelection,
                selectedId = profile.selectedMarutiModelId,
                detectedSummary = if (snapshot.deviceInfo.model.isNotBlank()) {
                    "HU reported: ${snapshot.deviceInfo.model} • ${snapshot.deviceInfo.carType.ifBlank { "unknown" }}"
                } else {
                    "Car not detected yet — choose your Maruti SmartPlay Pro / Pro+ model"
                },
                onSelect = { model ->
                    viewModel.setCustomCarPhotoPath("")
                    viewModel.selectMarutiModel(model.id)
                    showCarPicker = false
                    dismissedPickerOnce = true
                },
                onUploadPhoto = { pickCarPhotoLauncher.launch("image/*") },
                onDismiss = {
                    showCarPicker = false
                    dismissedPickerOnce = true
                }
            )
        }
    }
}

@Composable
private fun TopStatusBar(
    connection: ConnectionStatus,
    profile: SavedSyncProfile,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onStartStop: () -> Unit,
    onSyncNow: () -> Unit,
    onQuickExport: () -> Unit,
    onOpenTutorial: () -> Unit
) {
    val statusColor by animateColorAsState(
        targetValue = when (connection.state) {
            ConnectionState.CONNECTED -> EmeraldOk
            ConnectionState.LISTENING -> CyanAccent
            ConnectionState.ERROR -> RoseAlert
            ConnectionState.STOPPED -> TextMuted
        },
        label = "statusColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.14f))
                .border(1.dp, statusColor.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (connection.state == ConnectionState.CONNECTED) {
                    Icons.Rounded.BluetoothConnected
                } else {
                    Icons.Rounded.Bluetooth
                },
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "SmartPlay Pro",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (profile.viewOnlyMode) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CyanAccent.copy(alpha = 0.12f),
                        border = BorderStroke(0.6.dp, CyanAccent.copy(alpha = 0.38f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, null, tint = CyanAccent, modifier = Modifier.size(10.dp))
                            Text("VIEW ONLY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
                        }
                    }
                }
            }
            Text(
                connection.message,
                fontSize = 11.sp,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!hasPermissions) {
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = SportAmber),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("Allow BT", fontSize = 12.sp)
            }
        } else {
            if (connection.state == ConnectionState.CONNECTED) {
                Surface(
                    shape = CircleShape,
                    color = CyanAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !connection.isSyncing) { onSyncNow() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (connection.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = CyanAccent
                            )
                        } else {
                            Icon(Icons.Rounded.Sync, "Sync", tint = CyanAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
            }
            HeaderCircleButton(Icons.AutoMirrored.Rounded.HelpOutline, "Setup Guide", TextMuted, onOpenTutorial)
            Spacer(Modifier.width(6.dp))
            HeaderCircleButton(Icons.Rounded.Share, "Export Data", CyanAccent, onQuickExport)
            Spacer(Modifier.width(6.dp))
            HeaderCircleButton(
                Icons.Rounded.PowerSettingsNew,
                "Toggle Service",
                if (connection.state == ConnectionState.STOPPED) TextMuted else EmeraldOk,
                onStartStop
            )
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = CockpitSurface,
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun CockpitTab(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    carSelection: ResolvedMarutiSelection,
    onOpenCarPicker: () -> Unit,
    vm: SmartPlayViewModel
) {
    val volumeEditable = !profile.viewOnlyMode && profile.allowVolumeControl
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val onShareCsv: () -> Unit = {
        runCatching {
            context.startActivity(vm.buildHistoryCsvShareIntent())
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroCarCard(snapshot, profile, carSelection, onOpenCarPicker)
                ClusterGaugesCard(snapshot)
                EnergyFlowCard(snapshot)
                Spacer(Modifier.height(10.dp))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TopDownTpmsCard(snapshot, profile, carSelection)
                TripHistoryChartsCard(snapshot, onShareCsv)
                GlassCard {
                    SectionTitle("Drive Mode Alerts", if (snapshot.alerts.isEmpty()) "All clear" else "${snapshot.alerts.size} active")
                    Spacer(Modifier.height(6.dp))
                    if (snapshot.alerts.isEmpty()) {
                        Text("No active warnings reported by head unit.", fontSize = 12.sp, color = TextMuted)
                    } else {
                        snapshot.alerts.take(5).forEach { alert ->
                            Text(
                                "• ${alert.type}${if (alert.detail.isNotBlank()) " — ${alert.detail}" else ""}",
                                fontSize = 12.sp,
                                color = SportAmber
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 3D Car Hero Garage Card (tap to pick Maruti model)
        HeroCarCard(snapshot, profile, carSelection, onOpenCarPicker)

        // 2. Radial Cluster Gauges (Fuel Efficiency & Eco Score + Secondary Trip Stats)
        ClusterGaugesCard(snapshot)

        // 3. Interactive Top-Down 3D TPMS Chassis Overlay matching selected body style
        TopDownTpmsCard(snapshot, profile, carSelection)

        // 3b. Hybrid / EV Energy Flow Visualizer
        EnergyFlowCard(snapshot)

        // 3c. Trip & Refuel History Charts + CSV Export
        TripHistoryChartsCard(snapshot, onShareCsv)

        // 4. Audio Status / Optional Quick Volume Card
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Audio Snapshot", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        if (volumeEditable) "Live control enabled" else "View-only • ${snapshot.audio.eqPreset.uppercase()} EQ",
                        fontSize = 11.sp,
                        color = if (volumeEditable) EmeraldOk else TextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = snapshot.audio.currentSource.uppercase(),
                        accent = CyanAccent
                    )
                    StatusPill(
                        text = if (snapshot.audio.muted) "MUTE" else "Vol ${snapshot.audio.volume}/${snapshot.audio.maxVolume}",
                        accent = if (snapshot.audio.muted) RoseAlert else EmeraldOk
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (volumeEditable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.toggleMute(!snapshot.audio.muted) }) {
                        Icon(
                            if (snapshot.audio.muted) Icons.AutoMirrored.Rounded.VolumeOff
                            else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Mute",
                            tint = if (snapshot.audio.muted) RoseAlert else CyanAccent
                        )
                    }
                    Slider(
                        value = snapshot.audio.volume.toFloat().coerceIn(0f, snapshot.audio.maxVolume.toFloat()),
                        onValueChange = { vm.setVolume(it.toInt()) },
                        valueRange = 0f..snapshot.audio.maxVolume.toFloat().coerceAtLeast(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = CyanAccent,
                            activeTrackColor = CyanAccent,
                            inactiveTrackColor = CockpitSurfaceAlt
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                LinearProgressIndicator(
                    progress = {
                        (snapshot.audio.volume.toFloat() / snapshot.audio.maxVolume.coerceAtLeast(1).toFloat())
                            .coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = CyanAccent,
                    trackColor = CockpitSurfaceAlt
                )
            }
        }

        // 5. Climate & Wireless Charging Readout Card
        GlassCard {
            SectionTitle(
                title = "Climate & Charging",
                subtitle = when {
                    snapshot.deviceInfo.model.isNotBlank() && !snapshot.deviceInfo.acAvailable -> "Manual AC"
                    snapshot.climate.autoMode -> "AUTO"
                    else -> "Status"
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Cabin Temp",
                    value = snapshot.climate.temperature,
                    unit = "°C",
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Fan Level",
                    value = if (snapshot.climate.fanSpeed > 0) "${snapshot.climate.fanSpeed}" else "--",
                    unit = snapshot.climate.climateControlMode,
                    accent = SportAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Qi Charger",
                    value = if (snapshot.telemetry.wirelessChargingActive) "ON" else "OFF",
                    unit = snapshot.telemetry.wirelessChargingStatus.replace("charging", ""),
                    accent = if (snapshot.telemetry.wirelessChargingActive) EmeraldOk else TextMuted,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Vehicle Alerts
        GlassCard {
            SectionTitle("Vehicle Alerts", if (snapshot.alerts.isEmpty()) "All clear" else "${snapshot.alerts.size} active")
            Spacer(Modifier.height(8.dp))
            if (snapshot.alerts.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldOk)
                    )
                    Text("No active warnings reported by head unit.", fontSize = 13.sp, color = TextMuted)
                }
            } else {
                snapshot.alerts.forEach { alert ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (alert.active) SportAmber else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "${alert.type}${if (alert.detail.isNotBlank()) " — ${alert.detail}" else ""}",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun HeroCarCard(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    selection: ResolvedMarutiSelection,
    onOpenCarPicker: () -> Unit
) {
    val customBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        initialValue = null,
        key1 = profile.customCarPhotoPath
    ) {
        value = if (profile.customCarPhotoPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(profile.customCarPhotoPath)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull()
                else null
            }
        } else {
            null
        }
    }
    val vehicleTitle = selection.displayTitle
    val hwSubtitle = buildList {
        selection.model?.let { add("${it.channel.label} • ${it.bodyLabel}") }
        if (snapshot.deviceInfo.model.isNotBlank()) add(snapshot.deviceInfo.model)
        if (snapshot.deviceInfo.softwareVersion.isNotBlank()) add("SW ${snapshot.deviceInfo.softwareVersion}")
    }.joinToString(" • ").ifBlank {
        if (snapshot.lastSyncedAtMs > 0L) "Last sync ${formatTimestamp(snapshot.lastSyncedAtMs)}"
        else "Tap to select your Maruti model"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenCarPicker() },
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF070C16)),
        border = BorderStroke(
            1.dp,
            if (selection.needsUserSelection) SportAmber.copy(alpha = 0.7f) else CockpitBorderGlow.copy(alpha = 0.65f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.2f)
            ) {
                val loadedCustomBitmap = customBitmap
                if (loadedCustomBitmap != null) {
                    Image(
                        bitmap = loadedCustomBitmap,
                        contentDescription = "$vehicleTitle Custom Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(selection.heroRes),
                        contentDescription = "$vehicleTitle 3D Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                // Soft top/bottom vignette blending car seamlessly into card chrome
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xCC05080F),
                                0.34f to Color.Transparent,
                                0.72f to Color.Transparent,
                                1f to Color(0xF5070C16)
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = vehicleTitle,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = hwSubtitle,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    val pillAccent = if (selection.needsUserSelection) SportAmber else CyanAccent
                    val pillText = when {
                        selection.needsUserSelection -> "SELECT CAR"
                        selection.autoDetected -> "AUTO-DETECTED"
                        else -> "CHANGE CAR"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xAA0C1526),
                        border = BorderStroke(0.8.dp, pillAccent.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = pillAccent, modifier = Modifier.size(11.dp))
                            Text(pillText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pillAccent)
                        }
                    }
                }
            }

            // Bottom quick-glance telemetry strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0A1120))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                HeroStat("RANGE", snapshot.telemetry.drivingRange, snapshot.telemetry.drivingRangeUnit, CyanAccent)
                HeroDivider()
                HeroStat("AVG EFF.", snapshot.telemetry.avgEfficiency, snapshot.telemetry.efficiencyUnit, EmeraldOk)
                HeroDivider()
                HeroStat("ECO SCORE", snapshot.telemetry.ecoScore, "pts", SportAmber)
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, unit: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextMuted, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(unit, fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun HeroDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(34.dp)
            .background(CockpitBorder)
    )
}

@Composable
private fun ClusterGaugesCard(snapshot: CarSnapshot) {
    val effValue = snapshot.telemetry.avgEfficiency.toFloatOrNull() ?: 0f
    val ecoValue = snapshot.telemetry.ecoScore.toFloatOrNull() ?: 0f
    val effFraction = (effValue / 30f).coerceIn(0f, 1f)
    val ecoFraction = (ecoValue / 100f).coerceIn(0f, 1f)

    GlassCard {
        SectionTitle(
            title = "Live Drive Cluster",
            subtitle = if (snapshot.lastSyncedAtMs > 0L) formatTimestamp(snapshot.lastSyncedAtMs) else "Awaiting car"
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            ArcGauge(
                title = "Efficiency",
                valueText = snapshot.telemetry.avgEfficiency,
                unit = snapshot.telemetry.efficiencyUnit,
                fraction = effFraction,
                startColor = CyanAccent,
                endColor = EmeraldOk,
                size = 132.dp
            )
            ArcGauge(
                title = "Eco Score",
                valueText = snapshot.telemetry.ecoScore,
                unit = "pts",
                fraction = ecoFraction,
                startColor = VioletGlow,
                endColor = SportAmber,
                size = 132.dp
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Instant", snapshot.telemetry.instantEfficiency, snapshot.telemetry.efficiencyUnit, CyanAccent, Modifier.weight(1f))
            MetricTile("Avg Speed", snapshot.telemetry.averageSpeed, "km/h", TextPrimary, Modifier.weight(1f))
            MetricTile("Drive Time", snapshot.telemetry.drivingTime, "h:m", EmeraldOk, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        MetricTile(
            label = "Trip Mileage",
            value = snapshot.telemetry.tripMileage,
            unit = snapshot.telemetry.drivingRangeUnit,
            accent = SportAmber,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ArcGauge(
    title: String,
    valueText: String,
    unit: String,
    fraction: Float,
    startColor: Color,
    endColor: Color,
    size: Dp
) {
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "gaugeAnim"
    )
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = CockpitSurfaceAlt,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val sweep = 260f * animated.coerceAtLeast(0.02f)
            drawArc(
                brush = Brush.linearGradient(listOf(startColor, endColor)),
                startAngle = 140f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, fontSize = 10.sp, color = TextMuted)
            Text(valueText, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(unit, fontSize = 10.sp, color = endColor)
        }
    }
}

@Composable
private fun TopDownTpmsCard(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    selection: ResolvedMarutiSelection
) {
    val tpms = snapshot.telemetry.tpms
    val hasAnyTpms = remember(tpms) {
        listOf(tpms.frontLeft, tpms.frontRight, tpms.rearLeft, tpms.rearRight)
            .any { TelemetryJsonParser.hasValidTpmsPressure(it) }
    }
    val showNoTpms = profile.tpmsDisplayMode == "hide" ||
        (profile.tpmsDisplayMode == "auto" && !hasAnyTpms)

    GlassCard {
        SectionTitle(
            title = "Tire Pressure (TPMS)",
            subtitle = if (showNoTpms) "No TPMS" else "${selection.bodyLabel} • ${tpms.unit.uppercase()}"
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0A101D))
                .border(0.8.dp, CockpitBorder, RoundedCornerShape(18.dp))
        ) {
            Image(
                painter = painterResource(selection.topDownRes),
                contentDescription = "Top-down ${selection.bodyLabel} chassis view",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp)
                    .alpha(if (showNoTpms) 0.55f else 1f)
            )
            if (showNoTpms) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xE60B1221),
                    border = BorderStroke(1.dp, CockpitBorderGlow)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "No TPMS",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (profile.tpmsDisplayMode == "hide") "Hidden in Settings"
                            else "Not equipped on this variant",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                // Front Left
                WheelBadge(
                    label = "FL",
                    pressure = tpms.frontLeft,
                    unit = tpms.unit,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 40.dp)
                )
                // Front Right
                WheelBadge(
                    label = "FR",
                    pressure = tpms.frontRight,
                    unit = tpms.unit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 12.dp, top = 40.dp)
                )
                // Rear Left
                WheelBadge(
                    label = "RL",
                    pressure = tpms.rearLeft,
                    unit = tpms.unit,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 40.dp)
                )
                // Rear Right
                WheelBadge(
                    label = "RR",
                    pressure = tpms.rearRight,
                    unit = tpms.unit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 40.dp)
                )
            }
            DoorSeatbeltChassisOverlays(snapshot)
        }
    }
}

@Composable
private fun WheelBadge(
    label: String,
    pressure: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    val hasValue = pressure != "--" && pressure.isNotBlank()
    val dotColor = if (hasValue) EmeraldOk else TextMuted
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xD90E1729),
        border = BorderStroke(1.dp, if (hasValue) EmeraldOk.copy(alpha = 0.5f) else CockpitBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            }
            Text(pressure, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (hasValue) TextPrimary else TextMuted)
            Text(unit, fontSize = 9.sp, color = TextMuted)
        }
    }
}

@Composable
private fun MediaTunerTab(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    vm: SmartPlayViewModel
) {
    val canControl = !profile.viewOnlyMode
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!canControl) {
            ViewOnlyNoticeCard("View-Only Mode is active. Turn it off in Settings to control playback or tuner.")
        }

        GlassCard {
            SectionTitle("Now Playing", snapshot.audio.currentSource.uppercase())
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF10243D), Color(0xFF1D1838), Color(0xFF0E1628))
                        )
                    )
                    .border(0.8.dp, CockpitBorderGlow, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(14.dp)) {
                    Text(
                        snapshot.media.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        snapshot.media.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (snapshot.media.album.isNotBlank()) {
                        Text(snapshot.media.album, fontSize = 11.sp, color = CyanAccent)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val progress = if (snapshot.media.durationSec > 0) {
                (snapshot.media.positionSec.toFloat() / snapshot.media.durationSec.toFloat()).coerceIn(0f, 1f)
            } else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = CyanAccent,
                trackColor = CockpitSurfaceAlt
            )
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(snapshot.media.positionSec), fontSize = 11.sp, color = TextMuted)
                Text("Repeat: ${snapshot.media.repeatMode} • Shuffle: ${snapshot.media.shuffleMode}", fontSize = 10.sp, color = TextMuted)
                Text(formatDuration(snapshot.media.durationSec), fontSize = 11.sp, color = TextMuted)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(enabled = canControl, onClick = { vm.sendMediaAction("nextShuffleMode") }) {
                    Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (canControl) TextMuted else TextMuted.copy(0.35f))
                }
                IconButton(enabled = canControl, onClick = { vm.sendMediaAction("previous") }) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = if (canControl) TextPrimary else TextMuted.copy(0.35f), modifier = Modifier.size(30.dp))
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (canControl) CyanAccent else CockpitSurfaceAlt)
                        .clickable(enabled = canControl) {
                            vm.sendMediaAction(if (snapshot.media.isPlaying) "pause" else "play")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (snapshot.media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = if (canControl) CockpitBg else TextMuted,
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(enabled = canControl, onClick = { vm.sendMediaAction("next") }) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = if (canControl) TextPrimary else TextMuted.copy(0.35f), modifier = Modifier.size(30.dp))
                }
                IconButton(enabled = canControl, onClick = { vm.sendMediaAction("nextRepeatMode") }) {
                    Icon(Icons.Rounded.Repeat, "Repeat", tint = if (canControl) TextMuted else TextMuted.copy(0.35f))
                }
            }
        }

        GlassCard {
            SectionTitle("Radio Tuner", snapshot.tuner.unit)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(snapshot.tuner.frequency, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
                Spacer(Modifier.width(6.dp))
                Text(snapshot.tuner.unit, fontSize = 14.sp, color = TextMuted, modifier = Modifier.padding(bottom = 7.dp))
            }
            if (snapshot.tuner.stationText.isNotBlank()) {
                Text(
                    snapshot.tuner.stationText,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            if (canControl) {
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.sendTunerAction("seekDown") }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, CockpitBorder)) {
                        Text("Seek -", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { vm.sendTunerAction("frequencyDown") }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, CockpitBorder)) {
                        Text("Step -", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { vm.sendTunerAction("frequencyUp") }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, CockpitBorder)) {
                        Text("Step +", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { vm.sendTunerAction("seekUp") }, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, CockpitBorder)) {
                        Text("Seek +", fontSize = 12.sp)
                    }
                }
            }
        }

        TunerStationsAndUsbCard(snapshot, canControl, vm)

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun CabinAudioTab(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    vm: SmartPlayViewModel
) {
    val audioEditable = !profile.viewOnlyMode && profile.allowVolumeControl
    val acEditable = !profile.viewOnlyMode && profile.allowClimateControl
    val ambientEditable = !profile.viewOnlyMode && profile.allowAmbientControl

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (profile.viewOnlyMode) {
            ViewOnlyNoticeCard("Audio, AC & Ambient controls are locked (View-Only Mode). Enable any control in Settings.")
        }

        // Audio / EQ Card
        GlassCard {
            SectionTitle(
                "Audio & Equalizer",
                if (audioEditable) "Editable" else "View-Only"
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile("Volume", "${snapshot.audio.volume}/${snapshot.audio.maxVolume}", if (snapshot.audio.muted) "MUTED" else "active", CyanAccent, Modifier.weight(1f))
                MetricTile("Source", snapshot.audio.currentSource.uppercase(), "input", EmeraldOk, Modifier.weight(1f))
                MetricTile("EQ Preset", snapshot.audio.eqPreset.uppercase(), "sound", VioletGlow, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                snapshot.audio.availableEqPresets.forEach { preset ->
                    FilterChip(
                        enabled = audioEditable,
                        selected = snapshot.audio.eqPreset.equals(preset, ignoreCase = true),
                        onClick = { vm.selectEqPreset(preset) },
                        label = { Text(preset.replaceFirstChar { it.uppercaseChar() }, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                            selectedLabelColor = CyanAccent
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            ToneControlRow("Bass", snapshot.audio.bass, audioEditable) { vm.setTone("bass", it) }
            ToneControlRow("Mid", snapshot.audio.mid, audioEditable) { vm.setTone("mid", it) }
            ToneControlRow("Treble", snapshot.audio.treble, audioEditable) { vm.setTone("treble", it) }
        }

        // Climate Control Card
        GlassCard {
            SectionTitle(
                "Climate (AC)",
                when {
                    snapshot.deviceInfo.model.isNotBlank() && !snapshot.deviceInfo.acAvailable -> "Not supported by HU"
                    acEditable -> "Editable"
                    else -> "View-Only"
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricTile("Temp", snapshot.climate.temperature, "°C", CyanAccent, Modifier.weight(1f))
                MetricTile("Fan", "${snapshot.climate.fanSpeed}", snapshot.climate.climateControlMode, SportAmber, Modifier.weight(1f))
                MetricTile("A/C", if (snapshot.climate.acSwitch) "ON" else "OFF", if (snapshot.climate.autoMode) "AUTO" else "MANUAL", EmeraldOk, Modifier.weight(1f))
            }
            if (acEditable) {
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.sendClimateAction("changeTempratureMinus") }, modifier = Modifier.weight(1f)) { Text("Temp -", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("changeTempraturePlus") }, modifier = Modifier.weight(1f)) { Text("Temp +", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("changeFanSpeedMinus") }, modifier = Modifier.weight(1f)) { Text("Fan -", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("changeFanSpeedPlus") }, modifier = Modifier.weight(1f)) { Text("Fan +", fontSize = 11.sp) }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { vm.sendClimateAction("requestAC") }, modifier = Modifier.weight(1f)) { Text("A/C", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("requestAutoAC") }, modifier = Modifier.weight(1f)) { Text("AUTO", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("requestAcOFF") }, modifier = Modifier.weight(1f)) { Text("OFF", fontSize = 11.sp) }
                    OutlinedButton(onClick = { vm.sendClimateAction("changeClimateControlMode") }, modifier = Modifier.weight(1f)) { Text("Mode", fontSize = 11.sp) }
                }
            }
        }

        // Pro DSP, 2D Balance/Fader Pad & 13-Band Custom EQ
        ProDspEqCard(snapshot, audioEditable, vm)

        // Ambient Light Card
        GlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = SportAmber, modifier = Modifier.size(18.dp))
                    Text("Ambient Light", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                if (ambientEditable) {
                    Switch(
                        checked = snapshot.ambientLight.enabled,
                        onCheckedChange = { vm.setAmbientStatus(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = CyanAccent)
                    )
                } else {
                    StatusPill(
                        if (snapshot.ambientLight.enabled) "${snapshot.ambientLight.brightness}%" else snapshot.ambientLight.color.uppercase(),
                        TextMuted
                    )
                }
            }
            if (ambientEditable) {
                Spacer(Modifier.height(8.dp))
                Slider(
                    value = snapshot.ambientLight.brightness.toFloat(),
                    onValueChange = { vm.setAmbientBrightness(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = SportAmber, activeTrackColor = SportAmber)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("#00D2FF", "#FF6B35", "#22C55E", "#A855F7", "#F43F5E", "#FFFFFF").forEach { hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        val sel = snapshot.ambientLight.color.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else CockpitBorder, CircleShape)
                                .clickable { vm.setAmbientColor(hex) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun SettingsAndLogsTab(
    connection: ConnectionStatus,
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    carSelection: ResolvedMarutiSelection,
    logs: List<WireLogEntry>,
    vm: SmartPlayViewModel,
    onShareExport: () -> Unit,
    onSaveExport: () -> Unit,
    onOpenCarPicker: () -> Unit,
    onUploadCarPhoto: () -> Unit,
    onOpenTutorial: () -> Unit
) {
    var customMethod by remember { mutableStateOf("vehicleinfo.requestTPMSInformation") }
    var customParams by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        // 1. Control Safety & View-Only Settings
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Text("Controls & View-Only Mode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    StatusPill(if (profile.viewOnlyMode) "LOCKED" else "CUSTOM", if (profile.viewOnlyMode) CyanAccent else SportAmber)
                }
                Spacer(Modifier.height(8.dp))
                SyncSwitchRow(
                    title = "View-Only Mode (disable all car controls)",
                    checked = profile.viewOnlyMode,
                    onCheckedChange = { vm.updateControlSettings(viewOnlyMode = it) }
                )
                SyncSwitchRow(
                    title = "Allow Volume & Audio controls",
                    checked = profile.allowVolumeControl,
                    enabled = !profile.viewOnlyMode,
                    onCheckedChange = { vm.updateControlSettings(allowVolumeControl = it) }
                )
                SyncSwitchRow(
                    title = "Allow AC / Climate controls",
                    checked = profile.allowClimateControl,
                    enabled = !profile.viewOnlyMode,
                    onCheckedChange = { vm.updateControlSettings(allowClimateControl = it) }
                )
                SyncSwitchRow(
                    title = "Allow Ambient Light controls",
                    checked = profile.allowAmbientControl,
                    enabled = !profile.viewOnlyMode,
                    onCheckedChange = { vm.updateControlSettings(allowAmbientControl = it) }
                )
            }
        }

        // 2. Maruti SmartPlay Pro / Pro+ Garage & Avatar Selector
        item {
            GlassCard {
                val detected = snapshot.deviceInfo
                SectionTitle(
                    "Maruti Garage & Avatar",
                    carSelection.model?.name ?: "Select Car"
                )
                Spacer(Modifier.height(6.dp))
                val summary = if (detected.model.isNotBlank()) {
                    "HU: ${detected.colorTheme.ifBlank { "?" }} ${detected.carType.ifBlank { "?" }} • ${detected.model} (${detected.partNo}, SW ${detected.softwareVersion}) • AC: ${if (detected.acAvailable) "Yes" else "No"}"
                } else {
                    "Supports all 9 Maruti SmartPlay Pro / Pro+ models (NEXA & ARENA)."
                }
                Text(summary, fontSize = 11.sp, color = TextMuted)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenCarPicker,
                        modifier = Modifier.weight(1.2f),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                    ) {
                        Text("Choose Model", color = CockpitBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onUploadCarPhoto,
                        modifier = Modifier.weight(1.0f),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(14.dp), tint = CyanAccent)
                        Spacer(Modifier.width(4.dp))
                        Text("Photo", fontSize = 11.sp, color = CyanAccent)
                    }
                    OutlinedButton(
                        onClick = { vm.resetToAutoDetectCar() },
                        modifier = Modifier.weight(0.8f),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Text("Auto", fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TPMS Display", fontSize = 12.sp, color = TextMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("auto" to "Auto", "hide" to "No TPMS", "show" to "Wheels").forEach { (key, label) ->
                            FilterChip(
                                selected = profile.tpmsDisplayMode == key,
                                onClick = { vm.setTpmsDisplayMode(key) },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent
                                )
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenTutorial,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, Modifier.size(15.dp), tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Open First-Time Setup & Sync Tutorial", fontSize = 12.sp, color = TextPrimary)
                }
            }
        }

        // 3. Export Phone Data & Wire Logs
        item {
            GlassCard {
                SectionTitle("Phone Data & Wire Log Export", "${logs.size} logs")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Exports saved DataStore snapshot, device info, settings, raw storage keys, and persistent TX/RX/SYS wire frames as JSON.",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onShareExport,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                    ) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(15.dp), tint = CockpitBg)
                        Spacer(Modifier.width(6.dp))
                        Text("Share JSON", color = CockpitBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onSaveExport,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Rounded.SaveAlt, null, Modifier.size(15.dp), tint = CyanAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("Save File", color = CyanAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }

        // 4. Sync & Local Storage
        item {
            GlassCard {
                SectionTitle("Sync Automation", "DataStore")
                Spacer(Modifier.height(6.dp))
                SyncSwitchRow("Auto-pull telemetry on connect", profile.autoSyncOnConnect) {
                    vm.updateSyncToggles(autoSync = it)
                }
                SyncSwitchRow("Stream live range / efficiency / speed", profile.autoStartTelemetryStream) {
                    vm.updateSyncToggles(autoTelemetry = it)
                }
                SyncSwitchRow(
                    "Auto-push saved audio profile on connect",
                    profile.autoPushSavedAudioOnConnect,
                    enabled = !profile.viewOnlyMode
                ) {
                    vm.updateSyncToggles(autoPush = it)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.syncNow() },
                        enabled = connection.state == ConnectionState.CONNECTED && !connection.isSyncing,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                    ) {
                        Text("Pull from Car", color = CockpitBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { vm.pushSavedProfile() },
                        enabled = connection.state == ConnectionState.CONNECTED && !profile.viewOnlyMode,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = SportAmber)
                    ) {
                        Text("Push to Car", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.captureCarStateToProfile() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Text("Snapshot -> Profile", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { vm.clearSavedData() },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, RoseAlert.copy(alpha = 0.5f))
                    ) {
                        Text("Reset Cache", fontSize = 11.sp, color = RoseAlert)
                    }
                }
            }
        }

        // 4b. Speed Limit, Alert Toggles, HU Display Standby & Raw CAN Signal Monitor
        item {
            SpeedLimitAlertsAndCanCard(snapshot, profile, connection, vm)
        }

        // 4c. Android Auto & Home Widget Guide
        item {
            AndroidAutoAndWidgetInfoCard()
        }

        // 5. Wire Inspector
        item {
            GlassCard {
                SectionTitle("JSON-RPC Wire Inspector", "${logs.size} saved • 0xDECAFFCE")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customMethod,
                    onValueChange = { customMethod = it },
                    label = { Text("RPC Method") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = customParams,
                    onValueChange = { customParams = it },
                    label = { Text("Params JSON (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.sendCustomRpc(customMethod, customParams) },
                        enabled = connection.state == ConnectionState.CONNECTED,
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text("Send Framed Packet", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { vm.clearWireLogs() },
                        modifier = Modifier.weight(0.8f),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Text("Clear Logs", fontSize = 11.sp, color = TextMuted)
                    }
                }
            }
        }

        items(logs) { log ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CockpitSurface,
                border = BorderStroke(0.8.dp, CockpitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "[${log.direction}] ${log.summary}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when (log.direction) {
                                "TX" -> CyanAccent
                                "RX" -> EmeraldOk
                                else -> SportAmber
                            }
                        )
                        Text(formatTimestamp(log.timestampMs), fontSize = 10.sp, color = TextMuted)
                    }
                    if (log.rawJson.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = log.rawJson,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted,
                            maxLines = 12,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewOnlyNoticeCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CyanAccent.copy(alpha = 0.08f),
        border = BorderStroke(0.8.dp, CyanAccent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Visibility, null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Text(text, fontSize = 12.sp, color = TextPrimary)
        }
    }
}

@Composable
private fun ToneControlRow(label: String, value: Int, enabled: Boolean, onValueChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 12.sp, color = TextMuted, modifier = Modifier.width(50.dp))
        if (enabled) {
            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.toInt()) },
                valueRange = -10f..10f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
            )
        } else {
            LinearProgressIndicator(
                progress = { ((value + 10f) / 20f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = VioletGlow,
                trackColor = CockpitSurfaceAlt
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(if (value > 0) "+$value" else "$value", fontSize = 12.sp, color = TextPrimary, modifier = Modifier.width(26.dp))
    }
}

@Composable
private fun SyncSwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 13.sp,
            color = if (enabled) TextPrimary else TextMuted.copy(alpha = 0.55f),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = CyanAccent)
        )
    }
}

@Composable
private fun StatusPill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun GlassCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CockpitSurface.copy(alpha = 0.92f)),
        border = BorderStroke(0.9.dp, CockpitBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
internal fun SectionTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(subtitle, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = CyanAccent)
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    unit: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CockpitSurfaceAlt,
        border = BorderStroke(0.6.dp, CockpitBorder.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(label, fontSize = 10.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(unit, fontSize = 9.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) return "--"
    return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ms))
}

private fun formatDuration(totalSec: Int): String {
    if (totalSec <= 0) return "0:00"
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

@Composable
private fun MarutiCarPickerDialog(
    selection: ResolvedMarutiSelection,
    selectedId: String,
    detectedSummary: String,
    onSelect: (MarutiCarModel) -> Unit,
    onUploadPhoto: () -> Unit,
    onDismiss: () -> Unit
) {
    var channelFilter by remember { mutableStateOf("ALL") }
    val suggestedIds = remember(selection.suggestedModels) {
        selection.suggestedModels.map { it.id }.toSet()
    }
    val hasNarrowedSuggestions = suggestedIds.size < MarutiCatalog.allModels.size

    val visibleModels = remember(channelFilter, suggestedIds) {
        val base = when (channelFilter) {
            "NEXA" -> MarutiCatalog.allModels.filter { it.channel == MarutiChannel.NEXA }
            "ARENA" -> MarutiCatalog.allModels.filter { it.channel == MarutiChannel.ARENA }
            else -> MarutiCatalog.allModels
        }
        if (hasNarrowedSuggestions) {
            base.sortedByDescending { suggestedIds.contains(it.id) }
        } else {
            base
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0A101E),
            border = BorderStroke(1.dp, CockpitBorderGlow)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Select Your Maruti",
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 18.sp,
                            color = TextPrimary
                        )
                        Text(detectedSummary, fontSize = 11.sp, color = TextMuted)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Text("Close", fontSize = 11.sp, color = TextMuted)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL" to "All (9)", "NEXA" to "NEXA (5)", "ARENA" to "ARENA (4)").forEach { (key, label) ->
                            FilterChip(
                                selected = channelFilter == key,
                                onClick = { channelFilter = key },
                                label = { Text(label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanAccent
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onUploadPhoto,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(15.dp), tint = CyanAccent)
                    Spacer(Modifier.width(6.dp))
                    Text("Use Your Own Car Photo from Gallery", fontSize = 12.sp, color = CyanAccent)
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleModels, key = { it.id }) { car ->
                        val isSelected = car.id == selectedId
                        val isSuggested = hasNarrowedSuggestions && suggestedIds.contains(car.id)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(car) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) Color(0xFF10243C) else CockpitSurface,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 0.9.dp,
                                when {
                                    isSelected -> CyanAccent
                                    isSuggested -> SportAmber.copy(alpha = 0.65f)
                                    else -> CockpitBorder
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(car.heroRes),
                                    contentDescription = car.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF070C16))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            car.name,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        if (isSuggested) {
                                            StatusPill("MATCH", SportAmber)
                                        } else if (car.exactRender) {
                                            StatusPill("3D MODEL", EmeraldOk)
                                        }
                                    }
                                    Text(
                                        "${car.channel.label} • ${car.bodyLabel}",
                                        fontSize = 11.sp,
                                        color = CyanAccent
                                    )
                                    Text(
                                        car.systemLabel,
                                        fontSize = 10.sp,
                                        color = TextMuted
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = CyanAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class TutorialStep(
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun SetupTutorialDialog(
    onFinish: () -> Unit,
    onSkip: () -> Unit
) {
    val steps = remember {
        listOf(
            TutorialStep(
                title = "1. Allow Permissions",
                subtitle = "Keep background car sync reliable",
                bullets = listOf(
                    "Grant Nearby devices (BLUETOOTH_CONNECT) when prompted.",
                    "Allow Notifications so Android keeps the SmartPlay service alive in LISTENING mode.",
                    "Keep Bluetooth turned ON before entering your car."
                ),
                icon = Icons.Rounded.Bluetooth,
                accent = CyanAccent
            ),
            TutorialStep(
                title = "2. Stop the Stock Maruti App",
                subtitle = "Avoid Bluetooth SPP conflicts",
                bullets = listOf(
                    "Both apps listen on the exact same car UUID (5bbd4330-...).",
                    "Open Android Settings → Apps → SmartPlay Pro and tap Force stop.",
                    "If both apps run together, the car may connect to the stock app instead."
                ),
                icon = Icons.Rounded.WarningAmber,
                accent = SportAmber
            ),
            TutorialStep(
                title = "3. Connect & Wait for Sync",
                subtitle = "Head unit connects to your phone",
                bullets = listOf(
                    "Ensure your phone is Bluetooth-paired with Maruti Suzuki.",
                    "Switch the car Ignition / ACC ON so the infotainment screen and MID wake up.",
                    "Watch the top status switch from LISTENING → CONNECTED."
                ),
                icon = Icons.Rounded.BluetoothConnected,
                accent = EmeraldOk
            ),
            TutorialStep(
                title = "4. View-Only Safety Mode",
                subtitle = "Monitor telemetry without accidental edits",
                bullets = listOf(
                    "View-Only Mode is ON by default — AC, Volume, and Ambient controls stay locked.",
                    "Telemetry (Range, Mileage, Eco Score, TPMS, Alerts) pulls automatically on connect.",
                    "To control audio or AC from your phone, unlock them anytime in Settings."
                ),
                icon = Icons.Rounded.Visibility,
                accent = CyanAccent
            ),
            TutorialStep(
                title = "5. Car Avatar & Log Export",
                subtitle = "Personalize your car & debug effortlessly",
                bullets = listOf(
                    "The app auto-detects supported Maruti cars — or tap the Hero card to pick yours or upload a photo.",
                    "Every TX/RX frame is saved locally across disconnects.",
                    "Tap the Share icon in the top bar anytime to export JSON data & wire logs."
                ),
                icon = Icons.Rounded.DirectionsCar,
                accent = VioletGlow
            )
        )
    }

    var currentIdx by remember { mutableIntStateOf(0) }
    val step = steps[currentIdx]
    val isLast = currentIdx == steps.lastIndex

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 28.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0A101E),
            border = BorderStroke(1.dp, step.accent.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill("SETUP GUIDE • ${currentIdx + 1}/${steps.size}", step.accent)
                    Text(
                        "Skip",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSkip() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(step.accent.copy(alpha = 0.14f))
                        .border(1.dp, step.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(step.icon, contentDescription = null, tint = step.accent, modifier = Modifier.size(28.dp))
                }

                Spacer(Modifier.height(14.dp))

                Text(step.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(step.subtitle, fontSize = 13.sp, color = step.accent)

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CockpitSurface,
                    border = BorderStroke(0.8.dp, CockpitBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        step.bullets.forEach { bullet ->
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(step.accent)
                                )
                                Text(bullet, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Step progress indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == currentIdx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) step.accent else CockpitBorder)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (currentIdx > 0) {
                        OutlinedButton(
                            onClick = { currentIdx-- },
                            modifier = Modifier.weight(0.9f),
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            Text("Back", color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = {
                            if (isLast) onFinish() else currentIdx++
                        },
                        modifier = Modifier.weight(1.3f),
                        colors = ButtonDefaults.buttonColors(containerColor = step.accent)
                    ) {
                        Text(
                            if (isLast) "Start Using App" else "Next Step",
                            color = CockpitBg,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
