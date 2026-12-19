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
import com.smartplay.pronext.data.TelemetryJsonParser
import com.smartplay.pronext.data.WireLogStore
import com.smartplay.pronext.protocol.JsonRpcEngine
import com.smartplay.pronext.protocol.OspDeframer
import com.smartplay.pronext.protocol.WireLogEntry
import com.smartplay.pronext.widget.SmartPlayWidgetProvider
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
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
    private val wireLogStore = WireLogStore(context)
    private val txChannel = Channel<ByteArray>(capacity = 128, onBufferOverflow = BufferOverflow.SUSPEND)
    private val syncMutex = Mutex()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus())
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _wireLogs = MutableStateFlow<List<WireLogEntry>>(wireLogStore.loadRecent(400))
    val wireLogs: StateFlow<List<WireLogEntry>> = _wireLogs.asStateFlow()

    val rpc = JsonRpcEngine { frame ->
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
            false
        } else {
            txChannel.send(frame)
            true
        }
    }

    private var serverJob: Job? = null
    private var sessionJob: Job? = null
    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null
    private var lastPostBootSyncAtMs: Long = 0L

    init {
        scope.launch {
            rpc.notifications.collect { notif ->
                handleIncomingRpc(notif.method, notif.params)
            }
        }
        scope.launch {
            rpc.logs.collect { entry ->
                wireLogStore.append(entry)
                val current = _wireLogs.value
                _wireLogs.value = (listOf(entry) + current).take(400)
            }
        }
    }

    fun clearWireLogs() {
        wireLogStore.clear()
        _wireLogs.value = emptyList()
    }

    fun onBluetoothTurnedOn() {
        rpc.emitSystemLog("Bluetooth turned ON — starting listener")
        startListening()
    }

    fun onBluetoothTurnedOff() {
        serverJob?.cancel()
        serverJob = null
        closeSession()
        serverSocket?.closeQuietly()
        serverSocket = null
        _connectionStatus.value = ConnectionStatus(
            state = ConnectionState.ERROR,
            message = "Enable Bluetooth to listen"
        )
        rpc.emitSystemLog("Bluetooth turned OFF — paused listener")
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
            var backoffMs = 1_000L
            while (isActive) {
                try {
                    if (!adapter.isEnabled) {
                        _connectionStatus.value = ConnectionStatus(
                            state = ConnectionState.ERROR,
                            message = "Enable Bluetooth to listen"
                        )
                        break
                    }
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
                    backoffMs = 1_000L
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
                    rpc.emitSystemLog("Accept loop interrupted", "${e.message ?: "IOException"} (retry ${backoffMs / 1000}s)")
                    if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
                        _connectionStatus.value = ConnectionStatus(
                            state = ConnectionState.LISTENING,
                            message = "Restarting RFCOMM listener..."
                        )
                    }
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(10_000L)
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
        SmartPlayWidgetProvider.requestUpdate(context)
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
        var rxTotalBytes = 0L
        var rxTotalFrames = 0L
        try {
            while (currentSession.isActive) {
                val n = input.read(buffer)
                if (n < 0) break
                if (n > 0) {
                    val isFirstChunk = rxTotalBytes == 0L
                    rxTotalBytes += n
                    val frames = deframer.feed(buffer, n)
                    if (isFirstChunk && frames.isEmpty()) {
                        val previewHex = buffer.take(minOf(n, 48)).joinToString(" ") { b ->
                            "%02X".format(b.toInt() and 0xFF)
                        }
                        rpc.emitSystemLog("RX raw chunk ($n B, buffering)", previewHex)
                    }
                    for (frame in frames) {
                        rxTotalFrames++
                        if (!frame.checksumValid) {
                            rpc.emitSystemLog(
                                "RX checksum mismatch (${frame.rawPayloadSize} B)",
                                frame.json.take(300)
                            )
                        }
                        rpc.onIncomingJson(frame.json, frame.checksumValid, frame.rawPayloadSize)
                    }
                }
            }
        } catch (e: IOException) {
            rpc.emitSystemLog(
                "RFCOMM disconnected",
                "${e.message ?: "Connection reset"} (rxBytes=$rxTotalBytes, rxFrames=$rxTotalFrames)"
            )
        } finally {
            closeSession()
            repository.updateSnapshot { it.copy(deviceStatus = "Disconnected") }
            _connectionStatus.value = ConnectionStatus(
                state = ConnectionState.LISTENING,
                message = "Disconnected — listening for reconnect"
            )
            SmartPlayWidgetProvider.requestUpdate(context)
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
        if (!syncMutex.tryLock()) {
            rpc.emitSystemLog("Sync skipped", "Another sync is already in progress")
            return
        }
        _connectionStatus.value = _connectionStatus.value.copy(isSyncing = true)
        rpc.emitSystemLog("Syncing full car telemetry & state...")
        try {
            // Fire queries without blocking 1.2s per call: Maruti HU replies via async *.on* notifications
            val queries = listOf(
                "vehicleinfo.requestDeviceInfo",
                "common.requestDeviceStatus",
                "vehicleinfo.requestTPMSInformation",
                "vehicleinfo.requestACPAGEInformation",
                "vehicleinfo.requestAmbientLightInfo",
                "vehicleinfo.requestWirelessChargingStatus",
                "vehicleinfo.requestAlertList",
                "vehicleinfo.requestDashboardList",
                "common.requestVolume",
                "common.requestMuteStatus",
                "common.requestCurrentAudioSource",
                "common.requestAudioSourceList",
                "media.requestTrackInfo",
                "media.requestPlaybackStatus",
                "media.requestRepeatMode",
                "media.requestShuffleMode",
                "tuner.requestCurrentStationInfo",
                "tuner.requestPresetList",
                "vehicleinfo.requestSpeedLimitAlertStatus",
                "vehicleinfo.requestVehicleSettings",
                "vehicleinfo.requestAlertSetting",
                "vehicleinfo.requestEnergyEfficiencyHistoryAvailability",
                "vehicleinfo.requestEnergyEfficiencyHistoryPerTrip",
                "vehicleinfo.requestEnergyEfficiencyHistoryPerRefuel",
                "vehicleinfo.requestECOScoreHistoryPerTrip",
                "vehicleinfo.requestECOScoreHistoryPerRefuel",
                "vehicleinfo.requestAverageSpeedHistory",
                "audiosettings.requestAvailableEqualizerPresetList",
                "audiosettings.requestCurrentEqualizerPreset",
                "audiosettings.requestCustomEqualizer",
                "audiosettings.requestBass",
                "audiosettings.requestMid",
                "audiosettings.requestTreble",
                "audiosettings.requestBalanceFader",
                "audiosettings.requestSurroundSense",
                "audiosettings.requestBassExciterSetting",
                "audiosettings.requestAGCAutomaticSoundLevelSetting",
                "audiosettings.requestSoundRestorerSetting",
                "audiosettings.requestAmbienceSetting",
                "audiosettings.requestVolumeSmootherSetting",
                "audiosettings.requestFocusSetting",
                "tuner.requestStationList",
                "media.requestListPath"
            )
            for (method in queries) {
                if (_connectionStatus.value.state != ConnectionState.CONNECTED) break
                rpc.notify(method, includeId = true)
                delay(40)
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
                    "vehicleinfo.startUpdatingEnergyFlow",
                    "vehicleinfo.startUpdatingAverageSpeedHistory",
                    "vehicleinfo.startUpdatingWirelessChargingInfo",
                    "media.startUpdatingPlaybackPosition"
                )
                for (streamMethod in streams) {
                    if (_connectionStatus.value.state != ConnectionState.CONNECTED) break
                    rpc.notify(streamMethod, includeId = true)
                    delay(40)
                }
            }

            repository.updateSnapshot { it.copy(lastSyncedAtMs = System.currentTimeMillis()) }
            rpc.emitSystemLog("Car sync dispatched", "${queries.size} queries sent")
        } finally {
            _connectionStatus.value = _connectionStatus.value.copy(isSyncing = false)
            syncMutex.unlock()
        }
    }

    suspend fun pushSavedProfileToCar() {
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) {
            rpc.emitSystemLog("Push deferred", "Saved locally; will apply on car sync")
            return
        }
        val profile = repository.profile.value
        if (profile.viewOnlyMode) {
            rpc.emitSystemLog("Push skipped", "View-Only Mode is enabled")
            return
        }
        rpc.emitSystemLog("Pushing saved profile to car...")

        if (profile.allowVolumeControl) {
            rpc.notify(
                "common.setVolume",
                buildJsonObject { put("volume", profile.preferredVolume) },
                includeId = true
            )
            delay(50)
            rpc.notify(
                "common.changeAudioSource",
                buildJsonObject { put("source", profile.preferredSource) },
                includeId = true
            )
            delay(50)
        }
        if (profile.allowAmbientControl) {
            rpc.notify(
                "vehicleinfo.changeAmbientLightStatus",
                buildJsonObject { put("status", profile.preferredAmbientEnabled) },
                includeId = true
            )
            delay(50)
            rpc.notify(
                "vehicleinfo.changeAmbientLightBrightness",
                buildJsonObject { put("step", profile.preferredAmbientBrightness) },
                includeId = true
            )
            delay(50)
            rpc.notify(
                "vehicleinfo.changeAmbientLightColor",
                buildJsonObject { put("color", profile.preferredAmbientColor) },
                includeId = true
            )
        }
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
            "audiosettings.requestBalanceFader" -> "audiosettings.onBalanceFader"
            "audiosettings.requestCustomEqualizer" -> "audiosettings.onCustomEqualizer"
            "audiosettings.requestSurroundSense" -> "audiosettings.onSurroundSense"
            "audiosettings.requestBassExciterSetting" -> "audiosettings.onBassExciterSetting"
            "audiosettings.requestAGCAutomaticSoundLevelSetting" -> "audiosettings.onAGCAutomaticSoundLevelSetting"
            "audiosettings.requestSoundRestorerSetting" -> "audiosettings.onSoundRestorerSetting"
            "audiosettings.requestAmbienceSetting" -> "audiosettings.onAmbienceSetting"
            "audiosettings.requestVolumeSmootherSetting" -> "audiosettings.onVolumeSmootherSetting"
            "audiosettings.requestFocusSetting" -> "audiosettings.onFocusSetting"
            "vehicleinfo.requestEnergyEfficiencyHistoryPerTrip" -> "vehicleinfo.onEnergyEfficiencyHistoryPerTrip"
            "vehicleinfo.requestEnergyEfficiencyHistoryPerRefuel" -> "vehicleinfo.onEnergyEfficiencyHistoryPerRefuel"
            "vehicleinfo.requestECOScoreHistoryPerTrip" -> "vehicleinfo.onECOScoreHistoryPerTrip"
            "vehicleinfo.requestECOScoreHistoryPerRefuel" -> "vehicleinfo.onECOScoreHistoryPerRefuel"
            "vehicleinfo.requestAverageSpeedHistory" -> "vehicleinfo.onAverageSpeedHistory"
            "vehicleinfo.requestSpeedLimitAlertStatus" -> "vehicleinfo.onSpeedLimitAlertStatus"
            "vehicleinfo.requestAlertSetting" -> "vehicleinfo.onAlertSetting"
            "tuner.requestStationList" -> "tuner.onStationList"
            "media.requestListPath" -> "media.onListPath"
            else -> method
        }
        handleIncomingRpc(mapped, obj)
    }

    private fun handleIncomingRpc(method: String, p: JsonObject) {
        if (method == "echo") {
            scope.launch { rpc.notify("onEcho", p) }
            return
        }
        if (method == "eap.connection") {
            val state = p["eap"]?.toString().orEmpty().trim('"')
            rpc.emitSystemLog("Head unit EAP state", state)
            return
        }
        val now = System.currentTimeMillis()
        repository.updateSnapshot { snap ->
            TelemetryJsonParser.applyIncomingRpc(snap, method, p, now)
        }
        SmartPlayWidgetProvider.requestUpdate(context)
        // When the HU reports Power ON after initial boot delay, re-fire telemetry once
        if (method == "common.onDeviceStatus" && now - lastPostBootSyncAtMs > 4_000L) {
            val powerOn = (p["power"] as? JsonObject)?.get("status")?.toString() == "true"
            if (powerOn) {
                lastPostBootSyncAtMs = now
                scope.launch { syncTelemetryOnly() }
            }
        }
    }

    private suspend fun syncTelemetryOnly() {
        if (_connectionStatus.value.state != ConnectionState.CONNECTED) return
        if (!syncMutex.tryLock()) return
        try {
            val telemetryMethods = listOf(
                "vehicleinfo.requestTPMSInformation",
                "vehicleinfo.requestAlertList",
                "vehicleinfo.requestDashboardList",
                "vehicleinfo.requestWirelessChargingStatus",
                "vehicleinfo.startUpdatingDrivingRange",
                "vehicleinfo.startUpdatingAverageEnergyEfficiency",
                "vehicleinfo.startUpdatingInstantaneousEnergyEfficiency",
                "vehicleinfo.startUpdatingEcoScore",
                "vehicleinfo.startUpdatingAverageSpeed",
                "vehicleinfo.startUpdatingDrivingTime",
                "vehicleinfo.startUpdatingOneDrivingMileage"
            )
            for (m in telemetryMethods) {
                if (_connectionStatus.value.state != ConnectionState.CONNECTED) break
                rpc.notify(m, includeId = true)
                delay(40)
            }
            rpc.emitSystemLog("Post-boot telemetry refresh sent", "${telemetryMethods.size} queries")
        } finally {
            syncMutex.unlock()
        }
    }

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    private fun BluetoothServerSocket.closeQuietly() = runCatching { close() }
    private fun BluetoothSocket.closeQuietly() = runCatching { close() }
}
