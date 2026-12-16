package com.smartplay.pronext.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartplay.pronext.SmartPlayViewModel
import com.smartplay.pronext.bluetooth.ConnectionState
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.SavedSyncProfile
import com.smartplay.pronext.protocol.WireLogEntry
import com.smartplay.pronext.ui.theme.CockpitBg
import com.smartplay.pronext.ui.theme.CockpitBorder
import com.smartplay.pronext.ui.theme.CockpitSurface
import com.smartplay.pronext.ui.theme.CockpitSurfaceAlt
import com.smartplay.pronext.ui.theme.CyanAccent
import com.smartplay.pronext.ui.theme.EmeraldOk
import com.smartplay.pronext.ui.theme.RoseAlert
import com.smartplay.pronext.ui.theme.SportAmber
import com.smartplay.pronext.ui.theme.TextMuted
import com.smartplay.pronext.ui.theme.TextPrimary
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavTab(val label: String, val icon: ImageVector) {
    COCKPIT("Cockpit", Icons.Rounded.DirectionsCar),
    MEDIA("Media", Icons.Rounded.Radio),
    CABIN("Audio & Cabin", Icons.Rounded.GraphicEq),
    SYNC("Sync & Logs", Icons.Rounded.Sync)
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

    Scaffold(
        containerColor = CockpitBg,
        bottomBar = {
            NavigationBar(
                containerColor = CockpitSurface,
                tonalElevation = 0.dp
            ) {
                NavTab.entries.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) },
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
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            HeaderStatusBanner(
                connection = connection,
                snapshot = snapshot,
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
                onSyncNow = { viewModel.syncNow() }
            )

            when (NavTab.entries[selectedTab]) {
                NavTab.COCKPIT -> CockpitTab(snapshot, viewModel)
                NavTab.MEDIA -> MediaTunerTab(snapshot, viewModel)
                NavTab.CABIN -> AudioCabinTab(snapshot, viewModel)
                NavTab.SYNC -> SyncAndLogsTab(connection, snapshot, profile, logs, viewModel)
            }
        }
    }
}

