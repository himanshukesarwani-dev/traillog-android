# Walk Karo Doston

Automatic pocket step counter, outdoor OpenStreetMap route tracker, and live friend leaderboard rooms for Android, built with native Kotlin, Jetpack Compose, and Material 3.

> Open the app whenever you want to check your day. Everything counts and maps automatically in the background while your phone stays in your pocket.

---

## Download & Install on Android (APK)

**Requirements:** Android 8.0+ (API 26+)

1. On your Android phone, open **[Latest Release](https://github.com/himanshukesarwani-dev/walk-karo-doston/releases/latest)** (or tap the direct download link: **[Download WalkKaroDoston.apk](https://github.com/himanshukesarwani-dev/walk-karo-doston/releases/latest/download/WalkKaroDoston.apk)**).
2. Open the downloaded **`WalkKaroDoston.apk`** from your browser downloads or **Files** app.
3. If Android prompts **"Install unknown apps"**, tap **Settings → Allow from this source**, go back, and tap **Install**.
4. Open **Walk Karo Doston** and tap the setup button at the top to grant the one-time background permissions:
   - **Physical activity**: reads the phone's hardware step counter (`Sensor.TYPE_STEP_COUNTER`)
   - **Location -> Allow all the time**: maps outdoor walks automatically without opening the app
   - **Notifications**: keeps the foreground tracking service alive in your pocket
   - **Battery -> Unrestricted**: prevents Android from pausing step & walk detection when locked

### Updating Without Losing Data
- Install any newer `WalkKaroDoston.apk` directly on top of the existing app (**do not uninstall first**). All daily step totals, GPS walk routes, and room memberships stay saved on your phone.
- You can also save/restore a portable backup anytime via **Settings → Export Backup** / **Restore Backup** (`.json`).

---

## Features

- **Today:** Shows only today's step count, goal progress bar, mapped distance, walk time, walk count, and today's OpenStreetMap routes.
- **Overview (`Weekly → Calendar → Overall`):** Bar charts, clickable day rows (tap **Yesterday** or any calendar date to view every walk recorded on that day), and all-time stats + 6-month trend. Tap any walk for interactive zoom/pan maps, distance, walk time, steps, average pace (`/km`), average speed (`km/h`), and GPS point count.
- **Outdoor-Only Route Filtering:** Counts all-day indoor and outdoor steps continuously, while GPS route recording (`AutoWalkTracker` + `ActivityRecognition` + `FusedLocationProviderClient`) filters out indoor pacing and automatically stops when driving or riding in a vehicle.
- **Rooms:** Create private step groups, share an invite QR code or link (`traillog://join/...`), scan a friend's QR code, and compare live **Today** / **This Week** leaderboards.
- **Dark & Light Themes:** Defaults to Warm Charcoal & Vermilion Dark Mode with a **Dark Mode** toggle in **Settings**.

---

## Live Rooms Setup (Optional)

If you want to host your own live step rooms backend:

1. Create a free [Supabase](https://supabase.com/) project and run [`supabase/schema.sql`](supabase/schema.sql) in the SQL Editor.
2. Open **Walk Karo Doston -> Rooms -> Set Up Live Rooms** (or **Settings -> Name**) and enter your **Display Name**, **Supabase URL**, and **Supabase Anon Key**.

---

## Build from Source & Install via USB (`adb`)

Requirements: JDK 17, Android SDK (`compileSdk 35`), and Android Platform Tools (`adb`).

1. Build the APK:
   ```bash
   ./gradlew assembleDebug
   ```
   *(Or `gradle assembleDebug` if using a system Gradle installation with `local.properties` pointing `sdk.dir` to your Android SDK.)*

2. Enable USB debugging on your Android phone:
   - Open **Settings → About phone** and tap **Build number** 7 times until Developer options are enabled *(on Nothing / CMF phones, check **Settings → About phone → Software info → Build number** or tap the device banner)*.
   - Open **Settings → System → Developer options** and turn on **USB debugging**.
   - Plug the phone into your computer via USB and accept **Allow USB debugging**.

3. Install in place (preserving existing data with `-r`):
   ```bash
   adb devices
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
