# SmartPlay Pro Next

A fast, modern, offline-capable **native Kotlin + Jetpack Compose** replacement app for the stock **Maruti Suzuki SmartPlay Pro** Android remote & telemetry app (`com.msil.infotainment.da.remotecontrol`), built by reverse-engineering the Bluetooth RFCOMM/SPP OSP framing protocol and JSON-RPC 2.0 interface.

> **Project Status:** Compiled, R8-shrunk, release-signed APK built (`v2.4.0`, `com.smartplay.pronext`, `7/7` unit tests passing). Verified on live Bluetooth RFCOMM against a Maruti Suzuki `YTA/B` (`55T0`, SW `0750`, black hatch) head unit; Android Auto, Home Widget, and new telemetry modules await live in-car testing on `v2.4.0`.

---

## Why Replace the Stock App?

The stock Flutter-based SmartPlay Pro app frequently drops its Bluetooth connection on modern Android versions and suffers from UI lag caused by cross-language platform channel hops and uncached state.

**SmartPlay Pro Next** replaces the entire stack with native Android Kotlin:
- **`connectedDevice` Foreground Service** (`SmartPlayService`) that stays alive reliably in the background and listens on the Maruti RFCOMM SDP record (`"BluetoothService"`, UUID `5bbd4330-e504-4f5a-a4aa-e1f3652053b9`).
- **Zero-lag Material 3 Dark Cockpit UI** built in Jetpack Compose.
- **Local `DataStore` Persistence + Bidirectional Car Sync** so your last-synced vehicle telemetry stays visible offline and your saved audio/ambient settings can be pushed back to the car.

---

## Current Implemented Features (`v2.4.0`)

