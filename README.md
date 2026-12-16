# SmartPlay Pro Next

A fast, modern, offline-capable **native Kotlin + Jetpack Compose** replacement app for the stock **Maruti Suzuki SmartPlay Pro** Android remote & telemetry app (`com.msil.infotainment.da.remotecontrol`), built by reverse-engineering the Bluetooth RFCOMM/SPP OSP framing protocol and JSON-RPC 2.0 interface.

> **Project Status:** Compiled, R8-shrunk, release-signed APK built (`v1.0.0`, `com.smartplay.pronext`) with unit-tested OSP framing (`OspCodecTest`). Live vehicle testing requires sideloading on an Android phone paired with a Maruti Suzuki SmartPlay Pro head unit.

---

## Why Replace the Stock App?

The stock Flutter-based SmartPlay Pro app frequently drops its Bluetooth connection on modern Android versions and suffers from UI lag caused by cross-language platform channel hops and uncached state.

**SmartPlay Pro Next** replaces the entire stack with native Android Kotlin:
- **`connectedDevice` Foreground Service** (`SmartPlayService`) that stays alive reliably in the background and listens on the Maruti RFCOMM SDP record (`"BluetoothService"`, UUID `5bbd4330-e504-4f5a-a4aa-e1f3652053b9`).
- **Zero-lag Material 3 Dark Cockpit UI** built in Jetpack Compose.
- **Local `DataStore` Persistence + Bidirectional Car Sync** so your last-synced vehicle telemetry stays visible offline and your saved audio/ambient settings can be pushed back to the car.

---

## Current Implemented Features (`v1.0.0`)

### 1. Stable Bluetooth RFCOMM Service & OSP Protocol Engine
- **OSP Binary Framing (`OspCodec` & `OspDeframer`):** Exact 12-byte Big-Endian `0xDECAFFCE` magic header, payload length, two's-complement 32-bit word checksum (`(-sum32(words)) mod 2^32`), 4-byte zero padding, and chunk-resynchronizing streaming deframer.
- **JSON-RPC 2.0 Engine (`JsonRpcEngine`):** Request/response ID correlation with timeouts, asynchronous head-unit notification stream, and live wire packet logging.
- **Resilient Socket Pipeline (`SmartPlayManager`, `BluetoothAclReceiver`):** Serialized coroutine `Channel` TX writer, `8192`-byte RX read loop, and automatic ACL connect/disconnect handling.

### 2. Local Persistence & Bidirectional Car Sync
- **Vehicle Telemetry Cache (`CarSnapshot` in Jetpack `DataStore`):** Saves paired head-unit name/MAC, last-synced timestamp, fuel/range/efficiency/eco-score/average-speed/driving-time telemetry, TPMS wheel pressures, climate state, audio/media/tuner state, ambient light state, wireless charging status, and vehicle alerts locally.
- **Saved User Profile (`SavedSyncProfile`):** Stores preferred volume, audio source, EQ preset, bass/mid/treble, ambient light toggle/brightness/color, sync toggles (`autoSyncOnConnect`, `autoPushSavedAudioOnConnect`, `autoStartTelemetryStream`), and dirty-edit tracking.
- **Two-Way Sync Actions:**
  - **Pull from Car (`syncWithCar`):** Queries current audio, media, tuner, TPMS, climate, ambient light, wireless charging, alerts, and EQ settings, and subscribes to live telemetry streams.
  - **Push to Car (`pushSavedProfileToCar`):** Applies your saved volume, source, EQ preset, bass/mid/treble, and ambient lighting settings back to the head unit.
  - **Snapshot Car -> Profile & Reset Cache:** Capture live car settings into your reusable local profile or clear cached data.

### 3. Four-Tab Modern Automotive UI
- **Cockpit:** Connection/sync status, driving range, average & instantaneous fuel efficiency, Eco Score, average speed, driving time, trip mileage, wireless charging status, 4-wheel TPMS pressures, climate readout, and vehicle alerts.
- **Media:** Audio source switcher (`fm`, `am`, `bluetooth`, `usb`, `avoff`), playback controls (`Play`/`Pause`/`Next`/`Prev`, Repeat/Shuffle), and radio tuner controls (`Seek -`, `Step -`, `Step +`, `Seek +`, presets `P1`–`P6`).
- **Audio & Cabin:** Live/saved volume slider & mute, EQ preset selector, Bass/Mid/Treble controls, Balance/Fader sliders, and cabin ambient light toggle, brightness, and color selector.
- **Sync & Logs:** Pull/Push sync controls, sync automation toggles, raw **RPC Method / Params JSON** packet tester (`Send Framed Packet`), and live TX/RX/SYS wire inspector.

---

## How It Was Reverse Engineered

Both `classes.dex` (Android RFCOMM/Service bridge) and `libapp.so` (Flutter Dart AOT compiled binary) inside `com.msil.infotainment.da.remotecontrol` v1.3.6 were analyzed to extract:
1. The Bluetooth **server-role RFCOMM listener** (`BluetoothService` / `5bbd4330-e504-4f5a-a4aa-e1f3652053b9`) and ACL broadcast flow.
2. The exact **12-byte Big-Endian `0xDECAFFCE` frame layout** and 32-bit checksum algorithm.
3. The **JSON-RPC 2.0 method and notification schema** across `common.*`, `media.*`, `tuner.*`, `audiosettings.*`, and `vehicleinfo.*`.

For the full technical breakdown (class mappings, binary header diagram, checksum math, and complete extracted RPC catalog), see [docs/REVERSE_ENGINEERING.md](docs/REVERSE_ENGINEERING.md).

---

## Project Structure

