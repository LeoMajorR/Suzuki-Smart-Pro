package com.smartplay.pronext.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartplay.pronext.SmartPlayViewModel
import com.smartplay.pronext.bluetooth.ConnectionState
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.EQ_BAND_LABELS
import com.smartplay.pronext.data.HistoryEntry
import com.smartplay.pronext.data.SavedSyncProfile
import com.smartplay.pronext.data.activeDoorLocations
import com.smartplay.pronext.data.hasSeatbeltAlert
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
import com.smartplay.pronext.ui.theme.VioletGlow
import kotlin.math.roundToInt

/**
 * Draws glowing door-open, hood/boot, and seatbelt reminder badges on top of the
 * overhead vehicle chassis view whenever reported by head-unit alerts.
 */
@Composable
internal fun BoxScope.DoorSeatbeltChassisOverlays(snapshot: CarSnapshot) {
    val openDoors = remember(snapshot.alerts) { snapshot.activeDoorLocations() }
    val seatbelt = remember(snapshot.alerts) { snapshot.hasSeatbeltAlert() }

    if (openDoors.contains("HOOD")) {
        ChassisOverlayBadge("HOOD", RoseAlert, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
    }
    if (openDoors.contains("BOOT")) {
        ChassisOverlayBadge("BOOT", RoseAlert, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
    }
    if (openDoors.contains("FL")) {
        ChassisOverlayBadge("DOOR FL", RoseAlert, Modifier.align(Alignment.CenterStart).padding(start = 10.dp, bottom = 36.dp))
    }
    if (openDoors.contains("FR")) {
        ChassisOverlayBadge("DOOR FR", RoseAlert, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp, bottom = 36.dp))
    }
    if (openDoors.contains("RL")) {
        ChassisOverlayBadge("DOOR RL", RoseAlert, Modifier.align(Alignment.CenterStart).padding(start = 10.dp, top = 36.dp))
    }
    if (openDoors.contains("RR")) {
        ChassisOverlayBadge("DOOR RR", RoseAlert, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp, top = 36.dp))
    }
    if (openDoors.contains("DOOR")) {
        ChassisOverlayBadge("DOOR OPEN", RoseAlert, Modifier.align(Alignment.TopCenter).padding(top = 8.dp))
    }
    if (seatbelt) {
        ChassisOverlayBadge("SEATBELT", SportAmber, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
    }
}

@Composable
private fun ChassisOverlayBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xE6140A0D),
        border = BorderStroke(1.dp, color)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Text(text, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

/**
 * Hybrid / EV Energy Flow Visualizer for Smart Hybrid / Strong Hybrid Maruti models
 * driven by `vehicleinfo.startUpdatingEnergyFlow`.
 */
@Composable
internal fun EnergyFlowCard(snapshot: CarSnapshot) {
    val flow = snapshot.energyFlow
    GlassCard {
        SectionTitle(
            title = "Hybrid Energy Flow",
            subtitle = if (flow.available) flow.hybridMode else "Awaiting stream"
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF080F1B))
                .border(0.8.dp, CockpitBorder, RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val engineCenter = Offset(w * 0.16f, h * 0.30f)
                val motorCenter = Offset(w * 0.50f, h * 0.30f)
                val batteryCenter = Offset(w * 0.16f, h * 0.78f)
                val wheelsCenter = Offset(w * 0.84f, h * 0.54f)

                val inactive = CockpitBorder.copy(alpha = 0.7f)
                val stroke = 5.dp.toPx()

                // Connectors
                drawLine(if (flow.engineToBattery) SportAmber else inactive, engineCenter, batteryCenter, stroke, StrokeCap.Round)
                drawLine(if (flow.engineToWheels) SportAmber else inactive, engineCenter, wheelsCenter, stroke, StrokeCap.Round)
                drawLine(if (flow.batteryToMotor) CyanAccent else inactive, batteryCenter, motorCenter, stroke, StrokeCap.Round)
                drawLine(if (flow.motorToWheels) EmeraldOk else inactive, motorCenter, wheelsCenter, stroke, StrokeCap.Round)
                drawLine(if (flow.regenToBattery) VioletGlow else inactive, wheelsCenter, batteryCenter, stroke, StrokeCap.Round)

                // Nodes
                listOf(
                    engineCenter to (if (flow.engineToWheels || flow.engineToBattery) SportAmber else CockpitSurfaceAlt),
                    motorCenter to (if (flow.motorToWheels || flow.batteryToMotor) CyanAccent else CockpitSurfaceAlt),
                    batteryCenter to (if (flow.regenToBattery || flow.engineToBattery || flow.batteryToMotor) EmeraldOk else CockpitSurfaceAlt),
                    wheelsCenter to (if (flow.engineToWheels || flow.motorToWheels) TextPrimary else CockpitSurfaceAlt)
                ).forEach { (pt, color) ->
                    drawCircle(Color(0xFF0D1729), radius = 16.dp.toPx(), center = pt)
                    drawCircle(color, radius = 16.dp.toPx(), center = pt, style = Stroke(width = 2.5.dp.toPx()))
                }
            }
            Text("ENG", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SportAmber, modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 2.dp))
            Text("MTR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = CyanAccent, modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp))
            Text(
                if (flow.batteryLevel >= 0) "BAT ${flow.batteryLevel}%" else "BAT",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = EmeraldOk,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 0.dp)
            )
            Text("WHEELS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp, top = 46.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (flow.available) {
                val activePaths = buildList {
                    if (flow.engineToWheels) add("Engine->Wheels")
                    if (flow.engineToBattery) add("Charge")
                    if (flow.batteryToMotor) add("EV Assist")
                    if (flow.motorToWheels) add("Motor->Wheels")
                    if (flow.regenToBattery) add("Regen")
                }.joinToString(" • ").ifBlank { "Idle" }
                "Active flow: $activePaths"
            } else {
                "Auto-activates on Smart Hybrid / Strong Hybrid head units (e.g. Grand Vitara, Fronx Turbo, XL6, Ertiga, Brezza)."
            },
            fontSize = 11.sp,
            color = TextMuted
        )
    }
}

