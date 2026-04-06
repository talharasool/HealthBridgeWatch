# HealthBridgeWatch

Standalone Wear OS app for Galaxy Watch that reads heart rate directly from the sensor and writes to Firebase Firestore — bypassing Samsung Health entirely.

## Why?

Samsung Health on the watch measures HR in real-time but only syncs to the phone when the app is opened. No API can force this sync. This app reads the HR sensor directly via Health Services API and writes straight to Firestore.

## Architecture

- Pure Kotlin + Jetpack Compose for Wear OS
- **Health Services API** (`MeasureClient`) for real-time HR
- Writes to the same Firebase project (`ryoff-vr`) as the phone app
- Foreground service keeps HR monitoring alive when screen is off
- 30-second debounce on Firestore writes (~2,880/day, within free tier)
- Auto-stops monitoring when battery drops below 15%
- No phone dependency — fully standalone

## Firestore Schema

Writes to `users/{deviceId}/readings`:

```json
{
  "heartRate": 76,
  "steps": null,
  "breathingRate": null,
  "timestamp": "<serverTimestamp>",
  "clientTimestamp": "<Date>",
  "source": "watch_direct"
}
```

The `source: "watch_direct"` field distinguishes watch readings from phone readings (`samsung_health`, `health_connect`, etc).

## Project Structure

```
app/src/main/java/com/elytrastudios/rayoff/wear/
├── WearApp.kt                  — Application class, Firebase init
├── MainActivity.kt             — Entry point, permission flow, navigation
├── data/
│   ├── DeviceIdRepository.kt   — SharedPreferences for device ID
│   └── FirestoreRepository.kt  — Writes to Firestore
├── health/
│   └── HealthServicesManager.kt — MeasureClient wrapper, HR Flow
├── service/
│   └── HeartRateService.kt     — Foreground service, debounced writes
└── ui/
    ├── DeviceIdScreen.kt       — One-time device ID setup
    ├── WearHealthScreen.kt     — Main screen: HR display, Start/Stop
    └── theme/Theme.kt          — Wear Material theme
```

## Setup

### 1. Register the watch app in Firebase

1. Go to [Firebase Console](https://console.firebase.google.com) → Project `ryoff-vr`
2. Project Settings → Add App → Android
3. Package name: `com.elytrastudios.rayoff.wear`
4. Download `google-services.json`
5. Replace `app/google-services.json` with the downloaded file

### 2. Build

```bash
./gradlew :app:assembleDebug
```

### 3. Install on watch

Enable ADB on the watch: Settings → Developer Options → ADB Debugging → Wireless

```bash
adb connect <watch-ip>:5555
adb -s <watch-ip>:5555 install app/build/outputs/apk/debug/app-debug.apk
```

### 4. First launch

1. Grant BODY_SENSORS permission when prompted
2. Enter device ID:
   - **Use phone's ID** — paste the UUID from the phone app (shares the same Firestore user document)
   - **Generate new** — creates a fresh UUID (separate user in Firestore)
3. Tap **Start** to begin monitoring

## Tech Stack

- Kotlin 2.1.0
- Jetpack Compose for Wear OS (Material)
- Health Services API 1.0.0-rc02
- Firebase Firestore (BOM 33.7.0)
- Min SDK 30 / Target SDK 34 / Compile SDK 35
