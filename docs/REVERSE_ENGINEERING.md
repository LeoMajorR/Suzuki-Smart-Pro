# Reverse Engineering Notes: `com.msil.infotainment.da.remotecontrol` (v1.3.6)

This document details how the Maruti Suzuki **SmartPlay Pro** Bluetooth RFCOMM/SPP protocol and architecture were extracted from `com.msil.infotainment.da.remotecontrol` v1.3.6 (`XAPK`) and re-implemented cleanly in native Kotlin (`SmartPlay Pro Next`).

---

## 1. Binary Architecture of the Stock App

Inspection of `com.msil.infotainment.da.remotecontrol_1.3.6.xapk` revealed a hybrid Flutter + Android native architecture:

1. **Android/Dalvik Layer (`classes.dex`):**
   - `MainActivity` launches `NotificationService` (using foreground service startup paths across Android O+, Android 14/15 `PendingIntent`, etc.).
   - `BlueToothConnectReceiver` listens for `android.bluetooth.device.action.ACL_CONNECTED` / `ACL_DISCONNECTED` broadcasts and notifies `NotificationService` / session handler `x2/c`.
   - `x2/a` (`Thread`): **The phone acts as the RFCOMM server, not the client.** It calls:
     ```java
     BluetoothAdapter.listenUsingRfcommWithServiceRecord(
         "BluetoothService",
         UUID.fromString("5bbd4330-e504-4f5a-a4aa-e1f3652053b9")
     );
     ```
     and waits for the car's infotainment head unit to connect.
   - `x2/b` (`Thread`): Reads/writes raw byte streams over the accepted `BluetoothSocket` and forwards chunks across Flutter platform channels (`y2/*`).

2. **Dart AOT Protocol Layer (`lib/arm64-v8a/libapp.so` / `armeabi-v7a`):**
   - Because UI, framing, checksums, and RPC handling all lived inside compiled Dart AOT (`package:osp_flutter` and app Dart code), byte chunks crossed JNI/MethodChannel boundaries repeatedly between Java threads and Dart isolates.
   - Locating the Dart object pool (`PP[...]`) and AOT code disassembly in `libapp.so` exposed both the exact binary framing codec (`OspDeframer` / `frameDataJoin` / `getChecksum`) and the JSON-RPC 2.0 command/notification catalog.

---

## 2. Transport & Binary Framing Protocol (OSP)

All JSON-RPC 2.0 messages travel over the Bluetooth SPP/RFCOMM socket wrapped in a **12-byte Big-Endian binary header** plus a **4-byte-aligned payload**.

### Frame Layout

| Offset | Size | Field | Encoding / Rule |
| :--- | :--- | :--- | :--- |
| `0..3` | 4 B | Magic | Fixed `0xDE 0xCA 0xFF 0xCE` |
| `4..7` | 4 B | Payload Length | Unpadded UTF-8 JSON byte length (`uint32`, Big-Endian) |
| `8..11` | 4 B | Checksum | `uint32` Big-Endian: `(-sum32(words)) mod 2^32` |
| `12..` | `4N` B | Payload | UTF-8 JSON-RPC 2.0 text padded with `0x00` bytes (`zeroPadding`) to a multiple of 4 bytes |

### Checksum Calculation (`getChecksum` / `getFrameDataSumValue`)

