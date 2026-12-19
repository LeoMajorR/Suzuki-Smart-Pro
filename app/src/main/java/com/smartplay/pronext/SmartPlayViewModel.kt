package com.smartplay.pronext

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.bluetooth.SmartPlayService
import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.DiagnosticExporter
import com.smartplay.pronext.data.SavedSyncProfile
import com.smartplay.pronext.protocol.WireLogEntry
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

class SmartPlayViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SmartPlayApp
    private val manager = app.smartPlayManager
    private val repo = app.repository
    private val jsonParser = Json { isLenient = true; ignoreUnknownKeys = true }

    val connectionStatus: StateFlow<ConnectionStatus> = manager.connectionStatus
    val carSnapshot: StateFlow<CarSnapshot> = repo.snapshot
    val savedProfile: StateFlow<SavedSyncProfile> = repo.profile
    val wireLogs: StateFlow<List<WireLogEntry>> = manager.wireLogs

    fun startService() = SmartPlayService.start(app)
    fun stopService() = SmartPlayService.stop(app)

    fun syncNow() = manager.triggerSyncNow()
    fun pushSavedProfile() = manager.triggerPushProfileNow()
    fun captureCarStateToProfile() = repo.captureCurrentCarToProfile()
    fun clearSavedData() = repo.clearSavedData()
    fun clearWireLogs() = manager.clearWireLogs()

    fun suggestedExportFilename(): String = DiagnosticExporter.suggestedFilename()

    suspend fun buildExportJson(): String {
        return DiagnosticExporter.buildExportJson(
            context = app,
            repository = repo,
            connection = connectionStatus.value,
            logs = wireLogs.value
        )
    }

    suspend fun buildShareIntent(): Intent {
        val json = buildExportJson()
        return DiagnosticExporter.createShareIntent(app, json)
    }

    fun setVolume(volume: Int) {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(audio = it.audio.copy(volume = volume)) }
        repo.updateProfile { it.copy(preferredVolume = volume) }
        manager.sendSimpleCommand("common.setVolume", buildJsonObject { put("volume", volume) })
    }

    fun toggleMute(muted: Boolean) {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(audio = it.audio.copy(muted = muted)) }
        manager.sendSimpleCommand("common.setMuteStatus", buildJsonObject { put("status", muted) })
    }

    fun changeSource(source: String) {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(audio = it.audio.copy(currentSource = source)) }
        repo.updateProfile { it.copy(preferredSource = source) }
        manager.sendSimpleCommand("common.changeAudioSource", buildJsonObject { put("source", source) })
    }

    fun selectEqPreset(preset: String) {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(audio = it.audio.copy(eqPreset = preset)) }
        repo.updateProfile { it.copy(preferredEqPreset = preset) }
        manager.sendSimpleCommand("audiosettings.selectEqualizerPreset", buildJsonObject { put("preset", preset) })
    }

    fun setTone(band: String, value: Int) {
        if (!canControlVolume()) return
        repo.updateSnapshot {
            val a = it.audio
            val updated = when (band) {
                "bass" -> a.copy(bass = value)
                "mid" -> a.copy(mid = value)
                else -> a.copy(treble = value)
            }
            it.copy(audio = updated)
        }
        repo.updateProfile {
            when (band) {
                "bass" -> it.copy(preferredBass = value)
                "mid" -> it.copy(preferredMid = value)
                else -> it.copy(preferredTreble = value)
            }
        }
        val method = when (band) {
            "bass" -> "audiosettings.setBass"
            "mid" -> "audiosettings.setMid"
            else -> "audiosettings.setTreble"
        }
        manager.sendSimpleCommand(method, buildJsonObject { put("step", value) })
    }

    fun sendMediaAction(action: String) {
        if (savedProfile.value.viewOnlyMode) return
        manager.sendSimpleCommand("media.$action")
    }

    fun sendTunerAction(action: String, params: JsonObject? = null) {
        if (savedProfile.value.viewOnlyMode) return
        manager.sendSimpleCommand("tuner.$action", params)
    }

    fun sendClimateAction(method: String, params: JsonObject? = null) {
        if (!canControlClimate()) return
        manager.sendSimpleCommand("vehicleinfo.$method", params)
    }

    fun setAmbientStatus(enabled: Boolean) {
        if (!canControlAmbient()) return
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(enabled = enabled)) }
        repo.updateProfile { it.copy(preferredAmbientEnabled = enabled) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightStatus", buildJsonObject { put("status", enabled) })
    }

    fun setAmbientBrightness(step: Int) {
        if (!canControlAmbient()) return
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(brightness = step)) }
        repo.updateProfile { it.copy(preferredAmbientBrightness = step) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightBrightness", buildJsonObject { put("step", step) })
    }

    fun setAmbientColor(colorHex: String) {
        if (!canControlAmbient()) return
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(color = colorHex)) }
        repo.updateProfile { it.copy(preferredAmbientColor = colorHex) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightColor", buildJsonObject { put("color", colorHex) })
    }

    fun updateControlSettings(
        viewOnlyMode: Boolean? = null,
        allowVolumeControl: Boolean? = null,
        allowClimateControl: Boolean? = null,
        allowAmbientControl: Boolean? = null
    ) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(
                viewOnlyMode = viewOnlyMode ?: prev.viewOnlyMode,
                allowVolumeControl = allowVolumeControl ?: prev.allowVolumeControl,
                allowClimateControl = allowClimateControl ?: prev.allowClimateControl,
                allowAmbientControl = allowAmbientControl ?: prev.allowAmbientControl
            )
        }
    }

    fun updateCarAvatarSettings(override: String? = null, displayName: String? = null) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(
                carAvatarOverride = override ?: prev.carAvatarOverride,
                carDisplayName = displayName ?: prev.carDisplayName
            )
        }
    }

    fun selectMarutiModel(modelId: String) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(
                selectedMarutiModelId = modelId,
                hasConfirmedCarAvatar = modelId.isNotBlank()
            )
        }
    }

    fun resetToAutoDetectCar() {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(
                selectedMarutiModelId = "",
                carAvatarOverride = "auto",
                hasConfirmedCarAvatar = false
            )
        }
    }

    private fun canControlVolume(): Boolean {
        val p = savedProfile.value
        return !p.viewOnlyMode && p.allowVolumeControl
    }

    private fun canControlClimate(): Boolean {
        val p = savedProfile.value
        return !p.viewOnlyMode && p.allowClimateControl
    }

    private fun canControlAmbient(): Boolean {
        val p = savedProfile.value
        return !p.viewOnlyMode && p.allowAmbientControl
    }

    fun updateSyncToggles(
        autoSync: Boolean? = null,
        autoPush: Boolean? = null,
        autoTelemetry: Boolean? = null
    ) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(
                autoSyncOnConnect = autoSync ?: prev.autoSyncOnConnect,
                autoPushSavedAudioOnConnect = autoPush ?: prev.autoPushSavedAudioOnConnect,
                autoStartTelemetryStream = autoTelemetry ?: prev.autoStartTelemetryStream
            )
        }
    }

    fun sendCustomRpc(method: String, rawParamsJson: String) {
        val cleanMethod = method.trim()
        if (cleanMethod.isEmpty()) return
        val paramsObj = if (rawParamsJson.isBlank()) {
            null
        } else {
            runCatching { jsonParser.parseToJsonElement(rawParamsJson).jsonObject }.getOrNull()
        }
        manager.sendSimpleCommand(cleanMethod, paramsObj)
    }
}
