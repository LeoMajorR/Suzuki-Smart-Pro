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
    val shuffleMode: String = "--",
    val browsePath: String = "",
    val browseItems: List<String> = emptyList()
)

@Serializable
data class TunerState(
    val band: String = "FM",
    val frequency: String = "--",
    val unit: String = "MHz",
    val stationText: String = "",
    val preset: Int = -1,
    val presets: List<String> = emptyList(),
    val stationList: List<String> = emptyList(),
    val isAutoStoring: Boolean = false
)

@Serializable
data class EnergyFlowState(
    val available: Boolean = false,
    val engineToWheels: Boolean = false,
    val engineToBattery: Boolean = false,
    val batteryToMotor: Boolean = false,
    val motorToWheels: Boolean = false,
    val regenToBattery: Boolean = false,
    val batteryLevel: Int = -1,
    val hybridMode: String = "--"
)

@Serializable
data class HistoryEntry(
    val label: String,
    val value: Double,
    val unit: String = "",
    val timestampMs: Long = 0L
)

@Serializable
data class TripHistoryState(
    val efficiencyPerTrip: List<HistoryEntry> = emptyList(),
    val efficiencyPerRefuel: List<HistoryEntry> = emptyList(),
    val ecoScorePerTrip: List<HistoryEntry> = emptyList(),
    val ecoScorePerRefuel: List<HistoryEntry> = emptyList(),
    val avgSpeedHistory: List<HistoryEntry> = emptyList()
)

@Serializable
data class ProDspState(
    val customEqBands: List<Int> = List(13) { 0 },
    val surroundSense: Boolean = false,
    val bassExciter: Boolean = false,
    val agc: Boolean = false,
    val soundRestorer: Boolean = false,
    val ambience: Boolean = false,
    val volumeSmoother: Boolean = false,
    val focusMode: String = "All"
)

@Serializable
data class VehicleSettingsState(
    val speedLimitEnabled: Boolean = false,
    val speedLimitValue: Int = 80,
    val speedLimitType: String = "Chime",
    val lowFuelAlert: Boolean = true,
    val lowCngAlert: Boolean = true,
    val doorAjarAlert: Boolean = true,
    val tpmsAlert: Boolean = true,
    val freezeRoadAlert: Boolean = true,
    val alertVoicePrompts: Boolean = true,
    val displayOn: Boolean = true
)

@Serializable
data class CanSignalSample(
    val canId: String,
    val startByte: Int = 0,
    val startBit: Int = 0,
    val data: String,
    val timestampMs: Long = 0L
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
data class DeviceInfoState(
    val model: String = "",
    val partNo: String = "",
    val softwareVersion: String = "",
    val carType: String = "",
    val colorTheme: String = "",
    val soundSystem: String = "",
    val seatLayout: String = "",
    val acAvailable: Boolean = false,
    val premiumSoundAvailable: Boolean = false,
    val supportedWidgets: List<String> = emptyList()
)

@Serializable
data class CarSnapshot(
    val pairedDeviceName: String = "",
    val pairedDeviceMac: String = "",
    val lastSyncedAtMs: Long = 0L,
    val deviceStatus: String = "Disconnected",
    val deviceInfo: DeviceInfoState = DeviceInfoState(),
    val audio: AudioState = AudioState(),
    val proDsp: ProDspState = ProDspState(),
    val telemetry: TelemetryState = TelemetryState(),
    val energyFlow: EnergyFlowState = EnergyFlowState(),
    val history: TripHistoryState = TripHistoryState(),
    val climate: ClimateState = ClimateState(),
    val ambientLight: AmbientLightState = AmbientLightState(),
    val media: MediaState = MediaState(),
    val tuner: TunerState = TunerState(),
    val vehicleSettings: VehicleSettingsState = VehicleSettingsState(),
    val alerts: List<VehicleAlertItem> = emptyList(),
    val canSamples: List<CanSignalSample> = emptyList()
)

val EQ_BAND_LABELS = listOf(
    "16", "32", "63", "125", "250", "500", "1k", "2k", "4k", "5.6k", "8k", "11k", "16k"
)

fun CarSnapshot.hasOpenDoorAlert(): Boolean {
    return alerts.any { it.active && it.type.contains("door", ignoreCase = true) }
}

fun CarSnapshot.hasSeatbeltAlert(): Boolean {
    return alerts.any { it.active && (it.type.contains("belt", ignoreCase = true) || it.detail.contains("belt", ignoreCase = true)) }
}

fun CarSnapshot.activeDoorLocations(): Set<String> {
    val result = mutableSetOf<String>()
    for (a in alerts) {
        if (!a.active) continue
        val text = "${a.type} ${a.detail}".lowercase()
        if (!text.contains("door") && !text.contains("hood") && !text.contains("boot") && !text.contains("trunk")) continue
        when {
            text.contains("front") && text.contains("left") || text.contains("driver") || text.contains("fl") -> result.add("FL")
            text.contains("front") && text.contains("right") || text.contains("pass") || text.contains("fr") -> result.add("FR")
            text.contains("rear") && text.contains("left") || text.contains("rl") -> result.add("RL")
            text.contains("rear") && text.contains("right") || text.contains("rr") -> result.add("RR")
            text.contains("hood") || text.contains("bonnet") -> result.add("HOOD")
            text.contains("boot") || text.contains("trunk") || text.contains("tail") -> result.add("BOOT")
            else -> result.add("DOOR")
        }
    }
    return result
}

@Serializable
data class SavedSyncProfile(
    val autoSyncOnConnect: Boolean = true,
    val autoPushSavedAudioOnConnect: Boolean = false,
    val autoStartTelemetryStream: Boolean = true,
    val viewOnlyMode: Boolean = true,
    val allowVolumeControl: Boolean = false,
    val allowClimateControl: Boolean = false,
    val allowAmbientControl: Boolean = false,
    val carAvatarOverride: String = "auto", // auto | hatchback | suv | sedan | mpv
    val selectedMarutiModelId: String = "", // baleno | fronx | grand_vitara | jimny | xl6 | swift | dzire | brezza | ertiga
    val hasConfirmedCarAvatar: Boolean = false,
    val hasCompletedTutorial: Boolean = false,
    val tpmsDisplayMode: String = "auto", // auto | hide | show
    val customCarPhotoPath: String = "",
    val carDisplayName: String = "",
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