1. Zero-pad the UTF-8 JSON payload to `paddedLen = (len + 3) & ~3`.
2. Build the frame buffer with bytes `8..11` temporarily set to `0x00000000`.
3. Treat the entire buffer (`12 + paddedLen` bytes) as consecutive **32-bit unsigned Big-Endian words** and sum them modulo `2^32`.
4. Set bytes `8..11` to `(-sum) mod 2^32` (two's complement negation).
5. On RX, summing every 32-bit Big-Endian word in a valid frame (including the checksum field) equals `0 mod 2^32`.

### Streaming Deframer (`readFrameData`)

Because RFCOMM `InputStream.read()` splits or coalesces frames arbitrarily:
- Scan incoming bytes for `0xDE 0xCA 0xFF 0xCE` (`firstByteCheck`, `otherByteCheck`).
- Keep up to 3 trailing bytes if a partial magic sequence spans socket reads.
- Read `payloadLen` (`getPayloadSize`), validate bounds, compute `paddedLen = (payloadLen + 3) & ~3`, wait until `12 + paddedLen` bytes are buffered, verify checksum, and extract `payloadLen` UTF-8 bytes (`getPayload`).

---

## 3. JSON-RPC 2.0 Command & Notification Catalog

Requests and notifications use standard JSON-RPC 2.0 envelopes (`"jsonrpc": "2.0"`, `"method"`, optional `"params"`, and integer `"id"` for request/response correlation).

### Extracted Namespaces

- **`common.*`**:
  - Requests: `requestDeviceStatus`, `requestVolume`, `setVolume` (`volume`), `requestMuteStatus`, `setMuteStatus` (`status`), `requestAudioSourceList`, `requestCurrentAudioSource`, `changeAudioSource` (`source`), `powerOn`, `powerOff`, `displayOn`, `displayOff`, `echo` / `onEcho`
  - Notifications: `onDeviceStatus`, `onVolume`, `onMuteStatus`, `onAudioSourceList`, `onCurrentAudioSource`
- **`media.*`**:
  - Requests: `requestTrackInfo`, `requestPlaybackStatus`, `play`, `pause`, `next`, `previous`, `startFastForward`/`stopFastForward`, `startRewind`/`stopRewind`, `jump`, `requestRepeatMode`, `nextRepeatMode`, `requestShuffleMode`, `nextShuffleMode`, `startUpdatingPlaybackPosition`/`stopUpdatingPlaybackPosition`, `requestListPath`, `requestSubfolder`, `requestPreviousDirectory`, `requestImageData` (`packageNumber`), `imageTransferUnit`, `imageDisplayed`, `pressPopupButton`, `cancelBlockingUI`
  - Notifications: `onTrackInfo`, `onPlay`, `onPause`, `onPlaybackPosition`, `onRepeatMode`, `onShuffleMode`, `onListPath`, `onImageInfo`, `onBrowseAvailable`, `onStartBlockingUI`, `onBlockingUIEnded`, `onPopup`, `onPopupClosed`, `onImageTransferAbortAck`
- **`tuner.*`**:
  - Requests: `requestCurrentStationInfo`, `seekUp`/`seekDown`, `frequencyUp`/`frequencyDown`, `frequencyUpLongPress`/`frequencyDownLongPress`, `frequencyLongPressBeep`, `stationUp`/`stationDown`, `serviceUp`/`serviceDown`, `requestPresetList`, `setPreset` (`frequency`, `slot`/`page`), `selectStationByPreset`, `requestSelectedPreset`, `changePresetPage` (`page`), `requestStationList`, `startStationListUpdate`/`cancelStationListUpdate`, `selectStationByStationList`, `storePresetByStationList`, `startAutoStore`/`cancelAutoStore`, `requestAutoStoreStatus`, `requestClickAutoStore`, `startstopScanDwellMode`, `requestScanDwellModeStatus`, PTY category seek requests
  - Notifications: `onCurrentStationInfo`, `onPresetList`, `onSelectedPreset`, `onStationList`, `onStartStationListUpdate`, `onStationListUpdateEnded`, `onStationListSelected`, `onStartAutoStore`, `onAutoStoreEnded`, `onAutoStoreStatus`, `onStartScanDwellMode`, `onStopScanDwellMode`, `onScanDwellModeStatus`, PTY notifications
- **`audiosettings.*`**:
  - Requests: `requestBass`/`setBass`, `requestMid`/`setMid`, `requestTreble`/`setTreble`, `resetBassMidTreble`, `requestBalanceFader`/`setBalanceFader` (`position`, `balance`, `fader`), `requestAvailableEqualizerPresetList`, `requestCurrentEqualizerPreset`, `selectEqualizerPreset` (`preset`), `requestCustomEqualizer`/`adjustCustomEqualizer`/`resetCustomEqualizer` (13 bands: `16, 32, 63, 125, 250, 500, 1k, 2k, 4k, 5.6k, 8k, 11k, 16k`), DSP settings (`SurroundSense`, `AGCAutomaticSoundLevelSetting`, `BassExciterSetting`, `AmbienceSetting`, `FocusSetting`, `VolumeSmootherSetting`, `SoundRestorerSetting`)
  - Notifications: matching `on*` events
- **`vehicleinfo.*`**:
  - Climate: `requestACPAGEInformation`, `requestAC`, `requestAutoAC`, `requestAcOFF`, `changeClimateControlMode`, `changeFanSpeedPlus`/`Minus`, `changeTempraturePlus`/`Minus` -> `onACPAGEInformation` (`temperature`, `fanvalue`, `climatecontrolmode`, `switchstatus`, `airintakestatus`, `climateacstatus`, `status`, etc.)
  - TPMS & Body Metadata: `requestTPMSInformation` -> `onTPMSInformation` (`unit`, `cartype`, `carcolor`, `frontleftwheel`, `frontrightwheel`, `rearleftwheel`, `rearrightwheel`)
  - Ambient Lighting: `requestAmbientLightInfo`, `changeAmbientLightStatus`, `changeAmbientLightBrightness`, `changeAmbientLightColor` (`color`) -> `onAmbientLightInfo` (`status`, `coloravailable`, `brightness`, `color`)
  - Telemetry Streams (`startUpdating*` / `stopUpdating*`): `DrivingRange`, `AverageEnergyEfficiency`, `InstantaneousEnergyEfficiency`, `EcoScore`, `AverageSpeed`, `DrivingTime`, `OneDrivingMileage`, `EnergyFlow`, `AverageSpeedHistory`, `WirelessChargingStatus`, `WirelessChargingInfo`
  - History & Dashboard: `requestDashboardList`, `requestEnergyEfficiencyHistoryAvailability`, `request/deleteEnergyEfficiencyHistoryPerTrip`, `request/deleteEnergyEfficiencyHistoryPerRefuel`, `request/deleteECOScoreHistoryPerTrip`, `request/deleteECOScoreHistoryPerRefuel`
  - Speed Limit, Settings & Alerts: `request/changeSpeedLimitAlertStatus`, `changeSpeedLimitAlertValue`, `changeSpeedLimitAlertType`, `request/changeVehicleSetting` (`type`, `option`), `request/changeAlertSetting`, `requestAlertList` -> `onAlertList` / `onAlert` (`level`, `type`, `active`, `clickable`, `detail`), `requestDeviceInfo`, `request/subscribe/unsubscribeCANData` (`canid`, `startbyte`, `startbit`, `highspeed`, `data`)

---

## 4. Vehicle UI Assets Found in Stock APK

Inside `assets/flutter_assets/assets/vehicleinfo/` of the stock APK, Maruti bundles top-down silhouettes and overlays keyed by body type (`HATCH`, `SUV`, `SEDAN`, `MPV`, `YED`):
- `TPMS_hatch.png`, `TPMS_suv.png`, `TPMS_sedan.png`, `TPMS_mpv.png`, `TPMS_YED_black.png`
- Door-open overlays (`opendoor_HATCH.png`, `opendoor_SUV.png`, `opendoor_SEDAN.png`, `opendoor_MPV.png`, `door_hinged_*`, `door_slide_*`)
- Hybrid energy-flow animation sprites (`energy_flow/battery_00..05.png`, `Battery_Motor_Flow1_*`, `Engine2Tire_Flow1_*`)

---

## 5. Why `SmartPlay Pro Next` Is Faster & More Stable

- **Pure Kotlin Coroutines + Native RFCOMM:** Eliminates Flutter engine + Dart AOT + PlatformChannel serialization hops.
- **Immediate Foreground Service Promotion (`connectedDevice`):** `SmartPlayService` calls `startForeground` reliably with `FOREGROUND_SERVICE_CONNECTED_DEVICE` and restarts listening automatically after disconnects.
- **Serialized `Channel` TX Writer + `8192`-byte Streaming Deframer:** Prevents concurrent socket write corruption and properly reassembles fragmented/noisy frames.
- **Offline-First Jetpack `DataStore` Cache:** Vehicle telemetry and user audio/cabin preferences remain available away from the car and can be synced bidirectionally (`Pull from Car` / `Push to Car`).
