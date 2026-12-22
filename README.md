# PulsarNav

Turn-by-turn navigation bridge and companion app for compatible Bajaj motorcycles (OTC Engineering BLE & TFT clusters).

[![Download Latest APK](https://img.shields.io/github/v/release/nikhilmaity00/pulsarnav?label=Download%20APK&logo=android)](https://github.com/nikhilmaity00/pulsarnav/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![API](https://img.shields.io/badge/API-26%2B%20(Android%208.0%2B)-brightgreen.svg)](https://android-arsenal.com/api?level=26)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-blue.svg)](https://kotlinlang.org)

> **Note**: This is an open-source, rider-built companion app designed to replace the proprietary Bajaj Ride Connect app. Built with clean-room reverse-engineering of the OTC Engineering telematics protocol, zero telemetry trackers, zero accounts, and 100% offline-first privacy.

---

## Quick Setup (LCD vs. TFT)

On first launch (and anytime under **Account → My Bike → Setup**), PulsarNav asks for your bike model, region, preferred navigation app (**Google Maps** or **Waze**), and **Instrument Cluster Display** type:

- **Segmented LCD**: Shows BLE turn-by-turn navigation, call/WhatsApp/SMS alerts, fuel/service logs, and the BLE/roundabout simulator—while cleanly hiding all TFT-only Wi-Fi Live Map, Phonebook Sync, and 800×480 debugger cards.
- **Color TFT**: Unlocks BLE telematics plus 800×480 Wi-Fi Live Map, Screen Cast, HUD Mirror, and Starred Contacts / Recent Calls sync.
- **Auto-Detect**: Probes cluster capabilities over BLE GATT and adapts automatically.

Non-blocking top-bar status badges (**BT OFF**, **GPS OFF**, **PERMS**) alert you on all Android versions when Bluetooth, Location, or permissions are disabled, without blocking you from launching navigation. Two-wheeler motorcycle routing is enabled by default.

---

## Compatibility

> **Important Compatibility Notice:** Compatibility **varies based on the exact instrument cluster hardware and firmware fitted on your Bajaj motorcycle**, even within the same model line or year. Only clusters built on the **OTC Engineering Bluetooth LE / Wi-Fi telematics platform** (Bajaj Ride Connect hardware) are supported. Non-Bluetooth clusters or newer/regional cluster revisions with different protocols are not guaranteed to work.

| Reference Bike | Cluster Type | BLE Turn-by-Turn | Handlebar Controls & Calls | Wi-Fi 800×480 Mirroring |
| :--- | :--- | :---: | :---: | :---: |
| **Bajaj Pulsar NS200** | Segmented LCD (OTC BLE) | ✅ (with `<100m` hardware blink) | ✅ (Caller ID, WhatsApp/SMS alerts, media controls) | — |
| **Bajaj Pulsar NS400Z** | Color TFT (5" 800×480) | ✅ (Direct opcode) | ✅ (Calls, Starred `0910`, Recent Calls `0b10`, Music `0610`/`0510`) | ✅ (Live Map + Screen Cast) |

*Other Bajaj bikes equipped with the identical OTC Engineering Segmented LCD or Color TFT cluster may work using **Auto-Detect** (or by selecting **Segmented LCD** / **Color TFT** in Setup), depending on the cluster hardware and firmware installed on that specific bike.*

---

## Key Features

### 1. Dual-Mode 800×480 Wi-Fi Mirroring & Custom Wallpaper (NS400Z TFT)
- **Mode 1: Headless Live Map**: Renders an offline-first 800×480 vector map with slippy tiles, route polylines, heading lock, live destination search, Fused GPS fallback, 40px glanceable distance typography, and ETA cards. Runs entirely in a headless Canvas on a background HandlerThread — **keeps streaming smoothly even when your phone screen is locked**.
- **Mode 2: Google Maps Screen Cast**: Directly casts your phone's Google Maps or Waze navigation UI over Android `MediaProjection`. Features dynamic black-border removal, auto-cropping, and top-turn banner preservation.
- **Mode 3: Custom Wallpaper Mode**: Auto-crops and streams your own custom image/wallpaper to the 800×480 TFT display with SoftAP validation and authentic NS400Z bezel/telltale mock cluster preview support (`BuildConfig.DEBUG`).
- **Asymmetrical Safe Viewport `(34, 66, 448, 320)`**: Specifically mapped to stay clear of the physical speedometer and tachometer shroud (`x >= 450, y >= 322`).
- **Cellular Data Pinning**: Enforces `NetworkCapabilities.TRANSPORT_CELLULAR` routing so your phone retains live internet, map downloads, and Overpass POI searches while connected to the motorcycle's internetless Wi-Fi SoftAP.
- **Nanosecond UDP Packet Pacing (550µs)**: Eliminates buffer overruns, UDP frame races, and frame drops on the cluster's embedded ESP32/lwIP Wi-Fi chip.

### 2. High-Contrast Ergonomics, OLED Dark UI & Visuals (ISO 15008)
- **True `#000000` OLED Dark Surfaces & Custom Themes**: Pure black OLED cockpit surfaces with WCAG-accessible accent presets (Wine Red, AMOLED, Stealth, Amber, Mint, Blue, and Custom RGB).
- **Deep Cerulean Daylight Mode (`#0284C7`)**: Delivers a **7.8:1** contrast ratio against bright backgrounds, exceeding ISO 15008 and WCAG standards for direct sunlight readability.
- **Glove-Friendly Touch Targets**: Interactive controls across the cockpit, fuel recalibration, and Emergency SOS sheet are generously sized for reliable operation with riding gloves.
- **Centroid Vehicle Placement `(530, 175)`**: Places the vehicle cursor at an optimal viewpoint so polylines never cross under the tachometer shroud on right turns.
- **Persistent Roundabout & Final-Leg TBT**: Retains numbered roundabout exit badges (`0x07` bits 4–7) while inside roundabouts and preserves accurate remaining distance on the final turn instead of prematurely showing "Reached".
- **Acute Sharp Turn & U-Turn Vectors**: Custom-drawn acute hairpin curves for sharp turns and U-turns.

### 3. Handlebar Switchgear, Calls & Media
- **TFT Phonebook Sync**: Syncs your top 5 Starred Contacts (`0910`) and Recent Calls (`0b10`) directly to the cluster for one-touch handlebar switchgear dialback.
- **Call Management & Caller ID**: Displays incoming/outgoing caller ID on the cluster TBT bar, supports reliable single-tap handlebar answer/reject/end controls, and optional **Reject-with-SMS** auto-reply.
- **Media Controls & Playlist Browsing**: View track metadata and album artwork via `0610` Music Info and browse pages of tracks via `0510` Playlist frames (without misclassifying LCD/Dominar clusters that expose `0610` as TFT).
- **Take Me Home Shortcut**: Echoes the TFT `takeMeHome` cluster trigger directly into Google Maps or Waze for instant homeward routing.

### 4. Fuel Gauge, Ledger, Repair Checklist & Digital Glovebox
- **8-Segment LCD Fuel Gauge**: Reserve-anchored 8-bar fuel gauge matching Bajaj segmented LCD clusters (`1` = reserve, `8` = full, `2–7` evenly spaced), with interactive 8-segment cluster recalibration and cockpit bar display (`X/8 bars`).
- **Fuel Economy Ledger**: Material 3 refuel sheet with custom refill dates (for backdating bills on add/edit), partial/reserve mileage estimation, DTE decay, local petrol rate, multi-currency support (`₹`, `$`, `£`, `€`, `₺`, etc.), and sorting by Date, Odometer, Amount, or Mileage.
- **Maintenance & Repair Checklist**: Tracks odometer readings, 500 km chain lube intervals, periodic engine oil services, and a **Bike Issues & Repair Checklist** where symptoms can be added, edited, checked off, or removed.
- **Digital Glovebox & Native Zoomable Viewer**: Stores offline copies and expiry tracking for RC, Insurance, and PUC documents with magic-byte format detection and a built-in hardware-accelerated **PDF & Photo Viewer** (pinch-to-zoom `1x–4x`, double-tap zoom, 2D pan, inertial fling, and EXIF rotation handling).

### 5. Emergency SOS, Privacy Vault & In-App Updates
- **Glove-Friendly Emergency SOS & ICE**: One-tap **SOS SMS with live GPS pin**, blood group & medical notes, personal ICE confirmation, quick-dial local Ambulance (`108`) / National SOS (`112`), and nearest hospital routing.
- **Encrypted `.pnav` Backups**: AES-256-GCM encryption with PBKDF2 key derivation for offline backups and QR code device transfer.
- **Foreground Daily Update Checker**: Top-level **App Updates** card in Account with an **Auto-Check Updates Daily** toggle, direct GitHub APK download, running-only update notification, and an in-app popup (**Update**, **Silent 1 Day**, **Silent Forever**) with zero background services.
- **Clean Collapsible Account UI & Diagnostics**: Organized collapsible Account sections, built-in BLE/roundabout simulator, redacted Log Console, and automated CI/CD APK releases on pushes/merges to `master`.

---

## Architecture & Data Flow

```
+---------------------------------------------------------------------------------+
|                                 Android Phone                                   |
|                                                                                 |
|   +-----------------------+                    +----------------------------+   |
|   |  Google Maps / Waze   |                    |   OSRM / Slippy Engine     |   |
|   +-----------+-----------+                    +-------------+--------------+   |
|               | (Notification Bar)                           | (Offline Tiles)  |
|               v                                              v                  |
|   +-----------------------+                    +----------------------------+   |
|   | NotificationListener  |                    | TftCockpitDisplayController|   |
|   +-----------+-----------+                    +-------------+--------------+   |
|               |                                              |                  |
|               v                                              v                  |
|   +-----------------------+                    +----------------------------+   |
|   |   OtcPacketBuilder    |                    |    TftWifiMirrorManager    |   |
|   |  (48B TBT / Telemetry)|                    |  (TCP 5558 / UDP 5556 JPEG)|   |
|   +-----------+-----------+                    +-------------+--------------+   |
|               |                                              |                  |
+---------------+----------------------------------------------+------------------+
                |                                              |
     (Bluetooth Low Energy)                             (Wi-Fi SoftAP)
                |                                              |
                v                                              v
+---------------------------------------------------------------------------------+
|                       Bajaj Motorcycle Instrument Cluster                       |
|                                                                                 |
|   +------------------------------------+   +--------------------------------+   |
|   |        LCD / BLE Indicator         |   |    800x480 Color TFT Display   |   |
|   |  Turn Arrow [<-]  In 120m  ETA 12m |   |   Full-Screen Live Vector Map  |   |
|   +------------------------------------+   +--------------------------------+   |
+---------------------------------------------------------------------------------+
```

---

## Bluetooth LE Telematics Protocol (OTC Engineering)

PulsarNav communicates with the cluster via custom 128-bit OTC Engineering UUIDs:

- **Service UUID**: `0010676e-6972-6565-6e69-676e4543544f`
- **0110 TBT Navigation**: 48-byte turn-by-turn frame (`WRITE_NO_RESPONSE`)
- **0210 General Telemetry**: Heartbeat, battery %, cellular signal bars, call state (89B V2 / 55B legacy)
- **0310 Missed Call**: Missed call count counter
- **0410 Alerts**: WhatsApp, SMS, and high-priority notification alerts
- **0510 Playlist Info**: 177-byte TFT playlist frame (5 tracks/page)
- **0610 Music Info**: 111-byte TFT track, artist, album metadata, and volume state
- **0910 Favorite Contacts**: 151-byte top 5 starred contacts for TFT dialback
- **0a10 Handlebar Controls**: Switchgear buttons (Notify/Indicate + Read fallback)
- **0b10 Recent Calls**: 151-byte top 5 deduplicated recent and missed calls

### 48-Byte Navigation Frame Breakdown

| Byte | Purpose | Value & Description |
| :---: | :--- | :--- |
| `0x00` | Flags | `bit0`=type (`1` active, `0` stop), `bit4`=step unit (`1` m, `0` km), `bit7`=ETA PM |
| `0x01` | Maneuver Opcode | Opcodes `66..90`. LCD clusters add `+32` for turns $<100\text{ m}$; TFT clusters retain direct un-offset opcodes |
| `0x02`..`0x05` | Step Distance | Decimal hundredths and integer stored as little-endian shorts (`fLow, fHigh, iLow, iHigh`) |
| `0x06` | ETA Minute | Minutes (`0..59`) |
| `0x07` | ETA Hour / Exit | `bits 0..3` ETA Hour (`1..12`), `bits 4..7` roundabout exit number (`0..8`) |
| `0x08`..`0x0B` | Total Distance | Total remaining trip distance (`fLow, fHigh, iLow, iHigh`) |
| `0x0C` | Total Flags | `bit0`=total unit (`1` m, `0` km), `bits 2..3`=GPS active (`1` active, `0` stop) |
| `0x0D` | Take Me Home Ack | Counter echoed back when the cluster triggers Take Me Home |
| `0x0E` | Street Length | Byte length of transliterated street name ($N \le 31$) |
| `0x0F`..`0x2D` | Street Text | ASCII street / instruction string (NFD normalized, truncated $\le 31$ bytes with trailing `.`) |
| `0x2E` | Reserved | Padding (`0x00`) |
| `0x2F` | Checksum | Sum of bytes `0..46` modulo 256 |

---

## Building from Source

### Prerequisites
- JDK 17
- Android SDK (API 34)

### Compile & Run Tests
```bash
# Clone the repository
git clone https://github.com/nikhilmaity00/pulsarnav.git
cd pulsarnav

# Run full compilation, unit test suites, and Android Lint
./gradlew compileDebugKotlin testDebugUnitTest lintDebug

# Build release APK
./gradlew assembleRelease
```
The compiled APK will be located at `app/build/outputs/apk/release/app-release.apk`.

---

## Contributing

Contributions from the motorcycle community are warmly welcomed! Whether you are testing on another Bajaj instrument cluster, adding a new regional language transliteration, or improving map rendering heuristics:

1. Fork the repository and create your feature branch (`git checkout -b feature/my-feature`).
2. Verify that all unit tests and Android Lint pass cleanly (`./gradlew testDebugUnitTest lintDebug`).
3. Commit your changes with clear semantic commit messages and open a Pull Request.

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CHANGELOG.md](CHANGELOG.md) for full details.

---

## Legal & Trademark Notice

PulsarNav is an independent community open-source project and is **NOT** affiliated with, authorized, sponsored, or endorsed by Bajaj Auto Limited, OTC Engineering, Google LLC, or Waze Mobile.

"Bajaj", "Pulsar", "Dominar", and "Rouser" are registered trademarks of Bajaj Auto Limited. "Google Maps" and "Android" are registered trademarks of Google LLC. All trademarks and brand names are used strictly for descriptive hardware compatibility purposes under nominative fair use. Clean-room implemented with zero proprietary code or assets from OEM applications.

---

## License

Distributed under the MIT License. See [LICENSE](LICENSE) for details.
