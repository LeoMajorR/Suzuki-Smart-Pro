package com.smartplay.pronext.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.math.BigDecimal

/**
 * Decodes Maruti Suzuki SmartPlay Pro JSON-RPC notification/result payloads
 * into [CarSnapshot], supporting `normalizedvalue` + `decimalplaces` structs,
 * `hour`/`min`/`sec` durations, nested wheel objects, and scalar values.
 */
object TelemetryJsonParser {

    fun applyIncomingRpc(
        snap: CarSnapshot,
        method: String,
        p: JsonObject,
        nowMs: Long = System.currentTimeMillis()
    ): CarSnapshot {
        return when (method) {
            "common.onVolume" -> {
                val cfgObj = p["config"] as? JsonObject
                val maxVol = cfgObj?.flexInt("max") ?: snap.audio.maxVolume
                snap.copy(
                    lastSyncedAtMs = nowMs,
                    audio = snap.audio.copy(
                        volume = p.flexInt("volume", "value", "level") ?: snap.audio.volume,
                        maxVolume = maxVol.coerceAtLeast(1)
                    )
                )
            }
            "common.onMuteStatus" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(
                    muted = p.flexBool("status", "mute", "value") ?: snap.audio.muted
                )
            )
            "common.onCurrentAudioSource" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(
                    currentSource = p.flexStr("source", "value") ?: snap.audio.currentSource
                )
            )
            "common.onAudioSourceList" -> {
                val arr = p["list"] as? JsonArray
                val list = arr?.mapNotNull { el ->
                    when (el) {
                        is JsonObject -> el.flexStr("source", "name")
                        else -> el.asText()
                    }
                }?.distinct().orEmpty().ifEmpty { snap.audio.availableSources }
                snap.copy(lastSyncedAtMs = nowMs, audio = snap.audio.copy(availableSources = list))
            }
            "common.onDeviceStatus" -> {
                val powerObj = p["power"] as? JsonObject
                val displayObj = p["display"] as? JsonObject
                val statusText = when {
                    powerObj != null || displayObj != null -> {
                        val pwr = if (powerObj?.flexBool("status") == true) "Power ON" else "Standby"
                        val disp = if (displayObj?.flexBool("status") == true) "Display ON" else "Display OFF"
                        "$pwr • $disp"
                    }
                    else -> p.flexStr("status", "state") ?: "Ready"
                }
                snap.copy(lastSyncedAtMs = nowMs, deviceStatus = statusText)
            }
            "vehicleinfo.onDeviceInfo" -> {
                val carType = p.flexStr("cartype") ?: snap.deviceInfo.carType
                val colorTheme = p.flexStr("colortheme") ?: snap.deviceInfo.colorTheme
                snap.copy(
                    lastSyncedAtMs = nowMs,
                    deviceInfo = snap.deviceInfo.copy(
                        model = p.flexStr("model") ?: snap.deviceInfo.model,
                        partNo = p.flexStr("partno") ?: snap.deviceInfo.partNo,
                        softwareVersion = p.flexStr("softwareversion") ?: snap.deviceInfo.softwareVersion,
                        carType = carType,
                        colorTheme = colorTheme,
                        soundSystem = p.flexStr("soundsystem") ?: snap.deviceInfo.soundSystem,
                        seatLayout = p.flexStr("seatlayout") ?: snap.deviceInfo.seatLayout,
                        acAvailable = p.flexBool("acavailable") ?: snap.deviceInfo.acAvailable,
                        premiumSoundAvailable = p.flexBool("premiumsoundavailable")
                            ?: snap.deviceInfo.premiumSoundAvailable
                    ),
                    telemetry = snap.telemetry.copy(
                        tpms = snap.telemetry.tpms.copy(
                            carType = snap.telemetry.tpms.carType.ifBlank { carType },
                            carColor = snap.telemetry.tpms.carColor.ifBlank { colorTheme }
                        )
                    )
                )
            }
            "media.onTrackInfo" -> snap.copy(
                lastSyncedAtMs = nowMs,
                media = snap.media.copy(
                    title = p.flexStr("title", "track", "name") ?: snap.media.title,
                    artist = p.flexStr("artist") ?: snap.media.artist,
                    album = p.flexStr("album") ?: snap.media.album,
                    durationSec = p.flexInt("duration") ?: snap.media.durationSec
                )
            )
            "media.onPlaybackPosition" -> snap.copy(
                lastSyncedAtMs = nowMs,
                media = snap.media.copy(
                    positionSec = p.flexInt("position") ?: snap.media.positionSec,
                    durationSec = p.flexInt("duration") ?: snap.media.durationSec
                )
            )
            "media.onPlay" -> snap.copy(lastSyncedAtMs = nowMs, media = snap.media.copy(isPlaying = true))
            "media.onPause" -> snap.copy(lastSyncedAtMs = nowMs, media = snap.media.copy(isPlaying = false))
            "media.onRepeatMode" -> snap.copy(
                lastSyncedAtMs = nowMs,
                media = snap.media.copy(repeatMode = p.flexStr("mode") ?: snap.media.repeatMode)
            )
            "media.onShuffleMode" -> snap.copy(
                lastSyncedAtMs = nowMs,
                media = snap.media.copy(shuffleMode = p.flexStr("mode") ?: snap.media.shuffleMode)
            )
            "tuner.onCurrentStationInfo" -> snap.copy(
                lastSyncedAtMs = nowMs,
                tuner = snap.tuner.copy(
                    frequency = p.flexStr("frequency") ?: snap.tuner.frequency,
                    unit = p.flexStr("unit") ?: snap.tuner.unit,
                    stationText = p.flexStr("text", "service") ?: snap.tuner.stationText
                )
            )
            "tuner.onPresetList" -> {
                val presets = (p["presets"] as? JsonArray)?.mapNotNull { el ->
                    (el as? JsonObject)?.let { it.flexStr("frequency", "preset") } ?: el.asText()
                } ?: snap.tuner.presets
                snap.copy(lastSyncedAtMs = nowMs, tuner = snap.tuner.copy(presets = presets))
            }
            "tuner.onSelectedPreset" -> snap.copy(
                lastSyncedAtMs = nowMs,
                tuner = snap.tuner.copy(preset = p.flexInt("preset", "slot") ?: snap.tuner.preset)
            )
            "vehicleinfo.onTPMSInformation" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    tpms = snap.telemetry.tpms.copy(
                        unit = p.flexStr("unit") ?: snap.telemetry.tpms.unit,
                        carType = p.flexStr("cartype") ?: snap.telemetry.tpms.carType,
                        carColor = p.flexStr("carcolor") ?: snap.telemetry.tpms.carColor,
                        frontLeft = p.flexStr("frontleftwheel") ?: snap.telemetry.tpms.frontLeft,
                        frontRight = p.flexStr("frontrightwheel") ?: snap.telemetry.tpms.frontRight,
                        rearLeft = p.flexStr("rearleftwheel") ?: snap.telemetry.tpms.rearLeft,
                        rearRight = p.flexStr("rearrightwheel") ?: snap.telemetry.tpms.rearRight
                    )
                )
            )
            "vehicleinfo.onACPAGEInformation" -> snap.copy(
                lastSyncedAtMs = nowMs,
                climate = snap.climate.copy(
                    acSwitch = p.flexBool("switchstatus", "climateacstatus") ?: snap.climate.acSwitch,
                    autoMode = p.flexBool("status") ?: snap.climate.autoMode,
                    freshAir = p.flexBool("airintakestatus") ?: snap.climate.freshAir,
                    temperature = p.flexStr("temperature") ?: snap.climate.temperature,
                    fanSpeed = p.flexInt("fanvalue") ?: snap.climate.fanSpeed,
                    climateControlMode = p.flexStr("climatecontrolmode") ?: snap.climate.climateControlMode
                )
            )
            "vehicleinfo.onAmbientLightInfo" -> snap.copy(
                lastSyncedAtMs = nowMs,
                ambientLight = snap.ambientLight.copy(
                    enabled = p.flexBool("status") ?: snap.ambientLight.enabled,
                    colorAvailable = p.flexBool("coloravailable") ?: snap.ambientLight.colorAvailable,
                    brightness = p.flexInt("brightness", "step") ?: snap.ambientLight.brightness,
                    color = p.flexStr("color") ?: snap.ambientLight.color
                )
            )
            "vehicleinfo.onDrivingRange" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    drivingRange = p.flexStr("value", "level", "range", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.drivingRange,
                    drivingRangeUnit = p.flexStr("unit") ?: snap.telemetry.drivingRangeUnit
                )
            )
            "vehicleinfo.onAverageEnergyEfficiency" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    avgEfficiency = p.flexStr("value", "level", "efficiency", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.avgEfficiency,
                    efficiencyUnit = p.flexStr("unit") ?: snap.telemetry.efficiencyUnit
                )
            )
            "vehicleinfo.onInstantaneousEnergyEfficiency" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    instantEfficiency = p.flexStr("value", "level", "efficiency", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.instantEfficiency
                )
            )
            "vehicleinfo.onEcoScore" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    ecoScore = p.flexStr("level", "value", "score", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.ecoScore
                )
            )
            "vehicleinfo.onAverageSpeed" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    averageSpeed = p.flexStr("value", "level", "speed", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.averageSpeed
                )
            )
            "vehicleinfo.onDrivingTime" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    drivingTime = formatDuration(p)
                        ?: p.flexStr("value", "level", "time", "val", "data")
                        ?: snap.telemetry.drivingTime
                )
            )
            "vehicleinfo.onOneDrivingMileage" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    tripMileage = p.flexStr("value", "level", "mileage", "val", "data")
                        ?: formatNormalizedValue(p)
                        ?: snap.telemetry.tripMileage
                )
            )
            "vehicleinfo.onWirelessChargingStatus", "vehicleinfo.onWirelessChargingInfo" -> snap.copy(
                lastSyncedAtMs = nowMs,
                telemetry = snap.telemetry.copy(
                    wirelessChargingActive = p.flexBool("status") ?: snap.telemetry.wirelessChargingActive,
                    wirelessChargingStatus = p.flexStr("chargingstatus", "content", "status")
                        ?: snap.telemetry.wirelessChargingStatus
                )
            )
            "vehicleinfo.onAlertList" -> {
                val items = (p["list"] as? JsonArray)?.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    VehicleAlertItem(
                        type = o.flexStr("type") ?: "Alert",
                        active = o.flexBool("active") ?: true,
                        detail = o.flexStr("detail").orEmpty()
                    )
                } ?: snap.alerts
                snap.copy(lastSyncedAtMs = nowMs, alerts = items)
            }
            "vehicleinfo.onAlert" -> {
                val type = p.flexStr("type") ?: "Alert"
                val active = p.flexBool("active") ?: true
                val detail = p.flexStr("detail").orEmpty()
                val filtered = snap.alerts.filterNot { it.type == type }
                val updated = if (active) listOf(VehicleAlertItem(type, true, detail)) + filtered else filtered
                snap.copy(lastSyncedAtMs = nowMs, alerts = updated)
            }
            "audiosettings.onEqualizerPreset" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(eqPreset = p.flexStr("preset") ?: snap.audio.eqPreset)
            )
            "audiosettings.onAvailableEqualizerPresetList" -> {
                val presets = p.strList("list").ifEmpty { snap.audio.availableEqPresets }
                snap.copy(lastSyncedAtMs = nowMs, audio = snap.audio.copy(availableEqPresets = presets))
            }
            "audiosettings.onBass", "audiosettings.requestBass" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(bass = p.flexInt("step", "bass", "value") ?: snap.audio.bass)
            )
            "audiosettings.onMid", "audiosettings.requestMid" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(mid = p.flexInt("step", "mid", "value") ?: snap.audio.mid)
            )
            "audiosettings.onTreble", "audiosettings.requestTreble" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(treble = p.flexInt("step", "treble", "value") ?: snap.audio.treble)
            )
            "audiosettings.onBalanceFader" -> snap.copy(
                lastSyncedAtMs = nowMs,
                audio = snap.audio.copy(
                    balance = p.flexInt("balance") ?: snap.audio.balance,
                    fader = p.flexInt("fader") ?: snap.audio.fader
                )
            )
            else -> snap
        }
    }

    internal fun formatNormalizedValue(obj: JsonObject): String? {
        val rawEl = obj["normalizedvalue"] ?: obj["normalizedValue"] ?: return null
        val prim = rawEl as? JsonPrimitive ?: return null
        val dec = (obj["decimalplaces"] ?: obj["decimalPlaces"])
            ?.let { (it as? JsonPrimitive)?.intOrNull }
            ?.coerceIn(0, 6)
            ?: 0

        val asLong = prim.longOrNull
        if (asLong != null) {
            return BigDecimal.valueOf(asLong, dec).toPlainString()
        }
        val asText = prim.content.trim()
        if (asText.isEmpty() || asText.equals("null", ignoreCase = true)) return null
        return runCatching {
            BigDecimal(asText).movePointLeft(dec).toPlainString()
        }.getOrElse { asText }
    }

    internal fun formatDuration(obj: JsonObject): String? {
        val h = obj.flexInt("hour", "hr")
        val m = obj.flexInt("min", "minute", "minutes")
        val s = obj.flexInt("sec", "second", "seconds")
        if (h == null && m == null && s == null) return null
        return if (s != null) {
            "%02d:%02d:%02d".format(h ?: 0, m ?: 0, s)
        } else {
            "%02d:%02d".format(h ?: 0, m ?: 0)
        }
    }

    private fun JsonObject.flexStr(vararg keys: String, depth: Int = 0): String? {
        if (depth > 4) return null
        for (k in keys) {
            val el = this[k] ?: continue
            val direct = el.asText()
            if (direct != null) return direct
            if (el is JsonObject) {
                formatNormalizedValue(el)?.let { return it }
                formatDuration(el)?.let { return it }
                val nested = el.flexStr(
                    "value", "pressure", "level", "val", "data", "status", "text",
                    depth = depth + 1
                )
                if (nested != null) return nested
            }
        }
        return null
    }

    private fun JsonObject.flexInt(vararg keys: String, depth: Int = 0): Int? {
        if (depth > 4) return null
        for (k in keys) {
            val el = this[k] ?: continue
            when (el) {
                is JsonPrimitive -> {
                    val v = el.intOrNull ?: el.doubleOrNull?.toInt()
                    if (v != null) return v
                }
                is JsonObject -> {
                    val v = el.flexInt("value", "level", "val", "step", "pressure", depth = depth + 1)
                    if (v != null) return v
                }
                else -> Unit
            }
        }
        return null
    }

    private fun JsonObject.flexBool(vararg keys: String, depth: Int = 0): Boolean? {
        if (depth > 4) return null
        for (k in keys) {
            val el = this[k] ?: continue
            when (el) {
                is JsonPrimitive -> {
                    val v = el.booleanOrNull
                    if (v != null) return v
                }
                is JsonObject -> {
                    val v = el.flexBool("status", "active", "value", "enabled", depth = depth + 1)
                    if (v != null) return v
                }
                else -> Unit
            }
        }
        return null
    }

    private fun JsonObject.strList(key: String): List<String> {
        val arr = this[key] as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.asText() }
    }

    private fun JsonElement.asText(): String? {
        val p = this as? JsonPrimitive ?: return null
        val c = p.content
        if (c.isEmpty() || c.equals("null", ignoreCase = true)) return null
        return c
    }
}
