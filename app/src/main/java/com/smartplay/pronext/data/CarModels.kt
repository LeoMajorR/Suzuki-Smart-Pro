package com.smartplay.pronext.data

import kotlinx.serialization.Serializable

@Serializable
data class TpmsState(
    val unit: String = "psi",
    val frontLeft: String = "--",
    val frontRight: String = "--",
    val rearLeft: String = "--",
    val rearRight: String = "--",
    val carType: String = "",
    val carColor: String = ""
)

@Serializable
data class ClimateState(
    val acSwitch: Boolean = false,
    val autoMode: Boolean = false,
    val climateControlMode: String = "--",
    val temperature: String = "--",
    val fanSpeed: Int = 0,
    val freshAir: Boolean = false
)

@Serializable
data class AmbientLightState(
    val enabled: Boolean = false,
    val colorAvailable: Boolean = false,
    val brightness: Int = 50,
    val color: String = "#00D2FF"
)

@Serializable
data class MediaState(
    val title: String = "No Track",
    val artist: String = "Connect to SmartPlay Pro",
    val album: String = "",
    val isPlaying: Boolean = false,
    val positionSec: Int = 0,
    val durationSec: Int = 0,
    val repeatMode: String = "--",
    val shuffleMode: String = "--"
)

@Serializable
data class TunerState(
    val band: String = "FM",
    val frequency: String = "--",
    val unit: String = "MHz",
    val stationText: String = "",
    val preset: Int = -1,
    val presets: List<String> = emptyList()
)

@Serializable
data class TelemetryState(
    val drivingRange: String = "--",
    val drivingRangeUnit: String = "km",
    val avgEfficiency: String = "--",
    val instantEfficiency: String = "--",
    val efficiencyUnit: String = "km/L",
    val ecoScore: String = "--",
    val averageSpeed: String = "--",
    val drivingTime: String = "--",
    val tripMileage: String = "--",
    val wirelessChargingStatus: String = "--",
    val wirelessChargingActive: Boolean = false,
    val tpms: TpmsState = TpmsState()
)

@Serializable
data class AudioState(
    val volume: Int = 10,
    val maxVolume: Int = 30,
    val muted: Boolean = false,
    val currentSource: String = "fm",
    val availableSources: List<String> = listOf("fm", "am", "bluetooth", "usb", "avoff"),
    val eqPreset: String = "Flat",
    val availableEqPresets: List<String> = listOf("Flat", "Rock", "Jazz", "Pop", "Classical", "Custom"),
    val bass: Int = 0,
    val mid: Int = 0,
    val treble: Int = 0,
    val balance: Int = 0,
    val fader: Int = 0
)

@Serializable
data class VehicleAlertItem(
    val type: String,
    val active: Boolean,
    val detail: String = ""
)

@Serializable
data class CarSnapshot(
    val pairedDeviceName: String = "",
    val pairedDeviceMac: String = "",
    val lastSyncedAtMs: Long = 0L,
    val deviceStatus: String = "Disconnected",
    val audio: AudioState = AudioState(),
    val telemetry: TelemetryState = TelemetryState(),
    val climate: ClimateState = ClimateState(),
    val ambientLight: AmbientLightState = AmbientLightState(),
    val media: MediaState = MediaState(),
    val tuner: TunerState = TunerState(),
    val alerts: List<VehicleAlertItem> = emptyList()
)

@Serializable
data class SavedSyncProfile(
    val autoSyncOnConnect: Boolean = true,
    val autoPushSavedAudioOnConnect: Boolean = false,
    val autoStartTelemetryStream: Boolean = true,
    val preferredVolume: Int = 12,
    val preferredSource: String = "bluetooth",
    val preferredEqPreset: String = "Flat",
    val preferredBass: Int = 2,
    val preferredMid: Int = 0,
    val preferredTreble: Int = 2,
    val preferredAmbientEnabled: Boolean = true,
    val preferredAmbientBrightness: Int = 70,
    val preferredAmbientColor: String = "#00D2FF",
    val hasPendingLocalEdits: Boolean = false,
    val lastSavedLocallyAtMs: Long = 0L
)