```text
app/src/main/java/com/smartplay/pronext/
├── MainActivity.kt                    # Runtime BLUETOOTH_CONNECT & POST_NOTIFICATIONS handling
├── SmartPlayApp.kt                    # Application container
├── SmartPlayViewModel.kt              # UI state & actions bridge
├── bluetooth/
│   ├── BluetoothAclReceiver.kt        # ACL_CONNECTED / ACL_DISCONNECTED broadcast receiver
│   ├── SmartPlayManager.kt            # RFCOMM server, TX/RX loops, auto-sync, RPC state reducer
│   └── SmartPlayService.kt            # Foreground service (connectedDevice)
├── data/
│   ├── CarModels.kt                   # @Serializable telemetry, climate, media, tuner & sync models
│   └── CarStateRepository.kt          # DataStore<Preferences> persistence
├── protocol/
│   ├── OspCodec.kt                    # 0xDECAFFCE framing, checksum & streaming OspDeframer
│   └── JsonRpcEngine.kt               # JSON-RPC 2.0 request correlation & wire logging
└── ui/
    ├── theme/Theme.kt                 # Dark automotive Material 3 palette
    └── SmartPlayScreen.kt             # Cockpit, Media, Audio & Cabin, Sync & Logs tabs
```

---

## Upcoming / Planned Features Roadmap

Many capabilities supported by the Maruti Suzuki head-unit JSON-RPC protocol are already mapped and ready to be built next:

### Visual & Modern UI Upgrades
- [ ] **Custom Car Hero Visuals & Garage Profiles:** Body-style car artwork (`HATCH`, `SUV`, `SEDAN`, `MPV`, `YED` from `cartype`/`carcolor`) plus user-uploaded car photo from phone gallery and multi-car profiles.
- [ ] **Interactive Top-Down Chassis View:** Visual car silhouette showing live 4-wheel TPMS PSI badges, open door highlights (`doorajar`), and seatbelt status (`driverseatbelt` / `passengerseatbelt`).
- [ ] **Animated Radial/Arc Cluster Gauges:** Efficiency, Eco Score, and live ambient-light color-synced dashboard theme.
- [ ] **Landscape / Drive Mode UI & Android Home Widget:** High-contrast dashboard mount layout and glanceable parked Range/TPMS widget.

### Additional Head-Unit Protocol Features
- [ ] **Interactive Auto AC Controls:** Live temperature +/-, fan speed +/-, AC/Auto/Off, and climate mode controls (`vehicleinfo.requestAC`, `requestAutoAC`, `changeTempraturePlus`/`Minus`, `changeFanSpeedPlus`/`Minus`).
- [ ] **Hybrid / EV Energy Flow Visualizer:** Real-time Engine ↔ Motor ↔ Battery ↔ Tire flow (`vehicleinfo.startUpdatingEnergyFlow`).
- [ ] **Trip & Refuel History Charts:** Pull & archive `EnergyEfficiencyHistoryPerTrip`/`PerRefuel`, `ECOScoreHistoryPerTrip`/`PerRefuel`, and `AverageSpeedHistory` into an offline trip journal with export (CSV/JSON).
- [ ] **13-Band Custom EQ & Pro DSP Controls:** Graphic equalizer (`16 Hz`–`16 kHz`), 2D touch Balance/Fader cabin pad, `SurroundSense`, `BassExciter`, `AGC`, `SoundRestorer`, `Ambience`, and `Focus` (Driver/Front/All).
- [ ] **Speed Limit & Alert Settings Sync:** Configure `SpeedLimitAlert` and individual warning toggles (`lowfuel`, `lowcng`, `doorajar`, `tpms`, `freezeroad`, `alertvoiceprompts`).
- [ ] **Full USB Folder Browser, Album Art & Tuner Station Scanner:** Directory browsing (`media.requestListPath`/`requestSubfolder`), track scrubbing, album art transfer (`media.requestImageData`), and full `tuner.startAutoStore` / `requestStationList`.
- [ ] **Display Standby & Raw CAN Signal Monitor:** `common.displayOn`/`displayOff` night toggle and `vehicleinfo.subscribeCANData` diagnostics.

---

## Build & Install Instructions

### Prerequisites
- JDK 17
- Android SDK (`compileSdk` 35, `minSdk` 26)

### Build Debug & Run Unit Tests
```bash
./gradlew testDebugUnitTest assembleDebug
```

### Build Signed Release APK
1. Copy `keystore.properties.example` to `keystore.properties` and point it to your `.jks` keystore (`keystore.properties` and `keystore/` are gitignored).
2. Run:
   ```bash
   ./gradlew testReleaseUnitTest assembleRelease
   ```
   Output APK: `app/build/outputs/apk/release/app-release.apk`.

### Testing on a Paired Phone
1. Ensure your phone is Bluetooth-paired with your Maruti Suzuki SmartPlay Pro head unit.
2. **Force stop** the stock `SmartPlay Pro` app (`com.msil.infotainment.da.remotecontrol`) before testing so both apps do not compete for the same RFCOMM SDP UUID (`5bbd4330-e504-4f5a-a4aa-e1f3652053b9`).
3. Launch **SmartPlay Pro Next**, grant **Nearby devices** (`BLUETOOTH_CONNECT`) and **Notifications** (`POST_NOTIFICATIONS`), and verify incoming connections and packets in **Sync & Logs**.

---

## Disclaimer

This is an independent open-source project created for personal interoperability and stability improvements. All trademarks and brand names (`Maruti Suzuki`, `SmartPlay Pro`) belong to their respective owners. Use responsibly and do not interact with handheld controls while driving.
