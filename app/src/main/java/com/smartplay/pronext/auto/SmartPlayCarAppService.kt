package com.smartplay.pronext.auto

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.smartplay.pronext.SmartPlayApp
import com.smartplay.pronext.bluetooth.ConnectionState
import com.smartplay.pronext.data.MarutiCatalog
import com.smartplay.pronext.data.TelemetryJsonParser
import com.smartplay.pronext.data.activeDoorLocations
import com.smartplay.pronext.data.hasSeatbeltAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Android Auto Car App Library service (`androidx.car.app.category.IOT`).
 * Shows live & cached Maruti SmartPlay Pro telemetry, TPMS / "No TPMS" status,
 * active alerts, trip history, and View-Only-guarded audio/cabin info on the car display.
 */
class SmartPlayCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = SmartPlayAutoSession()
}

class SmartPlayAutoSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return SmartPlayAutoDashboardScreen(carContext)
    }
}

private abstract class ObservingAutoScreen(carContext: CarContext) : Screen(carContext) {
    protected val app: SmartPlayApp
        get() = carContext.applicationContext as SmartPlayApp

    private var observeScope: CoroutineScope? = null
    private var observeJob: Job? = null

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                startObserving()
            }

            override fun onStop(owner: LifecycleOwner) {
                stopObserving()
            }
        })
    }

    private fun startObserving() {
        stopObserving()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        observeScope = scope
        observeJob = scope.launch {
            combine(
                app.smartPlayManager.connectionStatus,
                app.repository.snapshot,
                app.repository.profile
            ) { _, _, _ -> Unit }
                .collect { invalidate() }
        }
    }

    private fun stopObserving() {
        observeJob?.cancel()
        observeJob = null
        observeScope?.cancel()
        observeScope = null
    }
}

private class SmartPlayAutoDashboardScreen(carContext: CarContext) : ObservingAutoScreen(carContext) {
    override fun onGetTemplate(): Template {
        val snap = app.repository.snapshot.value
        val profile = app.repository.profile.value
        val conn = app.smartPlayManager.connectionStatus.value
        val selection = MarutiCatalog.resolve(snap, profile)
        val title = profile.carDisplayName.ifBlank { selection.displayTitle }

        val connLabel = when (conn.state) {
            ConnectionState.CONNECTED -> "Connected"
            ConnectionState.LISTENING -> "Listening (SPP)"
            ConnectionState.ERROR -> "Bluetooth Off"
            ConnectionState.STOPPED -> "Idle"
        }

        val t = snap.telemetry
        val syncStamp = if (snap.lastSyncedAtMs > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snap.lastSyncedAtMs))
        } else {
            "--:--"
        }

        val activeAlertCount = snap.alerts.count { it.active }
        val openDoors = snap.activeDoorLocations()

        val listBuilder = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle("Range: ${t.drivingRange} ${t.drivingRangeUnit} • Avg: ${t.avgEfficiency} ${t.efficiencyUnit}")
                    .addText("Eco Score: ${t.ecoScore} • Speed: ${t.averageSpeed} km/h • Trip: ${t.tripMileage}")
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Status: $connLabel • Sync $syncStamp")
                    .addText("Drive Time: ${t.drivingTime} • Qi: ${t.wirelessChargingStatus}")
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("TPMS & Vehicle Info")
                    .addText(tpmsSummaryLine(snap.telemetry.tpms, profile.tpmsDisplayMode))
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(SmartPlayAutoTpmsScreen(carContext)) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle(
                        if (activeAlertCount == 0) "Alerts & Doors • All Clear"
                        else "Alerts & Doors • $activeAlertCount Active"
                    )
                    .addText(
                        when {
                            openDoors.isNotEmpty() -> "Door open: ${openDoors.joinToString(", ")}"
                            snap.hasSeatbeltAlert() -> "Seatbelt reminder active"
                            activeAlertCount > 0 -> snap.alerts.first { it.active }.type
                            else -> "No active warnings"
                        }
                    )
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(SmartPlayAutoAlertsScreen(carContext)) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Trip & Refuel History")
                    .addText("Trips saved: ${snap.history.efficiencyPerTrip.size} • Refuels: ${snap.history.efficiencyPerRefuel.size}")
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(SmartPlayAutoHistoryScreen(carContext)) }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Audio & Cabin")
                    .addText(
                        "Source: ${snap.audio.currentSource.uppercase()} • Vol: ${snap.audio.volume}/${snap.audio.maxVolume}" +
                            if (profile.viewOnlyMode) " • View Only" else ""
                    )
                    .setBrowsable(true)
                    .setOnClickListener { screenManager.push(SmartPlayAutoAudioCabinScreen(carContext)) }
                    .build()
            )

        val refreshAction = Action.Builder()
            .setTitle("Sync")
            .setBackgroundColor(CarColor.PRIMARY)
            .setOnClickListener { app.smartPlayManager.triggerSyncNow() }
            .build()

        return ListTemplate.Builder()
            .setHeaderAction(Action.APP_ICON)
            .setTitle(title)
            .setSingleList(listBuilder.build())
            .setActionStrip(ActionStrip.Builder().addAction(refreshAction).build())
            .build()
    }
}

