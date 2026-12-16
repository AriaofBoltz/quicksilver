<p align="center">
  <img src="assets/logo.png" alt="Quicksilver Logo" width="260" />
</p>

# Quicksilver

A blazingly fast, minimalistic, Neo-Y2K Android launcher built with Kotlin and Jetpack Compose (`minSdk 29`, `targetSdk 35`). Inspired by the *Kaolla2* chrome-and-cobalt design language, Quicksilver pairs a sparse home canvas with fluid gestures, custom hardware-accelerated graphics, and integrated system controls.

## Features

- **Radial Chrome Hub:** 6 or 8 customizable app slots arranged around a brushed-chrome dial. Supports direct tap, long-press to assign/clear, and thumb-flick launch from the glossy cobalt center core (or tap the core for instant search).
- **Animated Water Caustics:** Real-time liquid-cobalt water caustics on highlighted hub slots, the center core, and active Quick Access spheres — powered by an AGSL `RuntimeShader` on Android 13+ (API 33+) with a procedural `Canvas` fallback on Android 10–12 (API 29–32), and 0% idle frame cost.
- **Playlist-Style App Drawer & Fuzzy Search:** Swipe up anywhere to open an indexed text-first drawer with a right-edge A–Z haptic scrubber, acronym/prefix fuzzy matching, and optional auto-launch on a single remaining match.
- **Status & Inline Media HUD:** Compact clock and date readout that seamlessly expands into a Winamp-style now-playing ticker with animated mini spectrum bars and transport controls when media is active.
- **Custom Status Bar & Quick Access Shade:** Hides the default system status bar while active and replaces it with a slim Neo-Y2K telemetry bar (`QuicksilverStatusBar`). Swiping down or tapping the bar opens the drop-down Quick Access Shade with 5 caustic spheres (Torch, Wi-Fi, Mobile Data, Sound/Ringer, Bluetooth) and pill-shaped Media Volume and Brightness scrubbers.
- **Custom Notification Center:** Integrated directly beneath Quick Access with app icons, relative timestamps, tap-to-open, swipe-to-dismiss, and `CLEAR` all, plus an unread badge in the status bar.
- **Themes & Scheduled Dark Mode:** Choose between **Cobalt**, **Orange**, and **Custom Color** (live spectrum hue picker) — all synced with the water caustics shader — plus **Dark Mode** with an optional **7:00 PM – 9:00 PM** auto-schedule.
- **Adaptive Backdrops & Iconography:** Supports your live Android wallpaper with an adaptive scrim, or built-in **Steel Y2K** and **OLED Dark** canvases, with silver-monochrome or original full-color app icons.

## Tech Stack

- **Language & UI:** Kotlin 2.0.21, Jetpack Compose (BOM `2024.12.01`), Material 3, custom `Canvas` & AGSL `RuntimeShader`
- **Architecture:** Single-activity (`MainActivity`) + `AndroidViewModel` (`LauncherViewModel`) + `StateFlow` reactive repositories
- **Persistence & System APIs:** Jetpack `DataStore` Preferences, `LauncherApps`, `MediaSessionManager`, `NotificationListenerService`, `ConnectivityManager`, `CameraManager`, `AudioManager`, `BluetoothManager`
- **Target:** Android 10+ (`minSdk = 29`, `targetSdk = 35`, `compileSdk = 35`)

## Building & Testing

1. Ensure **Android SDK 35** is installed and configured in `local.properties`:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
2. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```
   *(Configured with a Java 17 Gradle toolchain via Foojay so AGP's `jlink` transform works cleanly even on newer host JDKs.)*
3. Install on a connected device or emulator:
   ```bash
   android install app/build/outputs/apk/debug/app-debug.apk
   ```