### 1. Stable Bluetooth RFCOMM Service & OSP Protocol Engine
- **OSP Binary Framing (`OspCodec` & `OspDeframer`):** Exact 12-byte Big-Endian `0xDECAFFCE` magic header, payload length, two's-complement 32-bit word checksum (`(-sum32(words)) mod 2^32`), 4-byte zero padding, and chunk-resynchronizing streaming deframer.
- **Fast Non-Blocking Sync & JSON-RPC 2.0 Engine (`JsonRpcEngine`, `SmartPlayManager`):** Always sends `"params": {}` and optional `"id"` on requests/subscriptions, fires all 27 queries + 9 `startUpdating*` streams with `40ms` pacing (~1.5s total, matching Maruti's async `*.on*` notification model), auto-replies to `echo` with `onEcho`, logs `eap.connection`, and triggers a post-boot telemetry refresh when the head unit reports `power.status = true`.
- **Real `YTA/B` + `normalizedvalue` Decoder (`TelemetryJsonParser`):** Decodes `{"normalizedvalue", "decimalplaces"}` structs (via `BigDecimal`), nested TPMS wheel objects, `hour`/`min`/`sec` driving time, `common.onVolume` `config.max` (e.g. `40`), `common.onAudioSourceList` object entries, `common.onDeviceStatus` power/display state, and `vehicleinfo.onDeviceInfo` hardware metadata.

### 2. Local Persistence, Wire-Log Storage & 1-Tap JSON Export
- **Vehicle Telemetry Cache (`CarSnapshot` & `DeviceInfoState` in Jetpack `DataStore`):** Saves paired head-unit info, model/firmware metadata, fuel/range/efficiency/eco-score/speed/driving-time telemetry, TPMS wheel pressures, climate state, audio/media/tuner state, ambient light state, wireless charging status, and vehicle alerts locally.
- **Persistent Wire Logs & Diagnostics Export (`WireLogStore`, `DiagnosticExporter`):** Writes TX/RX/SYS JSON frames to `filesDir/smartplay_wire_logs.jsonl` across disconnects/restarts, and exports a complete JSON bundle (including raw `DataStore` keys + wire logs) via **`Share JSON`** (`FileProvider` share sheet) or **`Save File`**.
- **Saved User Profile (`SavedSyncProfile`) & Control Safety:** Stores View-Only & per-category control toggles (`viewOnlyMode`, `allowVolumeControl`, `allowClimateControl`, `allowAmbientControl`), selected Maruti model, sync automation toggles, and preferred audio/ambient settings.

### 3. Modern Obsidian Cockpit UI & All 9 SmartPlay Pro / Pro+ Maruti Cars
- **Auto-Detected 3D Car Garage (`MarutiCatalog`):** Includes all 9 Maruti Suzuki SmartPlay Pro / Pro+ models — **NEXA** (`Baleno`, `Fronx`, `Grand Vitara`, `Jimny`, `XL6`) and **ARENA** (`Swift`, `Dzire`, `Brezza`, `Ertiga`) — with exact studio 3D renders for `Baleno`, `Fronx`, and `Grand Vitara`, body-style fallback studio renders, custom gallery photo upload, and automatic `Select Your Maruti` prompting when undetected or ambiguous (e.g., `YTA/B` hatch).
- **Graceful "No TPMS" Support:** Filters invalid TPMS sentinels (`65535`, `65534`, `32767`, `-32768`, `-1`), displays a clean **"No TPMS"** chassis overlay for non-TPMS variants (like Fronx Delta+), and offers `Auto` / `No TPMS` / `Wheels` override in Settings.
- **First-Time Setup Tutorial:** 5-step guided onboarding dialog (`?` Help button in header) covering force-stopping the stock app, pairing, Bluetooth permissions, View-Only Mode, and diagnostics export.
- **Android Auto & Home Screen Widget:** `SmartPlayCarAppService` (`androidx.car.app:app:1.4.0`, category `IOT`) renders 5 live-updating car screens (Dashboard, TPMS & Vehicle Info, Alerts & Doors, Trip History, Audio & Cabin), plus a dark-obsidian `SmartPlayWidgetProvider` home widget for parked telemetry.
- **View-Only Mode (Default ON):** Locks all car write actions out of the box (showing a `VIEW ONLY` badge in the header) so you can safely view live car info; unlock **Volume & Audio**, **AC / Climate**, or **Ambient Light** controls individually in **Settings**.
- **Four-Tab Material 3 Compose UI + Landscape Drive Mode:**
  - **Cockpit:** Auto-detected 3D car hero card, animated radial arc cluster gauges, interactive top-down 3D TPMS chassis view with door/hood/boot/seatbelt alert overlays, Hybrid/EV Energy Flow visualizer, Trip & Refuel History bar charts with CSV export, and automatic 2-column **Landscape Drive Mode**.
  - **Media:** Now playing, progress bar, repeat/shuffle status, tuner seek/step + Auto-Store scanner, station list chips, and USB folder browser.
  - **Cabin:** Audio/EQ/tone, interactive 2D Balance/Fader cabin pad, 13-band (`16 Hz–16 kHz`) custom EQ + Pro DSP toggles (`SurroundSense`, `BassExciter`, `AGC`, `SoundRestorer`, `Ambience`, `Volume Smoother`, `Focus`), Auto AC controls (`A/C`, `AUTO`, `OFF`, `Mode`, `Temp +/-`, `Fan +/-`), and ambient lighting.
  - **Settings:** Control safety & View-Only toggles, Maruti Garage & Avatar picker (`TPMS Display`, custom photo), Speed Limit & alert warning toggles, HU display ON/OFF toggle, Raw CAN Signal Monitor, Android Auto & widget guide, 1-tap `Share JSON` / `Save File` export, sync automation, raw packet tester, and persistent TX/RX/SYS wire inspector.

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
├── auto/
│   └── SmartPlayCarAppService.kt      # Android Auto CarAppService (IOT) & 5 telemetry screens
├── bluetooth/
│   ├── BluetoothAclReceiver.kt        # Filtered Maruti/Suzuki ACL_CONNECTED receiver
│   ├── SmartPlayManager.kt            # RFCOMM server, syncMutex, backoff, auto-sync & RPC reducer
│   └── SmartPlayService.kt            # Foreground service (connectedDevice) + BT state recovery
├── data/
│   ├── CarModels.kt                   # @Serializable telemetry, DSP, history, CAN & settings models
│   ├── CarStateRepository.kt          # DataStore<Preferences> persistence & raw dump
│   ├── DiagnosticExporter.kt          # Persistent WireLogStore (JSONL), JSON & history CSV export
│   ├── MarutiCatalog.kt               # All 9 SmartPlay Pro/Pro+ Maruti models & auto-detection
│   └── TelemetryJsonParser.kt         # normalizedvalue, TPMS sentinels, DSP, history, CAN & YTA/B decoder
├── protocol/
│   ├── OspCodec.kt                    # 0xDECAFFCE framing, checksum & streaming OspDeframer
│   └── JsonRpcEngine.kt               # JSON-RPC 2.0 request/notify framing & wire logging
├── widget/
│   └── SmartPlayWidgetProvider.kt     # Parked Range/Efficiency/Eco Home Screen widget
└── ui/
    ├── theme/Theme.kt                 # Obsidian EV cockpit Material 3 palette
    ├── CockpitExtras.kt               # Energy flow, history charts, 13-band EQ/DSP, CAN, overlays
    └── SmartPlayScreen.kt             # Cockpit, Landscape Drive Mode, Media, Cabin, Settings & tutorial
```

---

## Upcoming / Planned Features Roadmap

Many capabilities supported by the Maruti Suzuki head-unit JSON-RPC protocol are already mapped and ready to be built next:

### Visual & Modern UI Upgrades
- [x] **3D Car Hero Visuals & All 9 SmartPlay Pro / Pro+ Maruti Models:** Studio renders for Hatchback, SUV, Sedan, and MPV with auto-detection and fallback picker dialog.
- [x] **Interactive Top-Down TPMS Chassis View:** Body-style-matched overhead 3D silhouette with live FL/FR/RL/RR tire pressure callouts.
- [x] **Animated Radial/Arc Cluster Gauges:** Efficiency & Eco Score gauges inside an obsidian glass cockpit UI.
- [x] **Door Ajar / Seatbelt Overlays & Custom Gallery Photo:** Highlight open doors/seatbelts on the chassis graphic and allow uploading a personal car photo.
- [x] **Landscape / Drive Mode UI & Android Home Widget:** High-contrast dashboard mount layout and glanceable parked Range/TPMS widget.
- [x] **Android Auto Support (`androidx.car.app`):** Companion car screens for Dashboard, TPMS / No TPMS, Alerts, Trip History, and Audio/Cabin.

### Additional Head-Unit Protocol Features
- [x] **Interactive Auto AC Controls:** Live temperature +/-, fan speed +/-, AC/Auto/Off, and climate mode controls (`vehicleinfo.requestAC`, `requestAutoAC`, `requestAcOFF`, `changeClimateControlMode`, `changeTempraturePlus`/`Minus`, `changeFanSpeedPlus`/`Minus`).
- [x] **Hybrid / EV Energy Flow Visualizer:** Real-time Engine ↔ Motor ↔ Battery ↔ Tire flow (`vehicleinfo.startUpdatingEnergyFlow`).
- [x] **Trip & Refuel History Charts:** Pull & archive `EnergyEfficiencyHistoryPerTrip`/`PerRefuel`, `ECOScoreHistoryPerTrip`/`PerRefuel`, and `AverageSpeedHistory` with bar charts and CSV export.
- [x] **13-Band Custom EQ & Pro DSP Controls:** Graphic equalizer (`16 Hz`–`16 kHz`), 2D touch Balance/Fader cabin pad, `SurroundSense`, `BassExciter`, `AGC`, `SoundRestorer`, `Ambience`, `VolumeSmoother`, and `Focus` (Driver/Front/All).
- [x] **Speed Limit & Alert Settings Sync:** Configure `SpeedLimitAlert` and individual warning toggles (`lowfuel`, `lowcng`, `doorajar`, `tpms`, `freezeroad`, `alertvoiceprompts`).
- [x] **USB Folder Browser & Tuner Station Scanner:** Directory browsing (`media.requestListPath`/`requestSubfolder`/`requestPreviousDirectory`) and `tuner.startAutoStore` / `requestStationList`.
- [x] **Display Standby & Raw CAN Signal Monitor:** `common.displayOn`/`displayOff` night toggle and `vehicleinfo.subscribeCANData` diagnostics.
- [ ] **Remaining Studio 3D Model Renders & USB Album Art:** Exact studio renders for `Swift`, `Dzire`, `Brezza`, `Jimny`, `Ertiga`, and `XL6`, plus `media.requestImageData` album art transfer.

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