private class SmartPlayAutoTpmsScreen(carContext: CarContext) : ObservingAutoScreen(carContext) {
    override fun onGetTemplate(): Template {
        val snap = app.repository.snapshot.value
        val profile = app.repository.profile.value
        val tpms = snap.telemetry.tpms
        val hasValidTpms = profile.tpmsDisplayMode != "hide" && (
            profile.tpmsDisplayMode == "show" ||
                listOf(tpms.frontLeft, tpms.frontRight, tpms.rearLeft, tpms.rearRight)
                    .any { TelemetryJsonParser.hasValidTpmsPressure(it) }
            )

        val pane = Pane.Builder()
        if (hasValidTpms) {
            pane.addRow(
                Row.Builder()
                    .setTitle("Front: FL ${tpms.frontLeft} • FR ${tpms.frontRight} ${tpms.unit}")
                    .addText("Rear: RL ${tpms.rearLeft} • RR ${tpms.rearRight} ${tpms.unit}")
                    .build()
            )
        } else {
            val subtitle = if (profile.tpmsDisplayMode == "hide") {
                "Hidden in SmartPlay Pro Next Settings"
            } else {
                "Not equipped on this variant"
            }
            pane.addRow(
                Row.Builder()
                    .setTitle("No TPMS")
                    .addText(subtitle)
                    .build()
            )
        }

        val info = snap.deviceInfo
        pane.addRow(
            Row.Builder()
                .setTitle("Head Unit: ${info.model.ifBlank { "Maruti HU" }} (${info.partNo.ifBlank { "--" }})")
                .addText("SW: ${info.softwareVersion.ifBlank { "--" }} • Type: ${info.carType.ifBlank { "--" }}")
                .build()
        )
        pane.addRow(
            Row.Builder()
                .setTitle("Climate: ${snap.climate.temperature} • Fan ${snap.climate.fanSpeed}")
                .addText("AC: ${if (snap.climate.acSwitch) "ON" else "OFF"} • Auto: ${if (snap.climate.autoMode) "ON" else "OFF"}")
                .build()
        )
        pane.addRow(
            Row.Builder()
                .setTitle("Wireless Charging: ${snap.telemetry.wirelessChargingStatus}")
                .addText("Active: ${if (snap.telemetry.wirelessChargingActive) "Yes" else "No"}")
                .build()
        )
        pane.addAction(
            Action.Builder()
                .setTitle("Refresh")
                .setBackgroundColor(CarColor.PRIMARY)
                .setOnClickListener { app.smartPlayManager.triggerSyncNow() }
                .build()
        )

        return PaneTemplate.Builder(pane.build())
            .setHeaderAction(Action.BACK)
            .setTitle("TPMS & Vehicle Info")
            .build()
    }
}

private class SmartPlayAutoAlertsScreen(carContext: CarContext) : ObservingAutoScreen(carContext) {
    override fun onGetTemplate(): Template {
        val snap = app.repository.snapshot.value
        val active = snap.alerts.filter { it.active }
        val list = ItemList.Builder()
        if (active.isEmpty()) {
            list.addItem(
                Row.Builder()
                    .setTitle("All Systems Clear")
                    .addText("No active door ajar, seatbelt, or vehicle warnings.")
                    .build()
            )
        } else {
            active.take(6).forEach { alert ->
                list.addItem(
                    Row.Builder()
                        .setTitle(alert.type)
                        .addText(alert.detail.ifBlank { "Active warning" })
                        .build()
                )
            }
        }
        return ListTemplate.Builder()
            .setHeaderAction(Action.BACK)
            .setTitle("Alerts & Doors")
            .setSingleList(list.build())
            .build()
    }
}