/**
 * Trip & Refuel History Charts + CSV Export card.
 */
@Composable
internal fun TripHistoryChartsCard(
    snapshot: CarSnapshot,
    onShareCsv: () -> Unit
) {
    var selectedSeries by remember { mutableIntStateOf(0) }
    val series = listOf("Trip Eff.", "Refuel", "Eco", "Avg Spd")
    val entries: List<HistoryEntry> = when (selectedSeries) {
        0 -> snapshot.history.efficiencyPerTrip
        1 -> snapshot.history.efficiencyPerRefuel
        2 -> snapshot.history.ecoScorePerTrip
        else -> snapshot.history.avgSpeedHistory
    }
    val barColor = when (selectedSeries) {
        0 -> CyanAccent
        1 -> EmeraldOk
        2 -> SportAmber
        else -> VioletGlow
    }

    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle(
                title = "Trip & Refuel History",
                subtitle = "${entries.size} records"
            )
            OutlinedButton(
                onClick = onShareCsv,
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.Download, null, Modifier.size(14.dp), tint = CyanAccent)
                Spacer(Modifier.width(4.dp))
                Text("CSV", fontSize = 11.sp, color = CyanAccent)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            series.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedSeries == idx,
                    onClick = { selectedSeries = idx },
                    label = { Text(label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = barColor.copy(alpha = 0.2f),
                        selectedLabelColor = barColor
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CockpitSurfaceAlt.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No ${series[selectedSeries]} history synced yet.\nConnect to your car to download & export trips.",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
        } else {
            val maxVal = (entries.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(1.0)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF080F1B))
                    .padding(horizontal = 10.dp, vertical = 12.dp)
            ) {
                val count = entries.size.coerceAtMost(12)
                val slice = entries.takeLast(count)
                val slotW = size.width / count.toFloat()
                val barW = (slotW * 0.58f).coerceAtLeast(6.dp.toPx())
                slice.forEachIndexed { idx, item ->
                    val frac = (item.value / maxVal).toFloat().coerceIn(0.05f, 1f)
                    val barH = size.height * frac
                    val left = idx * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(left, size.height - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val latest = entries.last()
            val avg = entries.map { it.value }.average()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Latest: ${"%.1f".format(latest.value)} ${latest.unit}", fontSize = 11.sp, color = barColor, fontWeight = FontWeight.SemiBold)
                Text("Avg: ${"%.1f".format(avg)} ${latest.unit}", fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}

/**
 * 13-Band Custom EQ, Interactive 2D Balance/Fader Pad, and Pro DSP controls.
 */
@Composable
internal fun ProDspEqCard(
    snapshot: CarSnapshot,
    audioEditable: Boolean,
    vm: SmartPlayViewModel
) {
    val bands = snapshot.proDsp.customEqBands.let { if (it.size >= 13) it else List(13) { i -> it.getOrElse(i) { 0 } } }
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Pro DSP & 13-Band EQ", if (audioEditable) "Editable" else "View-Only")
            if (audioEditable) {
                OutlinedButton(
                    onClick = { vm.resetCustomEq() },
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Text("Reset EQ", fontSize = 10.sp)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("2D Cabin Balance / Fader Pad (Bal ${snapshot.audio.balance}, Fad ${snapshot.audio.fader})", fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF080F1B))
                .border(0.8.dp, CockpitBorder, RoundedCornerShape(16.dp))
                .pointerInput(audioEditable) {
                    if (!audioEditable) return@pointerInput
                    detectTapGestures { offset ->
                        val b = (((offset.x / size.width) * 20f) - 10f).roundToInt().coerceIn(-10, 10)
                        val f = (10f - ((offset.y / size.height) * 20f)).roundToInt().coerceIn(-10, 10)
                        vm.setBalanceFader(b, f)
                    }
                }
                .pointerInput(audioEditable) {
                    if (!audioEditable) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        val b = (((change.position.x / size.width) * 20f) - 10f).roundToInt().coerceIn(-10, 10)
                        val f = (10f - ((change.position.y / size.height) * 20f)).roundToInt().coerceIn(-10, 10)
                        vm.setBalanceFader(b, f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(CockpitBorder, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.dp.toPx())
                drawLine(CockpitBorder, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.dp.toPx())
                val px = ((snapshot.audio.balance + 10) / 20f) * size.width
                val py = ((10 - snapshot.audio.fader) / 20f) * size.height
                drawCircle(CyanAccent.copy(alpha = 0.25f), 18.dp.toPx(), Offset(px, py))
                drawCircle(CyanAccent, 7.dp.toPx(), Offset(px, py))
            }
            Text("FRONT", fontSize = 9.sp, color = TextMuted, modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp))
            Text("REAR", fontSize = 9.sp, color = TextMuted, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
            Text("L", fontSize = 9.sp, color = TextMuted, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp))
            Text("R", fontSize = 9.sp, color = TextMuted, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
        }

        Spacer(Modifier.height(12.dp))
        Text("13-Band Graphic EQ (-10 to +10)", fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EQ_BAND_LABELS.forEachIndexed { idx, freq ->
                val v = bands[idx]
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
                    Text(if (v > 0) "+$v" else "$v", fontSize = 10.sp, color = if (v == 0) TextMuted else CyanAccent, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    if (audioEditable) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CockpitSurfaceAlt,
                                modifier = Modifier.size(30.dp, 24.dp).clickable { vm.setCustomEqBand(idx, (v + 1).coerceAtMost(10)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text("+", color = CyanAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CockpitSurfaceAlt,
                                modifier = Modifier.size(30.dp, 24.dp).clickable { vm.setCustomEqBand(idx, (v - 1).coerceAtLeast(-10)) }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text("-", color = SportAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(CockpitSurfaceAlt),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            val fill = ((v + 10) / 20f).coerceIn(0.05f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height((46f * fill).dp)
                                    .background(CyanAccent)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(freq, fontSize = 9.sp, color = TextMuted)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = CockpitBorder.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))
        val dsp = snapshot.proDsp
        val toggles = listOf(
            Triple("SurroundSense", "surroundSense", dsp.surroundSense),
            Triple("BassExciter", "bassExciter", dsp.bassExciter),
            Triple("AGC Auto Level", "agc", dsp.agc),
            Triple("SoundRestorer", "soundRestorer", dsp.soundRestorer),
            Triple("Ambience", "ambience", dsp.ambience),
            Triple("Volume Smoother", "volumeSmoother", dsp.volumeSmoother)
        )
        toggles.forEach { (label, key, checked) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontSize = 12.sp, color = TextPrimary)
                Switch(
                    checked = checked,
                    enabled = audioEditable,
                    onCheckedChange = { vm.setDspToggle(key, it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = CyanAccent)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Sound Focus: ${dsp.focusMode}", fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Driver", "Front", "All").forEach { mode ->
                FilterChip(
                    selected = dsp.focusMode.equals(mode, ignoreCase = true),
                    enabled = audioEditable,
                    onClick = { vm.setDspFocus(mode) },
                    label = { Text(mode, fontSize = 11.sp) }
                )
            }
        }
    }
}

/**
 * Tuner Auto-Store scanner, station list, and USB Folder Browser card.
 */
@Composable
internal fun TunerStationsAndUsbCard(
    snapshot: CarSnapshot,
    canControl: Boolean,
    vm: SmartPlayViewModel
) {
    GlassCard {
        SectionTitle("Station Scanner & Presets", if (snapshot.tuner.isAutoStoring) "Scanning..." else "${snapshot.tuner.stationList.size} stations")
        if (canControl) {
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        vm.sendTunerAction(if (snapshot.tuner.isAutoStoring) "cancelAutoStore" else "startAutoStore")
                    },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
                ) {
                    Text(if (snapshot.tuner.isAutoStoring) "Stop Scan" else "Auto Store", fontSize = 11.sp, color = CyanAccent)
                }
                OutlinedButton(
                    onClick = { vm.sendTunerAction("requestStationList") },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, CockpitBorder)
                ) {
                    Text("Refresh List", fontSize = 11.sp)
                }
            }
        }
        if (snapshot.tuner.stationList.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.tuner.stationList.take(12).forEach { station ->
                    FilterChip(
                        selected = false,
                        enabled = canControl,
                        onClick = { vm.sendTunerAction("selectStationByStationList") },
                        label = { Text(station, fontSize = 11.sp) }
                    )
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text("No station list cached yet. Refresh while tuned to FM/AM.", fontSize = 11.sp, color = TextMuted)
        }
    }

    GlassCard {
        SectionTitle(
            title = "USB Folder Browser",
            subtitle = snapshot.media.browsePath.ifBlank { "Root" }
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { vm.sendMediaBrowse("requestPreviousDirectory") },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Text("Up Folder", fontSize = 11.sp)
            }
            OutlinedButton(
                onClick = { vm.sendMediaBrowse("requestListPath") },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Rounded.FolderOpen, null, Modifier.size(14.dp), tint = CyanAccent)
                Spacer(Modifier.width(4.dp))
                Text("Browse USB", fontSize = 11.sp, color = CyanAccent)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (snapshot.media.browseItems.isEmpty()) {
            Text("Insert a USB drive in the head unit and tap Browse USB.", fontSize = 11.sp, color = TextMuted)
        } else {
            snapshot.media.browseItems.take(8).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = canControl) { vm.sendMediaBrowse("requestSubfolder", item) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = SportAmber, modifier = Modifier.size(16.dp))
                    Text(item, fontSize = 12.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Speed Limit Alert, Warning Toggles, HU Display Standby, and Raw CAN Signal Monitor.
 */
@Composable
internal fun SpeedLimitAlertsAndCanCard(
    snapshot: CarSnapshot,
    profile: SavedSyncProfile,
    connection: ConnectionStatus,
    vm: SmartPlayViewModel
) {
    val editable = !profile.viewOnlyMode
    val vs = snapshot.vehicleSettings
    var canIdInput by remember { mutableStateOf("0x3B1") }

    GlassCard {
        SectionTitle("Speed Limit, Alerts & Display", if (editable) "Editable" else "View-Only")
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Head Unit Display ON", fontSize = 12.sp, color = TextPrimary)
            Switch(
                checked = vs.displayOn,
                enabled = editable,
                onCheckedChange = { vm.setDisplayOn(it) },
                colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = CyanAccent)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Speed Limit Alert (${vs.speedLimitValue} km/h)", fontSize = 12.sp, color = TextPrimary)
            Switch(
                checked = vs.speedLimitEnabled,
                enabled = editable,
                onCheckedChange = { vm.setSpeedLimitAlert(enabled = it) },
                colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = SportAmber)
            )
        }
        if (editable) {
            Slider(
                value = vs.speedLimitValue.toFloat().coerceIn(30f, 160f),
                onValueChange = { vm.setSpeedLimitAlert(value = it.roundToInt()) },
                valueRange = 30f..160f,
                colors = SliderDefaults.colors(thumbColor = SportAmber, activeTrackColor = SportAmber)
            )
        }
        HorizontalDivider(color = CockpitBorder.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 6.dp))
        listOf(
            Triple("Low Fuel Warning", "lowfuel", vs.lowFuelAlert),
            Triple("Low CNG Warning", "lowcng", vs.lowCngAlert),
            Triple("Door Ajar Alert", "doorajar", vs.doorAjarAlert),
            Triple("TPMS Warning", "tpms", vs.tpmsAlert),
            Triple("Freeze Road Alert", "freezeroad", vs.freezeRoadAlert),
            Triple("Voice Alert Prompts", "alertvoiceprompts", vs.alertVoicePrompts)
        ).forEach { (label, key, checked) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontSize = 12.sp, color = TextPrimary)
                Switch(
                    checked = checked,
                    enabled = editable,
                    onCheckedChange = { vm.setAlertSetting(key, it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = CockpitBg, checkedTrackColor = CyanAccent)
                )
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Sensors, null, tint = VioletGlow, modifier = Modifier.size(18.dp))
            Text("Raw CAN Signal Monitor", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = canIdInput,
            onValueChange = { canIdInput = it },
            label = { Text("CAN ID (hex)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.subscribeCanSignal(canIdInput) },
                enabled = connection.state == ConnectionState.CONNECTED,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = VioletGlow)
            ) {
                Text("Subscribe", fontSize = 11.sp, color = Color.White)
            }
            OutlinedButton(
                onClick = { vm.unsubscribeCanSignal(canIdInput) },
                enabled = connection.state == ConnectionState.CONNECTED,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Text("Unsubscribe", fontSize = 11.sp)
            }
        }
        if (snapshot.canSamples.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            snapshot.canSamples.take(5).forEach { s ->
                Text(
                    "${s.canId} [b${s.startByte}:${s.startBit}] = ${s.data}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
internal fun AndroidAutoAndWidgetInfoCard() {
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.DirectionsCar, null, tint = EmeraldOk, modifier = Modifier.size(18.dp))
            Text("Android Auto & Home Widget", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "• Android Auto: Supports live Range, Efficiency, Eco Score, TPMS/No TPMS, Alerts, Trip History & Audio/Cabin via Car App Library. For sideloaded APKs, open phone Settings → Android Auto → tap Version 10x → Developer settings → enable \"Unknown sources\".",
            fontSize = 11.sp,
            color = TextMuted
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Widgets, null, tint = CyanAccent, modifier = Modifier.size(14.dp))
            Text(
                "Home Screen Widget: Long-press your home screen → Widgets → SmartPlay Pro Next for parked Range, Avg Eff., Eco Score & sync status.",
                fontSize = 11.sp,
                color = TextMuted
            )
        }
    }
}
