# TrailLog Android — Automatic Pocket Step Counter & Route Maps

Native Kotlin + Jetpack Compose + Material 3 Android app that records daily steps and Strava-style walk maps automatically in your pocket—no need to open the app before or after walking.

## How Hands-Free Tracking Works

1. **Hardware Step Sensor (`StepCounterService`):** Listens to `Sensor.TYPE_STEP_COUNTER` (low-power hardware sensor hub) via a foreground health/location service so Android does not kill tracking while your phone is locked in your pocket.
2. **Automatic Walk & Route Mapping (`AutoWalkTracker`):** GPS stays off while stationary. As soon as a walking burst is detected (15+ steps within 30s), GPS turns on automatically, records your route, and stops/saves the walk map (`WalkSession`) after 2 minutes of standing still.
3. **Interactive Strava-Style Maps (`osmdroid`):** Every detected walk gets a route preview thumbnail and opens into an interactive OpenStreetMap view with start/finish markers, distance, duration, steps, and pace.
4. **Daily & Weekly Summaries + Widget:** Check **Today**, **Weekly** (week-by-week bar charts, goal count, total km, and day-by-day route cards), **Log** (35-day cadence grid + CSV/JSON export), or glance at the **TrailLog Home Screen Widget** without opening the app.
5. **Reboot & Midnight Safe (`StepRepository` + `BootReceiver` + `StepSnapshotWorker`):** Persists steps and routes in local SQLite, survives reboots automatically, and runs a 15-minute `WorkManager` snapshot backup.

## Building & Installing on Your Android Phone (No Android Studio Required)

This project builds cleanly from the terminal using Homebrew `openjdk@17`, `gradle`, and `android-commandlinetools`, with the Android SDK configured in `local.properties` (`/Users/apple/Library/Android/sdk`).

### Build the Debug APK
```bash
cd /Users/apple/.gemini/antigravity/scratch/daily-steps-notes-android
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home gradle assembleDebug
```
This outputs the compiled APK to:
`app/build/outputs/apk/debug/app-debug.apk`

### Install on Your Android Phone via USB
1. On your Android phone, open **Settings > About phone** and tap **Build number** 7 times to enable **Developer options**.
2. Open **Settings > System > Developer options** and turn on **USB debugging**.
3. Connect your phone to your Mac with a USB cable and accept the **"Allow USB debugging?"** prompt on the phone.
4. Run:
```bash
/Users/apple/Library/Android/sdk/platform-tools/adb devices
/Users/apple/Library/Android/sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```
*(Alternatively, you can copy `app/build/outputs/apk/debug/app-debug.apk` to your phone via AirDrop/Drive/USB file transfer and tap it to install.)*