private class SmartPlayAutoHistoryScreen(carContext: CarContext) : ObservingAutoScreen(carContext) {
    override fun onGetTemplate(): Template {
        val h = app.repository.snapshot.value.history
        val list = ItemList.Builder()
        val combined = buildList {
            h.efficiencyPerTrip.take(3).forEach { add("Trip Eff. • ${it.label}" to "${it.value} ${it.unit}") }
            h.efficiencyPerRefuel.take(2).forEach { add("Refuel Eff. • ${it.label}" to "${it.value} ${it.unit}") }
            h.ecoScorePerTrip.take(2).forEach { add("Eco Score • ${it.label}" to "${it.value} ${it.unit}") }
        }.take(6)

        if (combined.isEmpty()) {
            list.addItem(
                Row.Builder()
                    .setTitle("No Trip History Yet")
                    .addText("Connect to your SmartPlay Pro head unit to sync history.")
                    .build()
            )
        } else {
            combined.forEach { (title, value) ->
                list.addItem(
                    Row.Builder()
                        .setTitle(title)
                        .addText(value)
                        .build()
                )
            }
        }
        return ListTemplate.Builder()
            .setHeaderAction(Action.BACK)
            .setTitle("Trip & Refuel History")
            .setSingleList(list.build())
            .build()
    }
}

private class SmartPlayAutoAudioCabinScreen(carContext: CarContext) : ObservingAutoScreen(carContext) {
    override fun onGetTemplate(): Template {
        val snap = app.repository.snapshot.value
        val profile = app.repository.profile.value
        val canVol = !profile.viewOnlyMode && profile.allowVolumeControl
        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("Source: ${snap.audio.currentSource.uppercase()} • Vol ${snap.audio.volume}/${snap.audio.maxVolume}")
                    .addText("EQ: ${snap.audio.eqPreset} • Muted: ${if (snap.audio.muted) "Yes" else "No"}")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Now Playing: ${snap.media.title}")
                    .addText(snap.media.artist.ifBlank { snap.tuner.frequency })
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Ambient Light: ${if (snap.ambientLight.enabled) "ON" else "OFF"} (${snap.ambientLight.brightness}%)")
                    .addText("Controls: ${if (profile.viewOnlyMode) "Locked (View Only)" else "Enabled"}")
                    .build()
            )

        if (canVol) {
            pane.addAction(
                Action.Builder()
                    .setTitle(if (snap.audio.muted) "Unmute" else "Mute")
                    .setOnClickListener {
                        val next = !snap.audio.muted
                        app.smartPlayManager.sendSimpleCommand(
                            "common.setMuteStatus",
                            buildJsonObject { put("status", next) }
                        )
                    }
                    .build()
            )
            pane.addAction(
                Action.Builder()
                    .setTitle(if (snap.media.isPlaying) "Pause" else "Play")
                    .setOnClickListener {
                        app.smartPlayManager.sendSimpleCommand(if (snap.media.isPlaying) "media.pause" else "media.play")
                    }
                    .build()
            )
        } else {
            pane.addAction(
                Action.Builder()
                    .setTitle("View Only")
                    .setOnClickListener { app.smartPlayManager.triggerSyncNow() }
                    .build()
            )
        }

        return PaneTemplate.Builder(pane.build())
            .setHeaderAction(Action.BACK)
            .setTitle("Audio & Cabin")
            .build()
    }
}

private fun tpmsSummaryLine(tpms: com.smartplay.pronext.data.TpmsState, mode: String): String {
    val hasValid = mode != "hide" && (
        mode == "show" ||
            listOf(tpms.frontLeft, tpms.frontRight, tpms.rearLeft, tpms.rearRight)
                .any { TelemetryJsonParser.hasValidTpmsPressure(it) }
        )
    return if (hasValid) {
        "FL ${tpms.frontLeft} • FR ${tpms.frontRight} • RL ${tpms.rearLeft} • RR ${tpms.rearRight} ${tpms.unit}"
    } else {
        "No TPMS — not equipped on this variant"
    }
}
