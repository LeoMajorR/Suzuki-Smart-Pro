package com.smartplay.pronext

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.bluetooth.SmartPlayService
import com.smartplay.pronext.data.CarSnapshot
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

    fun setVolume(volume: Int) {
        repo.updateSnapshot { it.copy(audio = it.audio.copy(volume = volume)) }
        repo.updateProfile { it.copy(preferredVolume = volume) }
        manager.sendSimpleCommand("common.setVolume", buildJsonObject { put("volume", volume) })
    }

    fun toggleMute(muted: Boolean) {
        repo.updateSnapshot { it.copy(audio = it.audio.copy(muted = muted)) }
        manager.sendSimpleCommand("common.setMuteStatus", buildJsonObject { put("status", muted) })
    }

    fun changeSource(source: String) {
        repo.updateSnapshot { it.copy(audio = it.audio.copy(currentSource = source)) }
        repo.updateProfile { it.copy(preferredSource = source) }
        manager.sendSimpleCommand("common.changeAudioSource", buildJsonObject { put("source", source) })
    }

    fun selectEqPreset(preset: String) {
        repo.updateSnapshot { it.copy(audio = it.audio.copy(eqPreset = preset)) }
        repo.updateProfile { it.copy(preferredEqPreset = preset) }
        manager.sendSimpleCommand("audiosettings.selectEqualizerPreset", buildJsonObject { put("preset", preset) })
    }

    fun setTone(band: String, value: Int) {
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
        manager.sendSimpleCommand("media.$action")
    }

    fun sendTunerAction(action: String, params: JsonObject? = null) {
        manager.sendSimpleCommand("tuner.$action", params)
    }

    fun sendClimateAction(method: String, params: JsonObject? = null) {
        manager.sendSimpleCommand("vehicleinfo.$method", params)
    }

    fun setAmbientStatus(enabled: Boolean) {
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(enabled = enabled)) }
        repo.updateProfile { it.copy(preferredAmbientEnabled = enabled) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightStatus", buildJsonObject { put("status", enabled) })
    }

    fun setAmbientBrightness(step: Int) {
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(brightness = step)) }
        repo.updateProfile { it.copy(preferredAmbientBrightness = step) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightBrightness", buildJsonObject { put("step", step) })
    }

    fun setAmbientColor(colorHex: String) {
        repo.updateSnapshot { it.copy(ambientLight = it.ambientLight.copy(color = colorHex)) }
        repo.updateProfile { it.copy(preferredAmbientColor = colorHex) }
        manager.sendSimpleCommand("vehicleinfo.changeAmbientLightColor", buildJsonObject { put("color", colorHex) })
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