@Composable
private fun HeaderStatusBanner(
    connection: ConnectionStatus,
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onStartStop: () -> Unit,
    onSyncNow: () -> Unit
) {
    val badgeColor by animateColorAsState(
        targetValue = when (connection.state) {
            ConnectionState.CONNECTED -> EmeraldOk
            ConnectionState.LISTENING -> CyanAccent
            ConnectionState.ERROR -> RoseAlert
            ConnectionState.STOPPED -> TextMuted
        },
        label = "statusColor"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(20.dp),
        color = CockpitSurface,
        border = BorderStroke(1.dp, CockpitBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (connection.state == ConnectionState.CONNECTED) {
                            Icons.Rounded.BluetoothConnected
                        } else {
                            Icons.Rounded.Bluetooth
                        },
                        contentDescription = null,
                        tint = badgeColor
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SmartPlay Pro Next",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = connection.message,
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeColor,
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
                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !connection.isSyncing,
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (connection.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanAccent
                                )
                            } else {
                                Icon(Icons.Rounded.Sync, null, Modifier.size(15.dp), tint = CyanAccent)
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("Sync", fontSize = 12.sp, color = CyanAccent)
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    IconButton(
                        onClick = onStartStop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CockpitSurfaceAlt)
                    ) {
                        Icon(
                            Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Toggle Service",
                            tint = if (connection.state == ConnectionState.STOPPED) TextMuted else EmeraldOk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val syncLabel = if (snapshot.lastSyncedAtMs > 0L) {
                    "Last car sync: ${formatTimestamp(snapshot.lastSyncedAtMs)}"
                } else {
                    "No cached car snapshot yet"
                }
                Text(syncLabel, fontSize = 11.sp, color = TextMuted)

                if (profile.hasPendingLocalEdits) {
                    Text(
                        "Local edits ready to push",
                        fontSize = 11.sp,
                        color = SportAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CockpitTab(snapshot: CarSnapshot, vm: SmartPlayViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Telemetry Metrics
        GlassCard {
            SectionTitle("Vehicle Telemetry", snapshot.pairedDeviceName.ifBlank { "Offline Cache" })
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Range",
                    value = snapshot.telemetry.drivingRange,
                    unit = snapshot.telemetry.drivingRangeUnit,
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Avg Mileage",
                    value = snapshot.telemetry.avgEfficiency,
                    unit = snapshot.telemetry.efficiencyUnit,
                    accent = EmeraldOk,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Eco Score",
                    value = snapshot.telemetry.ecoScore,
                    unit = "pts",
                    accent = SportAmber,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Instant Eff.",
                    value = snapshot.telemetry.instantEfficiency,
                    unit = snapshot.telemetry.efficiencyUnit,
                    accent = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Avg Speed",
                    value = snapshot.telemetry.averageSpeed,
                    unit = "km/h",
                    accent = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Trip",
                    value = snapshot.telemetry.tripMileage,
                    unit = snapshot.telemetry.drivingTime,
                    accent = TextMuted,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Volume & Source Control
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                SectionTitle("Master Audio", "Vol ${snapshot.audio.volume}", modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.toggleMute(!snapshot.audio.muted) }) {
                    Icon(
                        imageVector = if (snapshot.audio.muted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = "Mute",
                        tint = if (snapshot.audio.muted) RoseAlert else CyanAccent
                    )
                }
            }
            Slider(
                value = snapshot.audio.volume.toFloat(),
                onValueChange = { vm.setVolume(it.toInt()) },
                valueRange = 0f..snapshot.audio.maxVolume.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = CyanAccent,
                    activeTrackColor = CyanAccent,
                    inactiveTrackColor = CockpitBorder
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.audio.availableSources.forEach { src ->
                    val selected = snapshot.audio.currentSource.equals(src, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { vm.changeSource(src) },
                        label = { Text(src.uppercase(), fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                            selectedLabelColor = CyanAccent
                        )
                    )
                }
            }
        }

        // 4-Wheel TPMS Card
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TireRepair, null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                SectionTitle("TPMS Tire Pressures", snapshot.telemetry.tpms.unit)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Front Left", snapshot.telemetry.tpms.frontLeft, snapshot.telemetry.tpms.unit, CyanAccent, Modifier.weight(1f))
                MetricTile("Front Right", snapshot.telemetry.tpms.frontRight, snapshot.telemetry.tpms.unit, CyanAccent, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Rear Left", snapshot.telemetry.tpms.rearLeft, snapshot.telemetry.tpms.unit, CyanAccent, Modifier.weight(1f))
                MetricTile("Rear Right", snapshot.telemetry.tpms.rearRight, snapshot.telemetry.tpms.unit, CyanAccent, Modifier.weight(1f))
            }
        }

        // Climate / AC Control Card
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AcUnit, null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                SectionTitle("Climate & AC", "${snapshot.climate.temperature} • Fan ${snapshot.climate.fanSpeed}")
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionPill("A/C", snapshot.climate.acSwitch, Modifier.weight(1f)) { vm.sendClimateAction("requestAC") }
                ActionPill("AUTO", snapshot.climate.autoMode, Modifier.weight(1f)) { vm.sendClimateAction("requestAutoAC") }
                ActionPill("OFF", !snapshot.climate.acSwitch && !snapshot.climate.autoMode, Modifier.weight(1f)) { vm.sendClimateAction("requestAcOFF") }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StepperCard("Temp", snapshot.climate.temperature, Modifier.weight(1f),
                    onMinus = { vm.sendClimateAction("changeTempratureMinus") },
                    onPlus = { vm.sendClimateAction("changeTempraturePlus") }
                )
                StepperCard("Fan", "${snapshot.climate.fanSpeed}", Modifier.weight(1f),
                    onMinus = { vm.sendClimateAction("changeFanSpeedMinus") },
                    onPlus = { vm.sendClimateAction("changeFanSpeedPlus") }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MediaTunerTab(snapshot: CarSnapshot, vm: SmartPlayViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard {
            SectionTitle("Now Playing", snapshot.audio.currentSource.uppercase())
            Spacer(Modifier.height(10.dp))
            Text(
                text = snapshot.media.title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOf(snapshot.media.artist, snapshot.media.album).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
            Spacer(Modifier.height(12.dp))
            val progress = if (snapshot.media.durationSec > 0) {
                (snapshot.media.positionSec.toFloat() / snapshot.media.durationSec.toFloat()).coerceIn(0f, 1f)
            } else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = CyanAccent,
                trackColor = CockpitBorder
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration(snapshot.media.positionSec), fontSize = 11.sp, color = TextMuted)
                Text(formatDuration(snapshot.media.durationSec), fontSize = 11.sp, color = TextMuted)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.sendMediaAction("nextShuffleMode") }) {
                    Icon(Icons.Rounded.Shuffle, "Shuffle", tint = TextMuted)
                }
                IconButton(onClick = { vm.sendMediaAction("previous") }) {
                    Icon(Icons.Rounded.SkipPrevious, "Previous", tint = TextPrimary, modifier = Modifier.size(32.dp))
                }
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CyanAccent, Color(0xFF0284C7))))
                        .clickable {
                            vm.sendMediaAction(if (snapshot.media.isPlaying) "pause" else "play")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = CockpitBg,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(onClick = { vm.sendMediaAction("next") }) {
                    Icon(Icons.Rounded.SkipNext, "Next", tint = TextPrimary, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = { vm.sendMediaAction("nextRepeatMode") }) {
                    Icon(Icons.Rounded.Repeat, "Repeat", tint = TextMuted)
                }
            }
        }

        GlassCard {
            SectionTitle("FM / AM Tuner", snapshot.tuner.unit)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "${snapshot.tuner.frequency} ${snapshot.tuner.unit}",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = CyanAccent
            )
            if (snapshot.tuner.stationText.isNotBlank()) {
                Text(snapshot.tuner.stationText, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.sendTunerAction("seekDown") },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Icon(Icons.Rounded.FastRewind, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Seek -")
                }
                OutlinedButton(
                    onClick = { vm.sendTunerAction("frequencyDown") },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Text("Step -")
                }
                OutlinedButton(
                    onClick = { vm.sendTunerAction("frequencyUp") },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Text("Step +")
                }
                OutlinedButton(
                    onClick = { vm.sendTunerAction("seekUp") },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Text("Seek +")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.FastForward, null, modifier = Modifier.size(16.dp))
                }
            }
            if (snapshot.tuner.presets.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.tuner.presets.forEachIndexed { idx, freq ->
                        FilterChip(
                            selected = snapshot.tuner.preset == idx,
                            onClick = {
                                vm.sendTunerAction(
                                    "selectStationByPreset",
                                    buildJsonObject { put("preset", idx + 1) }
                                )
                            },
                            label = { Text("P${idx + 1} $freq", fontSize = 12.sp) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AudioCabinTab(snapshot: CarSnapshot, vm: SmartPlayViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Equalizer, null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                SectionTitle("Equalizer & Tone", snapshot.audio.eqPreset)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.audio.availableEqPresets.forEach { preset ->
                    FilterChip(
                        selected = snapshot.audio.eqPreset.equals(preset, ignoreCase = true),
                        onClick = { vm.selectEqPreset(preset) },
                        label = { Text(preset, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                            selectedLabelColor = CyanAccent
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            ToneSliderRow("Bass", snapshot.audio.bass) { vm.setTone("bass", it) }
            ToneSliderRow("Mid", snapshot.audio.mid) { vm.setTone("mid", it) }
            ToneSliderRow("Treble", snapshot.audio.treble) { vm.setTone("treble", it) }
        }

        GlassCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = SportAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    SectionTitle("Ambient Lighting", "${snapshot.ambientLight.brightness}%")
                }
                Switch(
                    checked = snapshot.ambientLight.enabled,
                    onCheckedChange = { vm.setAmbientStatus(it) }
                )
            }
            Slider(
                value = snapshot.ambientLight.brightness.toFloat(),
                onValueChange = { vm.setAmbientBrightness(it.toInt()) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = SportAmber,
                    activeTrackColor = SportAmber,
                    inactiveTrackColor = CockpitBorder
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val swatches = listOf("#00D2FF", "#FF6B35", "#22C55E", "#A855F7", "#F43F5E", "#FFFFFF")
                swatches.forEach { hex ->
                    val swatchColor = Color(android.graphics.Color.parseColor(hex))
                    val selected = snapshot.ambientLight.color.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else CockpitBorder,
                                shape = CircleShape
                            )
                            .clickable { vm.setAmbientColor(hex) }
                    )
                }
            }
        }

        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                SectionTitle(
                    "Wireless Charger & Alerts",
                    if (snapshot.telemetry.wirelessChargingActive) "Charging" else snapshot.telemetry.wirelessChargingStatus
                )
            }
            Spacer(Modifier.height(8.dp))
            if (snapshot.alerts.isEmpty()) {
                Text("No active vehicle warnings.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            } else {
                snapshot.alerts.forEach { alert ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            null,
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
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SyncAndLogsTab(
    connection: ConnectionStatus,
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    logs: List<WireLogEntry>,
    vm: SmartPlayViewModel
) {
    var customMethod by remember { mutableStateOf("common.requestVolume") }
    var customParams by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            GlassCard {
                SectionTitle("Local Storage & Car Sync", "DataStore Persistence")
                Spacer(Modifier.height(8.dp))
                SyncSwitchRow(
                    title = "Auto-pull car telemetry on connect",
                    checked = profile.autoSyncOnConnect,
                    onCheckedChange = { vm.updateSyncToggles(autoSync = it) }
                )
                SyncSwitchRow(
                    title = "Stream live efficiency / range / speed",
                    checked = profile.autoStartTelemetryStream,
                    onCheckedChange = { vm.updateSyncToggles(autoTelemetry = it) }
                )
                SyncSwitchRow(
                    title = "Auto-push saved audio/ambient profile on connect",
                    checked = profile.autoPushSavedAudioOnConnect,
                    onCheckedChange = { vm.updateSyncToggles(autoPush = it) }
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Saved Profile: Vol ${profile.preferredVolume}, Src ${profile.preferredSource.uppercase()}, " +
                        "EQ ${profile.preferredEqPreset} (${profile.preferredBass}/${profile.preferredMid}/${profile.preferredTreble}), " +
                        "Ambient ${if (profile.preferredAmbientEnabled) "${profile.preferredAmbientBrightness}%" else "Off"}",
                    fontSize = 12.sp,
                    color = TextMuted
                )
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
                        enabled = connection.state == ConnectionState.CONNECTED,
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
                        Text("Snapshot Car -> Profile", fontSize = 11.sp)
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

        item {
            GlassCard {
                SectionTitle("JSON-RPC Wire Inspector", "0xDECAFFCE • SPP")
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
                Button(
                    onClick = { vm.sendCustomRpc(customMethod, customParams) },
                    enabled = connection.state == ConnectionState.CONNECTED,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Framed Packet")
                }
            }
        }

        items(logs) { log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CockpitSurface,
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "[${log.direction}] ${log.summary}",
                            fontSize = 12.sp,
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
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CockpitSurface),
        border = BorderStroke(1.dp, CockpitBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = CyanAccent)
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
        color = CockpitSurfaceAlt
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, fontSize = 11.sp, color = TextMuted, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(unit, fontSize = 10.sp, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ActionPill(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (active) CyanAccent.copy(alpha = 0.2f) else CockpitSurfaceAlt,
        border = BorderStroke(1.dp, if (active) CyanAccent else CockpitBorder)
    ) {
        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) CyanAccent else TextPrimary
            )
        }
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = CockpitSurfaceAlt
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Remove, "Decrease", tint = CyanAccent)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, fontSize = 10.sp, color = TextMuted)
                Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
            IconButton(onClick = onPlus, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Add, "Increase", tint = SportAmber)
            }
        }
    }
}

@Composable
private fun ToneSliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, color = TextMuted, modifier = Modifier.width(52.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = -10f..10f,
            steps = 19,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = CyanAccent,
                activeTrackColor = CyanAccent,
                inactiveTrackColor = CockpitBorder
            )
        )
        Text(
            if (value > 0) "+$value" else "$value",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun SyncSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatDuration(sec: Int): String {
    if (sec <= 0) return "0:00"
    val m = sec / 60
    val s = sec % 60
    return "%d:%02d".format(m, s)
}

private fun formatTimestamp(ms: Long): String {
    if (ms <= 0L) return "--"
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    return fmt.format(Date(ms))
}
