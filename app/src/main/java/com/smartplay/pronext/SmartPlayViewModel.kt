package com.smartplay.pronext

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.smartplay.pronext.bluetooth.ConnectionStatus
import com.smartplay.pronext.bluetooth.SmartPlayService
import com.smartplay.pronext.data.CarSnapshot
import com.smartplay.pronext.data.DiagnosticExporter
import com.smartplay.pronext.data.EQ_BAND_LABELS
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

    fun setBalanceFader(balance: Int, fader: Int) {
        if (!canControlVolume()) return
        val b = balance.coerceIn(-10, 10)
        val f = fader.coerceIn(-10, 10)
        repo.updateSnapshot { it.copy(audio = it.audio.copy(balance = b, fader = f)) }
        manager.sendSimpleCommand(
            "audiosettings.setBalanceFader",
            buildJsonObject {
                put("balance", b)
                put("fader", f)
            }
        )
    }

    fun setCustomEqBand(index: Int, step: Int) {
        if (!canControlVolume()) return
        if (index !in EQ_BAND_LABELS.indices) return
        val clamped = step.coerceIn(-10, 10)
        repo.updateSnapshot { snap ->
            val updated = snap.proDsp.customEqBands.toMutableList()
            while (updated.size < 13) updated.add(0)
            updated[index] = clamped
            snap.copy(
                audio = snap.audio.copy(eqPreset = "Custom"),
                proDsp = snap.proDsp.copy(customEqBands = updated)
            )
        }
        manager.sendSimpleCommand(
            "audiosettings.adjustCustomEqualizer",
            buildJsonObject {
                put("band", EQ_BAND_LABELS[index])
                put("step", clamped)
            }
        )
    }

    fun resetCustomEq() {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(proDsp = it.proDsp.copy(customEqBands = List(13) { 0 })) }
        manager.sendSimpleCommand("audiosettings.resetCustomEqualizer")
    }

    fun setDspToggle(setting: String, enabled: Boolean) {
        if (!canControlVolume()) return
        repo.updateSnapshot { snap ->
            val dsp = snap.proDsp
            val updated = when (setting) {
                "surroundSense" -> dsp.copy(surroundSense = enabled)
                "bassExciter" -> dsp.copy(bassExciter = enabled)
                "agc" -> dsp.copy(agc = enabled)
                "soundRestorer" -> dsp.copy(soundRestorer = enabled)
                "ambience" -> dsp.copy(ambience = enabled)
                "volumeSmoother" -> dsp.copy(volumeSmoother = enabled)
                else -> dsp
            }
            snap.copy(proDsp = updated)
        }
        val method = when (setting) {
            "surroundSense" -> "audiosettings.setSurroundSense"
            "bassExciter" -> "audiosettings.setBassExciterSetting"
            "agc" -> "audiosettings.setAGCAutomaticSoundLevelSetting"
            "soundRestorer" -> "audiosettings.setSoundRestorerSetting"
            "ambience" -> "audiosettings.setAmbienceSetting"
            "volumeSmoother" -> "audiosettings.setVolumeSmootherSetting"
            else -> return
        }
        manager.sendSimpleCommand(method, buildJsonObject { put("status", enabled) })
    }

    fun setDspFocus(mode: String) {
        if (!canControlVolume()) return
        repo.updateSnapshot { it.copy(proDsp = it.proDsp.copy(focusMode = mode)) }
        manager.sendSimpleCommand("audiosettings.setFocusSetting", buildJsonObject { put("focus", mode) })
    }

    fun sendMediaBrowse(action: String, folder: String? = null) {
        val params = if (!folder.isNullOrBlank()) buildJsonObject { put("path", folder) } else null
        manager.sendSimpleCommand("media.$action", params)
    }

    fun setSpeedLimitAlert(enabled: Boolean? = null, value: Int? = null, type: String? = null) {
        if (savedProfile.value.viewOnlyMode) return
        repo.updateSnapshot { snap ->
            val vs = snap.vehicleSettings
            snap.copy(
                vehicleSettings = vs.copy(
                    speedLimitEnabled = enabled ?: vs.speedLimitEnabled,
                    speedLimitValue = value ?: vs.speedLimitValue,
                    speedLimitType = type ?: vs.speedLimitType
                )
            )
        }
        enabled?.let {
            manager.sendSimpleCommand("vehicleinfo.changeSpeedLimitAlertStatus", buildJsonObject { put("status", it) })
        }
        value?.let {
            manager.sendSimpleCommand("vehicleinfo.changeSpeedLimitAlertValue", buildJsonObject { put("value", it) })
        }
        type?.let {
            manager.sendSimpleCommand("vehicleinfo.changeSpeedLimitAlertType", buildJsonObject { put("type", it) })
        }
    }

    fun setAlertSetting(type: String, enabled: Boolean) {
        if (savedProfile.value.viewOnlyMode) return
        repo.updateSnapshot { snap ->
            val vs = snap.vehicleSettings
            val updated = when (type) {
                "lowfuel" -> vs.copy(lowFuelAlert = enabled)
                "lowcng" -> vs.copy(lowCngAlert = enabled)
                "doorajar" -> vs.copy(doorAjarAlert = enabled)
                "tpms" -> vs.copy(tpmsAlert = enabled)
                "freezeroad" -> vs.copy(freezeRoadAlert = enabled)
                "alertvoiceprompts" -> vs.copy(alertVoicePrompts = enabled)
                else -> vs
            }
            snap.copy(vehicleSettings = updated)
        }
        manager.sendSimpleCommand(
            "vehicleinfo.changeAlertSetting",
            buildJsonObject {
                put("type", type)
                put("status", enabled)
            }
        )
    }

    fun setDisplayOn(on: Boolean) {
        if (savedProfile.value.viewOnlyMode) return
        repo.updateSnapshot { it.copy(vehicleSettings = it.vehicleSettings.copy(displayOn = on)) }
        manager.sendSimpleCommand(if (on) "common.displayOn" else "common.displayOff")
    }

    fun subscribeCanSignal(canId: String, startByte: Int = 0, startBit: Int = 0, highSpeed: Boolean = false) {
        val clean = canId.trim()
        if (clean.isEmpty()) return
        manager.sendSimpleCommand(
            "vehicleinfo.subscribeCANData",
            buildJsonObject {
                put("canid", clean)
                put("startbyte", startByte)
                put("startbit", startBit)
                put("highspeed", highSpeed)
            }
        )
    }

    fun unsubscribeCanSignal(canId: String) {
        val clean = canId.trim()
        if (clean.isEmpty()) return
        manager.sendSimpleCommand(
            "vehicleinfo.unsubscribeCANData",
            buildJsonObject { put("canid", clean) }
        )
    }

    fun buildHistoryCsvShareIntent(): Intent {
        return DiagnosticExporter.createHistoryCsvShareIntent(app, carSnapshot.value)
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
                hasConfirmedCarAvatar = false,
                customCarPhotoPath = ""
            )
        }
    }

    fun markTutorialCompleted() {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(hasCompletedTutorial = true)
        }
    }

    fun setCustomCarPhotoPath(path: String) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(customCarPhotoPath = path, hasConfirmedCarAvatar = true)
        }
    }

    fun setTpmsDisplayMode(mode: String) {
        repo.updateProfile(markDirty = false) { prev ->
            prev.copy(tpmsDisplayMode = mode)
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
