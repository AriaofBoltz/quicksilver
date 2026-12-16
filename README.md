<div align="center">

<img src="assets/logo.png" alt="Quicksilver Logo" width="240" />

# QUICKSILVER

**A blazingly fast, minimalistic Neo-Y2K Android launcher.**  
*Brushed chrome, deep cobalt glass, liquid water caustics, and zero-clutter fluidity.*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-2024.12.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Android](https://img.shields.io/badge/Android-10%2B_(API_29--35)-3DDC84?style=for-the-badge&logo=android&logoColor=black)](https://developer.android.com/)
[![AGSL Shaders](https://img.shields.io/badge/Shaders-AGSL_%2B_Canvas-24348A?style=for-the-badge)](https://developer.android.com/develop/ui/views/graphics/agsl)
[![Gradle](https://img.shields.io/badge/Gradle-9.9.3-02303A?style=for-the-badge&logo=gradle&logoColor=white)](https://gradle.org/)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge&logo=gnu&logoColor=white)](LICENSE)

[Features](#-features) • [Gestures](#-gesture--interaction-map) • [Architecture](#-architecture) • [Tech Stack](#-tech-stack) • [Build & Install](#-build--install)

</div>

---

## ✨ Features

| Module | Highlights |
| :--- | :--- |
| **Radial Chrome Hub** | 6 or 8 customizable app slots on a brushed-chrome dial. Launch via direct tap or thumb-flick from the glossy center core, or tap the core for instant search. |
| **Animated Water Caustics** | Real-time liquid water caustics on highlighted hub slots, the center core, and active Quick Access spheres. Uses an **AGSL `RuntimeShader`** on Android 13+ (API 33+) with a **Canvas** fallback on Android 10–12, running at **0% idle GPU cost**. |
| **Playlist App Drawer** | *Kaolla2 Playlist Editor*–inspired indexed list with a right-edge **A–Z haptic wave scrubber**, prefix/acronym fuzzy matching (`yt` → `YouTube`, `gm` → `Google Maps`), and optional auto-launch on a single remaining match. |
| **Inline Media HUD** | Compact clock & date header that seamlessly expands into a Winamp-style now-playing ticker with animated mini spectrum bars and transport controls whenever media is active. |
| **Custom Status Bar & Quick Access** | Hides Android's default status bar while active and replaces it with a slim Neo-Y2K telemetry strip (clock, unread count, network, ringer/torch flags, sun battery icon). Drop-down Quick Access features **5 caustic spheres** (Torch, Wi-Fi, Mobile Data, Sound, Bluetooth) + pill-shaped Volume & Brightness scrubbers. |
| **Custom Notification Center** | Built directly beneath Quick Access with cached app icons, relative timestamps, tap-to-open, **swipe-to-dismiss**, and `CLEAR` all. |
| **Themes & Scheduled Dark Mode** | Switch between **Cobalt**, **Orange**, and **Custom Color** (live `0°–360°` hue picker) — all synced with the water caustics shader — plus **Dark Mode** with an optional **7:00 PM – 9:00 PM** auto-schedule. |
| **Adaptive Backdrops & Icons** | Renders over your live Android wallpaper with an adaptive scrim or the built-in **Steel Y2K** canvas, with **Silver Chrome**, **Theme-Tinted**, or **Original** full-color app icons. |

---

## 🎯 Gesture & Interaction Map

| Gesture | Action |
| :--- | :--- |
| **Flick outward from Center Core** | Highlight & launch a pinned Radial Hub app with water caustics + haptics |
| **Tap Center Core** | Open the Playlist App Drawer with instant keyboard search focused |
| **Tap / Long-Press Radial Slot** | Launch pinned app / assign or clear slot |
| **Swipe Up anywhere on Home** | Open the Playlist App Drawer |
| **Swipe Down on Home / Tap Status Bar** | Open Quick Access Shade & Notification Center |
| **Long-Press Bluetooth Sphere** | Jump directly to Android Bluetooth pairing settings |
| **Swipe Notification Left / Right** | Dismiss notification (synced with Android) |

> [!TIP]
> On Android 10+, swiping from the extreme top hardware bezel (`y = 0`) is reserved by the OS. Swipe down from the **HUD or anywhere in the home canvas** (or tap the custom status bar) to drop down Quicksilver's Quick Access & Notification Center.

---

## 🏗 Architecture

Quicksilver uses a lightweight single-activity (`MainActivity`) + `AndroidViewModel` (`LauncherViewModel`) architecture backed by reactive `StateFlow` bridges for zero-jank UI updates:

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>HomeScreen • RadialChromeHub<br/>QuickAccessShade • PlaylistAppDrawer"]
    VM["LauncherViewModel<br/>StateFlow&lt;LauncherUiState&gt;"]

    Apps["AppRepository<br/>(LauncherApps)"]
    Prefs["SettingsRepository<br/>(DataStore)"]
    Media["MediaControllerBridge<br/>(MediaSessionManager)"]
    Sys["SystemControlsBridge<br/>(Torch • Net • Audio • BT)"]
    Notif["NotificationRepository<br/>(NotificationListenerService)"]

    UI <--> VM
    VM --> Apps
    VM --> Prefs
    VM --> Media
    VM --> Sys
    VM --> Notif
```

<details>
<summary><strong>📁 Project Structure & Permissions Breakdown</strong></summary>

```text
app/src/main/java/com/quicksilver/launcher/
├── MainActivity.kt                  # Edge-to-edge launcher host & system status bar hiding
├── QuicksilverApplication.kt        # App-scoped repository & system bridge wiring
├── data/
│   ├── AppRepository.kt             # Live LauncherApps loader & package change observer
│   ├── FuzzyMatcher.kt              # Prefix, word-boundary, and acronym scorer
│   ├── MediaControllerBridge.kt     # Active MediaSession observer & transport controls
│   ├── NotificationRepository.kt    # Notification deduplication, icon cache, open/dismiss
│   ├── SettingsRepository.kt        # Jetpack DataStore persistence
│   └── SystemControlsBridge.kt      # Battery, network, torch, Bluetooth, volume & brightness
├── model/                           # Immutable UI state & DarkModeSchedule (19:00–21:00)
├── service/
│   └── QuicksilverNotificationListener.kt
└── ui/
    ├── components/                  # ChamferedFrame, CausticsRenderer (AGSL/Canvas), NeoIcons, AppGlyph
    ├── drawer/                      # PlaylistAppDrawer, AlphabetScrubber
    ├── home/                        # HomeScreen, RadialChromeHub, StatusMediaHud, QuicksilverStatusBar, QuickAccessShade, NotificationCenterPanel
    ├── settings/                    # SettingsOverlay, SlotPickerSheet
    ├── theme/                       # Reactive Color.kt (Cobalt/Orange/Custom + Dark Mode), Type.kt, Theme.kt
    └── viewmodel/                   # LauncherViewModel
```

**Permissions Used:**
- `QUERY_ALL_PACKAGES` — Required on Android 11+ for home launchers to list installed apps.
- `BIND_NOTIFICATION_LISTENER_SERVICE` *(optional, user-granted)* — Powers the Inline Media HUD and custom Notification Center.
- `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` — Live Wi-Fi / Cellular status in `QuicksilverStatusBar` and Quick Access.
- `BLUETOOTH_CONNECT` — Live Bluetooth state and toggle support in Quick Access.
- `WRITE_SETTINGS` *(optional, user-granted)* — Enables the Quick Access screen brightness scrubber.

</details>

---

## 🛠 Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.0.21` + Coroutines `1.9.0` |
| **UI & Graphics** | Jetpack Compose (BOM `2024.12.01`), Material 3, Custom `Canvas`, AGSL `RuntimeShader` |
| **Persistence** | Jetpack DataStore Preferences `1.1.1` |
| **Android SDK** | `minSdk 29` (Android 10) • `compileSdk 35` • `targetSdk 35` |
| **Testing** | JUnit 4 (`FuzzyMatcherTest`, `DarkModeScheduleTest`, `NotificationFormattingTest`) |

---

## 🚀 Build & Install

### 1. Configure Android SDK
Ensure **Android SDK 35** is installed and set its path in `local.properties`:
```properties
sdk.dir=/path/to/Android/Sdk
```

### 2. Run Unit Tests & Build Debug APK
```bash
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

> [!NOTE]
> The project uses a **Java 17 Gradle Toolchain** via Foojay (`foojay-resolver-convention`), so AGP's `jlink` transform builds reliably even if your host machine defaults to a newer JDK.

### 3. Install on Device or Emulator
```bash
android install app/build/outputs/apk/debug/app-debug.apk
```
*(Or via ADB: `adb install -r app/build/outputs/apk/debug/app-debug.apk`)*

---

## 📄 License

Quicksilver is licensed under the **GNU General Public License v3.0** — see the [LICENSE](LICENSE) file for details.
