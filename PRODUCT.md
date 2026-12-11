# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Native Kotlin + Jetpack Compose + Material Design 3 + Android hardware step counter (`Sensor.TYPE_STEP_COUNTER`), Fused Location + Activity Recognition, WorkManager, SQLite (`SQLiteOpenHelper`), OpenStreetMap (`osmdroid`), and optional Supabase room sync.

## Users

An everyday Android user who keeps their phone in their pocket and wants effortless automatic step tracking, accurate outdoor walk route maps, weekly/calendar history, and simple friend step competitions without visual clutter.

## Product Purpose

Automatically count all-day pocket steps, map only genuine outdoor walks onto daylight OpenStreetMap routes (filtering indoor pacing and vehicle rides), and let friends join live leaderboard rooms via link or QR code.

## Positioning

Daylight putty-and-vermilion step utility: tactile, unmistakable navigation and oversized buttons designed for effortless scanning outdoors or at home, zero dark-mode fluff, and complete local backup ownership.

## Operating Context

- Runs on Android 8.0+ (API 26+) targeting Android 15 (API 35) with edge-to-edge daylight styling (`#EDEAE2` ground, `#141412` carbon ink, `#B32F0C` burnt vermilion, `#156B41` forest green).
- Uses `Sensor.TYPE_STEP_COUNTER` paired with `ActivityRecognition` and GPS distance/displacement thresholds in `StepCounterService` so steps always count while only genuine walks save route polylines.
- Stores all daily step totals and walk routes locally in SQLite with JSON backup/restore; syncs step totals to Supabase only when Live Rooms are configured.

## Capabilities and Constraints

- Automatic pocket step counting and automatic outdoor-only OpenStreetMap route recording once activity, precise/background location, and notification permissions are granted.
- **Today** view with hero daily count, goal progress meter, quick buttons (`Yesterday` and `Rooms`), and interactive daylight route maps.
- **Overview** view in **Weekly → Calendar → Overall** order, where tapping any day (`Today`, `Yesterday`, or any calendar date) opens `DayWalksSheet` showing all walks recorded on that day.
- **Rooms** view supporting QR/invite-link group creation and joining with live leaderboards (`Today` / `Week`).
