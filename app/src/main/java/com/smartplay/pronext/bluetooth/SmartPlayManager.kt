package com.smartplay.pronext.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import com.smartplay.pronext.data.CarStateRepository
import com.smartplay.pronext.data.VehicleAlertItem
import com.smartplay.pronext.protocol.JsonRpcEngine
import com.smartplay.pronext.protocol.OspDeframer
import com.smartplay.pronext.protocol.WireLogEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException
import java.util.UUID

enum class ConnectionState {
    STOPPED,
    LISTENING,
    CONNECTED,
    ERROR
}

data class ConnectionStatus(
    val state: ConnectionState = ConnectionState.STOPPED,
    val remoteName: String = "",
    val remoteAddress: String = "",
    val isSyncing: Boolean = false,
    val message: String = "Service idle"
)

class SmartPlayManager(
    private val context: Context,
    val repository: CarStateRepository
) {
    companion object {
        const val SERVICE_NAME = "BluetoothService"
        val SERVICE_UUID: UUID = UUID.fromString("5bbd4330-e504-4f5a-a4aa-e1f3652053b9")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val deframer = OspDeframer()
    private val txChannel = Channel<ByteArray>(capacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val _connectionStatus = MutableStateFlow(ConnectionStatus())
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _wireLogs = MutableStateFlow<List<WireLogEntry>>(emptyList())
    val wireLogs: StateFlow<List<WireLogEntry>> = _wireLogs.asStateFlow()

    val rpc = JsonRpcEngine { frame ->
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
            false
        } else {
            txChannel.trySend(frame).isSuccess
        }
    }

    private var serverJob: Job? = null
    private var sessionJob: Job? = null
    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null

    init {
        scope.launch {
            rpc.notifications.collect { notif ->
                handleIncomingRpc(notif.method, notif.params)
            }
        }
        scope.launch {
            rpc.logs.collect { entry ->
                val current = _wireLogs.value
                _wireLogs.value = (listOf(entry) + current).take(120)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        if (serverJob?.isActive == true) return
        val adapter = getBluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.ERROR,
                message = if (adapter == null) "Bluetooth unavailable" else "Enable Bluetooth to listen"
            )
            rpc.emitSystemLog("Bluetooth disabled or unavailable")
            return
        }

        serverJob = scope.launch {
            while (isActive) {
                try {
                    serverSocket?.closeQuietly()
                    val server = adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                    serverSocket = server

                    if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
                        _connectionStatus.value = ConnectionStatus(
                            state = ConnectionState.LISTENING,
                            message = "Listening for Maruti Head Unit (SPP)"
                        )
                    }
                    rpc.emitSystemLog("RFCOMM server listening", "UUID=$SERVICE_UUID")

                    val socket = server.accept() // blocks until HU connects
                    handleAcceptedSocket(socket)
                } catch (_: CancellationException) {
                    break
                } catch (se: SecurityException) {
                    _connectionStatus.value = ConnectionStatus(
                        state = ConnectionState.ERROR,
                        message = "Missing BLUETOOTH_CONNECT permission"
                    )
                    rpc.emitSystemLog("Permission error", se.message.orEmpty())
                    break
                } catch (e: IOException) {
                    rpc.emitSystemLog("Accept loop interrupted", e.message ?: "IOException")
                    if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
                        _connectionStatus.value = ConnectionStatus(
                            state = ConnectionState.LISTENING,
                            message = "Restarting RFCOMM listener..."
                        )
                    }
                    delay(1200)
                }
            }
        }
    }

    fun stopAll() {
        serverJob?.cancel()
        serverJob = null
        closeSession()
        serverSocket?.closeQuietly()
        serverSocket = null
        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.STOPPED,
            message = "Foreground service stopped"
        )
        rpc.emitSystemLog("RFCOMM server stopped")
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        val adapter = getBluetoothAdapter() ?: return emptyList()
        return runCatching { adapter.bondedDevices?.toList().orEmpty() }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    private suspend fun handleAcceptedSocket(socket: BluetoothSocket) {
        closeSession()
        activeSocket = socket
        deframer.reset()

        val deviceName = runCatching { socket.remoteDevice.name }.getOrNull().orEmpty().ifBlank { "Maruti Head Unit" }
        val deviceAddress = runCatching { socket.remoteDevice.address }.getOrNull().orEmpty()

        repository.updateSnapshot {
            it.copy(
                pairedDeviceName = deviceName,
                pairedDeviceMac = deviceAddress,
                deviceStatus = "Connected"
            )
        }

        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.CONNECTED,
            remoteName = deviceName,
            remoteAddress = deviceAddress,
            message = "Connected to $deviceName"
        )
        rpc.emitSystemLog("Head Unit connected", "$deviceName ($deviceAddress)")

        val currentSession = SupervisorJob()
        sessionJob = currentSession
        val sessionScope = CoroutineScope(currentSession + Dispatchers.IO)

        // Sequential TX writer coroutine
        sessionScope.launch {
            val out = socket.outputStream
            try {
                for (frame in txChannel) {
                    out.write(frame)
                    out.flush()
                }
            } catch (e: IOException) {
                rpc.emitSystemLog("TX stream closed", e.message.orEmpty())
                closeSession()
            }
        }

        // Auto-sync right after socket streams are active
        sessionScope.launch {
            delay(250)
            val profile = repository.profile.value
            if (profile.autoSyncOnConnect) {
                syncWithCar()
            }
            if (profile.autoPushSavedAudioOnConnect) {
                pushSavedProfileToCar()
            }
        }

        // Blocking RX reader loop (runs until HU disconnects)
        val buffer = ByteArray(8192)
        val input = socket.inputStream
        try {
            while (currentSession.isActive) {
                val n = input.read(buffer)
                if (n < 0) break
                if (n > 0) {
                    val frames = deframer.feed(buffer, n)
                    for (frame in frames) {
                        rpc.onIncomingJson(frame.json, frame.checksumValid)
                    }
                }
            }
        } catch (e: IOException) {
            rpc.emitSystemLog("RFCOMM disconnected", e.message ?: "Connection reset")
        } finally {
            closeSession()
            repository.updateSnapshot { it.copy(deviceStatus = "Disconnected") }
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.LISTENING,
                message = "Disconnected — listening for reconnect"
            )
        }
    }

    private fun closeSession() {
        sessionJob?.cancel()
        sessionJob = null
        rpc.failAllPending()
        deframer.reset()
        activeSocket?.closeQuietly()
        activeSocket = null
        while (txChannel.tryReceive().isSuccess) {
            // drain queued frames for stale socket
        }
    }

    fun triggerSyncNow() {
        scope.launch { syncWithCar() }
    }

    fun triggerPushProfileNow() {
        scope.launch { pushSavedProfileToCar() }
    }

    suspend fun syncWithCar() {
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
            rpc.emitSystemLog("Sync skipped", "Not connected to car")
            return
        }
        _connectionStatus.value = _connectionStatus.value.copy(isSyncing = true)
        rpc.emitSystemLog("Syncing full car telemetry & state...")
        try {
            val queries = listOf(
                "common.requestDeviceStatus",
                "common.requestVolume",
                "common.requestMuteStatus",
                "common.requestAudioSourceList",
                "common.requestCurrentAudioSource",
                "media.requestTrackInfo",
                "media.requestPlaybackStatus",
                "media.requestRepeatMode",
                "media.requestShuffleMode",
                "tuner.requestCurrentStationInfo",
                "tuner.requestPresetList",
                "vehicleinfo.requestTPMSInformation",
                "vehicleinfo.requestACPAGEInformation",
                "vehicleinfo.requestAmbientLightInfo",
                "vehicleinfo.requestWirelessChargingStatus",
                "vehicleinfo.requestAlertList",
                "audiosettings.requestAvailableEqualizerPresetList",
                "audiosettings.requestCurrentEqualizerPreset",
                "audiosettings.requestBass",
                "audiosettings.requestMid",
                "audiosettings.requestTreble"
            )
            for (method in queries) {
                if (_connectionStatus.value.state != ConnectionState.CONNECTED) break
                val resp = rpc.request(method, timeoutMs = 1200L)
                val resultObj = resp?.get("result") as? JsonObject
                if (resultObj != null) {
                    applyResultForMethod(method, resultObj)
                }
                delay(45)
            }

            if (repository.profile.value.autoStartTelemetryStream &&
                _connectionStatus.value.state == ConnectionState.CONNECTED
            ) {
                val streams = listOf(
                    "vehicleinfo.startUpdatingDrivingRange",
                    "vehicleinfo.startUpdatingAverageEnergyEfficiency",
                    "vehicleinfo.startUpdatingInstantaneousEnergyEfficiency",
                    "vehicleinfo.startUpdatingEcoScore",
                    "vehicleinfo.startUpdatingAverageSpeed",
                    "vehicleinfo.startUpdatingDrivingTime",
                    "vehicleinfo.startUpdatingOneDrivingMileage",
                    "vehicleinfo.startUpdatingWirelessChargingInfo",
                    "media.startUpdatingPlaybackPosition"
                )
                for (streamMethod in streams) {
                    rpc.notify(streamMethod)
                    delay(35)
                }
            }

            repository.updateSnapshot { it.copy(lastSyncedAtMs = System.currentTimeMillis()) }
            rpc.emitSystemLog("Car sync complete")
        } finally {
            _connectionStatus.value = _connectionStatus.value.copy(isSyncing = false)
        }
    }

    suspend fun pushSavedProfileToCar() {
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
            rpc.emitSystemLog("Push deferred", "Saved locally; will apply on car sync")
            return
        }
        val profile = repository.profile.value
        rpc.emitSystemLog("Pushing saved profile to car...")

        rpc.request(
            "common.setVolume",
            buildJsonObject { put("volume", profile.preferredVolume) },
            timeoutMs = 1500L
        )
        delay(50)
        rpc.request(
            "common.changeAudioSource",
            buildJsonObject { put("source", profile.preferredSource) },
            timeoutMs = 1500L
        )
        delay(50)
        rpc.request(
            "vehicleinfo.changeAmbientLightStatus",
            buildJsonObject { put("status", profile.preferredAmbientEnabled) },
            timeoutMs = 1500L
        )
        delay(50)
        rpc.request(
            "vehicleinfo.changeAmbientLightBrightness",
            buildJsonObject { put("step", profile.preferredAmbientBrightness) },
            timeoutMs = 1500L
        )
        delay(50)
        rpc.request(
            "vehicleinfo.changeAmbientLightColor",
            buildJsonObject { put("color", profile.preferredAmbientColor) },
            timeoutMs = 1500L
        )
        repository.markProfilePushed()
        rpc.emitSystemLog("Saved profile pushed to car")
    }

    fun sendSimpleCommand(method: String, params: JsonObject? = null) {
        scope.launch {
            val resp = rpc.request(method, params)
            val resultObj = resp?.get("result") as? JsonObject
            if (resultObj != null) {
                applyResultForMethod(method, resultObj)
            }
        }
    }

    private fun applyResultForMethod(method: String, obj: JsonObject) {
        val mapped = when (method) {
            "common.requestVolume" -> "common.onVolume"
            "common.requestMuteStatus" -> "common.onMuteStatus"
            "common.requestCurrentAudioSource" -> "common.onCurrentAudioSource"
            "common.requestAudioSourceList" -> "common.onAudioSourceList"
            "common.requestDeviceStatus" -> "common.onDeviceStatus"
            "media.requestTrackInfo" -> "media.onTrackInfo"
            "tuner.requestCurrentStationInfo" -> "tuner.onCurrentStationInfo"
            "tuner.requestPresetList" -> "tuner.onPresetList"
            "vehicleinfo.requestTPMSInformation" -> "vehicleinfo.onTPMSInformation"
            "vehicleinfo.requestACPAGEInformation" -> "vehicleinfo.onACPAGEInformation"
            "vehicleinfo.requestAmbientLightInfo" -> "vehicleinfo.onAmbientLightInfo"
            "vehicleinfo.requestWirelessChargingStatus" -> "vehicleinfo.onWirelessChargingStatus"
            "vehicleinfo.requestAlertList" -> "vehicleinfo.onAlertList"
            "audiosettings.requestCurrentEqualizerPreset" -> "audiosettings.onEqualizerPreset"
            "audiosettings.requestAvailableEqualizerPresetList" -> "audiosettings.onAvailableEqualizerPresetList"
            else -> method
        }
        handleIncomingRpc(mapped, obj)
    }

    private fun handleIncomingRpc(method: String, p: JsonObject) {
        val now = System.currentTimeMillis()
        repository.updateSnapshot { snap ->
            when (method) {
                "common.onVolume" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(
                        volume = p.int("volume") ?: snap.audio.volume
                    )
                )
                "common.onMuteStatus" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(
                        muted = p.bool("status") ?: p.bool("mute") ?: snap.audio.muted
                    )
                )
                "common.onCurrentAudioSource" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(
                        currentSource = p.str("source") ?: snap.audio.currentSource
                    )
                )
                "common.onAudioSourceList" -> {
                    val list = p.strList("list").ifEmpty { snap.audio.availableSources }
                    snap.copy(lastSyncedAtMs = now, audio = snap.audio.copy(availableSources = list))
                }
                "common.onDeviceStatus" -> snap.copy(
                    lastSyncedAtMs = now,
                    deviceStatus = p.str("status") ?: "Ready"
                )
                "media.onTrackInfo" -> snap.copy(
                    lastSyncedAtMs = now,
                    media = snap.media.copy(
                        title = p.str("title") ?: p.str("track") ?: snap.media.title,
                        artist = p.str("artist") ?: snap.media.artist,
                        album = p.str("album") ?: snap.media.album,
                        durationSec = p.int("duration") ?: snap.media.durationSec
                    )
                )
                "media.onPlaybackPosition" -> snap.copy(
                    lastSyncedAtMs = now,
                    media = snap.media.copy(
                        positionSec = p.int("position") ?: snap.media.positionSec,
                        durationSec = p.int("duration") ?: snap.media.durationSec
                    )
                )
                "media.onPlay" -> snap.copy(lastSyncedAtMs = now, media = snap.media.copy(isPlaying = true))
                "media.onPause" -> snap.copy(lastSyncedAtMs = now, media = snap.media.copy(isPlaying = false))
                "media.onRepeatMode" -> snap.copy(
                    lastSyncedAtMs = now,
                    media = snap.media.copy(repeatMode = p.str("mode") ?: snap.media.repeatMode)
                )
                "media.onShuffleMode" -> snap.copy(
                    lastSyncedAtMs = now,
                    media = snap.media.copy(shuffleMode = p.str("mode") ?: snap.media.shuffleMode)
                )
                "tuner.onCurrentStationInfo" -> snap.copy(
                    lastSyncedAtMs = now,
                    tuner = snap.tuner.copy(
                        frequency = p.str("frequency") ?: snap.tuner.frequency,
                        unit = p.str("unit") ?: snap.tuner.unit,
                        stationText = p.str("text") ?: p.str("service") ?: snap.tuner.stationText
                    )
                )
                "tuner.onPresetList" -> {
                    val presets = (p["presets"] as? JsonArray)?.mapNotNull { el ->
                        (el as? JsonObject)?.let { it.str("frequency") ?: it.str("preset") } ?: el.asText()
                    } ?: snap.tuner.presets
                    snap.copy(lastSyncedAtMs = now, tuner = snap.tuner.copy(presets = presets))
                }
                "tuner.onSelectedPreset" -> snap.copy(
                    lastSyncedAtMs = now,
                    tuner = snap.tuner.copy(preset = p.int("preset") ?: snap.tuner.preset)
                )
                "vehicleinfo.onTPMSInformation" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        tpms = snap.telemetry.tpms.copy(
                            unit = p.str("unit") ?: snap.telemetry.tpms.unit,
                            carType = p.str("cartype") ?: snap.telemetry.tpms.carType,
                            carColor = p.str("carcolor") ?: snap.telemetry.tpms.carColor,
                            frontLeft = p.str("frontleftwheel") ?: snap.telemetry.tpms.frontLeft,
                            frontRight = p.str("frontrightwheel") ?: snap.telemetry.tpms.frontRight,
                            rearLeft = p.str("rearleftwheel") ?: snap.telemetry.tpms.rearLeft,
                            rearRight = p.str("rearrightwheel") ?: snap.telemetry.tpms.rearRight
                        )
                    )
                )
                "vehicleinfo.onACPAGEInformation" -> snap.copy(
                    lastSyncedAtMs = now,
                    climate = snap.climate.copy(
                        acSwitch = p.bool("switchstatus") ?: p.bool("climateacstatus") ?: snap.climate.acSwitch,
                        autoMode = p.bool("status") ?: snap.climate.autoMode,
                        freshAir = p.bool("airintakestatus") ?: snap.climate.freshAir,
                        temperature = p.str("temperature") ?: snap.climate.temperature,
                        fanSpeed = p.int("fanvalue") ?: snap.climate.fanSpeed,
                        climateControlMode = p.str("climatecontrolmode") ?: snap.climate.climateControlMode
                    )
                )
                "vehicleinfo.onAmbientLightInfo" -> snap.copy(
                    lastSyncedAtMs = now,
                    ambientLight = snap.ambientLight.copy(
                        enabled = p.bool("status") ?: snap.ambientLight.enabled,
                        colorAvailable = p.bool("coloravailable") ?: snap.ambientLight.colorAvailable,
                        brightness = p.int("brightness") ?: snap.ambientLight.brightness,
                        color = p.str("color") ?: snap.ambientLight.color
                    )
                )
                "vehicleinfo.onDrivingRange" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        drivingRange = p.str("level") ?: p.str("value") ?: p.str("range") ?: snap.telemetry.drivingRange,
                        drivingRangeUnit = p.str("unit") ?: snap.telemetry.drivingRangeUnit
                    )
                )
                "vehicleinfo.onAverageEnergyEfficiency" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        avgEfficiency = p.str("level") ?: p.str("value") ?: snap.telemetry.avgEfficiency,
                        efficiencyUnit = p.str("unit") ?: snap.telemetry.efficiencyUnit
                    )
                )
                "vehicleinfo.onInstantaneousEnergyEfficiency" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        instantEfficiency = p.str("level") ?: p.str("value") ?: snap.telemetry.instantEfficiency
                    )
                )
                "vehicleinfo.onEcoScore" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        ecoScore = p.str("level") ?: p.str("score") ?: snap.telemetry.ecoScore
                    )
                )
                "vehicleinfo.onAverageSpeed" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        averageSpeed = p.str("level") ?: p.str("speed") ?: snap.telemetry.averageSpeed
                    )
                )
                "vehicleinfo.onDrivingTime" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        drivingTime = p.str("level") ?: p.str("time") ?: snap.telemetry.drivingTime
                    )
                )
                "vehicleinfo.onOneDrivingMileage" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        tripMileage = p.str("level") ?: p.str("mileage") ?: snap.telemetry.tripMileage
                    )
                )
                "vehicleinfo.onWirelessChargingStatus", "vehicleinfo.onWirelessChargingInfo" -> snap.copy(
                    lastSyncedAtMs = now,
                    telemetry = snap.telemetry.copy(
                        wirelessChargingActive = p.bool("status") ?: snap.telemetry.wirelessChargingActive,
                        wirelessChargingStatus = p.str("chargingstatus") ?: p.str("content") ?: snap.telemetry.wirelessChargingStatus
                    )
                )
                "vehicleinfo.onAlertList" -> {
                    val items = (p["list"] as? JsonArray)?.mapNotNull { el ->
                        val o = el as? JsonObject ?: return@mapNotNull null
                        VehicleAlertItem(
                            type = o.str("type") ?: "Alert",
                            active = o.bool("active") ?: true,
                            detail = o.str("detail").orEmpty()
                        )
                    } ?: snap.alerts
                    snap.copy(lastSyncedAtMs = now, alerts = items)
                }
                "vehicleinfo.onAlert" -> {
                    val type = p.str("type") ?: "Alert"
                    val active = p.bool("active") ?: true
                    val detail = p.str("detail").orEmpty()
                    val filtered = snap.alerts.filterNot { it.type == type }
                    val updated = if (active) listOf(VehicleAlertItem(type, true, detail)) + filtered else filtered
                    snap.copy(lastSyncedAtMs = now, alerts = updated)
                }
                "audiosettings.onEqualizerPreset" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(eqPreset = p.str("preset") ?: snap.audio.eqPreset)
                )
                "audiosettings.onAvailableEqualizerPresetList" -> {
                    val presets = p.strList("list").ifEmpty { snap.audio.availableEqPresets }
                    snap.copy(lastSyncedAtMs = now, audio = snap.audio.copy(availableEqPresets = presets))
                }
                "audiosettings.onBass", "audiosettings.requestBass" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(bass = p.int("step") ?: p.int("bass") ?: snap.audio.bass)
                )
                "audiosettings.onMid", "audiosettings.requestMid" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(mid = p.int("step") ?: p.int("mid") ?: snap.audio.mid)
                )
                "audiosettings.onTreble", "audiosettings.requestTreble" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(treble = p.int("step") ?: p.int("treble") ?: snap.audio.treble)
                )
                "audiosettings.onBalanceFader" -> snap.copy(
                    lastSyncedAtMs = now,
                    audio = snap.audio.copy(
                        balance = p.int("balance") ?: snap.audio.balance,
                        fader = p.int("fader") ?: snap.audio.fader
                    )
                )
                else -> snap
            }
        }
    }

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    private fun JsonObject.str(key: String): String? = this[key]?.asText()

    private fun JsonObject.int(key: String): Int? {
        val el = this[key] as? JsonPrimitive ?: return null
        return el.intOrNull ?: el.doubleOrNull?.toInt()
    }

    private fun JsonObject.bool(key: String): Boolean? {
        val el = this[key] as? JsonPrimitive ?: return null
        return el.booleanOrNull
    }

    private fun JsonObject.strList(key: String): List<String> {
        val arr = this[key] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.asText() }
    }

    private fun JsonElement.asText(): String? {
        val p = this as? JsonPrimitive ?: return null
        return p.content
    }

    private fun BluetoothServerSocket.closeQuietly() = runCatching { close() }
    private fun BluetoothSocket.closeQuietly() = runCatching { close() }
}
