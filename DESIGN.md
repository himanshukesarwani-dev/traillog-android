---
name: "TrailLog"
description: "Charcoal-and-vermilion dark-first Android step counter and outdoor route utility with preserved daylight putty mode."
colors:
  ink-primary: "#EDEAE2"
  vermilion: "#E8643D"
  on-vermilion: "#161513"
  vermilion-route: "#E8643D"
  vermilion-tint: "#3B2017"
  forest-green: "#42B87D"
  forest-green-tint: "#193024"
  putty-ground: "#161513"
  stone-surface: "#23211E"
  stone-elevated: "#2D2A26"
  day-map-canvas: "#1B1A17"
  map-casing: "#161513"
  rule-line: "#34312C"
  rule-strong: "#4D4840"
  ink-secondary: "#B5AFA3"
  ink-disabled: "#6E695E"
  crimson-error: "#FF7272"
  error-container: "#3E1818"
  on-error-container: "#FFB4B4"
  qr-plate: "#FFFFFF"
  ink-primary-light: "#141412"
  vermilion-light: "#B32F0C"
  on-vermilion-light: "#F6F4EE"
  vermilion-route-light: "#D9441A"
  vermilion-tint-light: "#F5DDD4"
  forest-green-light: "#156B41"
  forest-green-tint-light: "#D8EBE0"
  putty-ground-light: "#EDEAE2"
  stone-surface-light: "#E2DDD3"
  stone-elevated-light: "#F6F4EE"
  day-map-canvas-light: "#DCE3D6"
  map-casing-light: "#FAF8F2"
  rule-line-light: "#D1CBC0"
  rule-strong-light: "#B3ACA0"
  ink-secondary-light: "#4F4C45"
  ink-disabled-light: "#8F8A7F"
  crimson-error-light: "#B82424"
  error-container-light: "#FCE2E2"
typography:
  display:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "68px"
    fontWeight: 700
    lineHeight: 1
    letterSpacing: "-2.4px"
    fontFeature: "tnum"
  display-medium:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "42px"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-1.4px"
    fontFeature: "tnum"
  headline:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "22px"
    fontWeight: 700
    lineHeight: 1.27
    letterSpacing: "-0.4px"
    fontFeature: "tnum"
  title:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "18px"
    fontWeight: 700
    lineHeight: 1.28
    letterSpacing: "-0.2px"
  body:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 1.4
  label:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "16px"
    fontWeight: 700
    lineHeight: 1.25
    fontFeature: "tnum"
  label-medium:
    fontFamily: "Roboto, system-ui, -apple-system, sans-serif"
    fontSize: "14px"
    fontWeight: 600
    lineHeight: 1.36
    letterSpacing: "0px"
    fontFeature: "tnum"
rounded:
  chart-bar: "6px"
  segment-thumb: "11px"
  xs: "12px"
  sm: "14px"
  md: "16px"
  lg: "18px"
  pill: "999px"
spacing:
  xxs: "4px"
  xs: "8px"
  sm: "10px"
  md: "12px"
  lg: "16px"
  xl: "20px"
  2xl: "24px"
components:
  button-primary:
    backgroundColor: "{colors.ink-primary}"
    textColor: "{colors.putty-ground}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "12px 16px"
    height: "54px"
  button-accent:
    backgroundColor: "{colors.vermilion}"
    textColor: "{colors.on-vermilion}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "12px 16px"
    height: "54px"
  button-secondary:
    backgroundColor: "{colors.stone-surface}"
    textColor: "{colors.ink-primary}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "12px 16px"
    height: "54px"
  nav-tab-active:
    backgroundColor: "{colors.ink-primary}"
    textColor: "{colors.putty-ground}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "12px 6px"
    height: "54px"
  nav-tab-inactive:
    backgroundColor: "{colors.stone-surface}"
    textColor: "{colors.ink-secondary}"
    typography: "{typography.label}"
    rounded: "{rounded.md}"
    padding: "12px 6px"
    height: "54px"
  card-walk:
    backgroundColor: "{colors.stone-surface}"
    textColor: "{colors.ink-primary}"
    typography: "{typography.title}"
    rounded: "{rounded.lg}"
    padding: "12px"
  progress-meter:
    backgroundColor: "{colors.stone-surface}"
    rounded: "{rounded.pill}"
    height: "10px"
  input-field:
    backgroundColor: "{colors.stone-elevated}"
    textColor: "{colors.ink-primary}"
    typography: "{typography.body}"
    padding: "14px 16px"
    height: "56px"
  switch-toggle:
    backgroundColor: "{colors.stone-elevated}"
    textColor: "{colors.ink-primary}"
    typography: "{typography.title}"
    padding: "14px 0px"
---

# Design System: TrailLog

## Overview

**Creative North Star: "Charcoal & Vermilion Counter"**

TrailLog is a dark-first Android step counter and outdoor route utility designed for effortless low-glare reading and one-handed operation, with its original `Putty & Vermilion` daylight palette preserved behind a `Dark Mode` toggle in `SettingsSheet`. Warm matte charcoal surfaces replace stark OLED black so putty-cream numerals, oversized pill controls, and luminance-adapted OpenStreetMap tiles read cleanly without neon bloom or visual ornament.

Depth comes from crisp tonal stepping across three matte mineral surfaces rather than drop shadows or frosted glass. Color stays disciplined to three active voices—high-contrast primary ink (`ink-primary`), vermilion (`vermilion` / `vermilion-route`) for active tracking, routes, and primary CTAs, and forest green (`forest-green`) exclusively for met goals, `#1` ranks, active auto-tracking, and walk starts—separated by quiet hairline rules.

**Key Characteristics:**
- Dark-default matte charcoal palette (`putty-ground`, `stone-surface`, `stone-elevated`, `ink-primary`) with full Light Mode (`putty-ground-light`, `stone-surface-light`, `stone-elevated-light`, `ink-primary-light`) switchable at runtime.
- Dedicated `on-vermilion` foreground token ensuring crisp contrast on solid vermilion buttons and selected calendar dates in both themes.
- Oversized tabular numerals (`tnum`) paired with `14sp–16sp` controls and a `48dp–64dp` minimum touch-target floor.
- Flat, shadow-free tonal layering divided by `1dp` `rule-line` hairlines, plus a luminance-preserving `ColorMatrixColorFilter` on `OsmRouteMapView` that keeps parks green, roads amber, and water blue in Dark Mode while restoring unfiltered daylight Mapnik tiles in Light Mode.

## Colors

The dual-mode mineral palette pairs matte charcoal neutrals (default Dark Mode) or warm putty-stone neutrals (Light Mode) with three disciplined foreground voices: primary ink, luminous/burnt vermilion, and goal-earned forest green.

### Primary
- **Primary Ink** (`ink-primary` / `ink-primary-light`): Material `primary`, active navigation tabs, default action buttons, hero step numerals, and primary body copy. Warm putty cream in Dark Mode; carbon ink in Light Mode.
- **Vermilion** (`vermilion` / `vermilion-light`): Action links (`Map ->`, `View day`), progress-bar fills, setup prompts, `+ New Room` / `Create Room` / `Invite QR / Link` / `Scan QR` CTAs, selected calendar day circles, and `row.isMe` leaderboard highlights.
- **On-Vermilion Ink** (`on-vermilion` / `on-vermilion-light`): Material `onSecondary` and explicit foreground color on solid `vermilion` fills (`TodayScreen` setup CTA, `CompeteScreen` room CTAs, `OverviewScreen` selected calendar numeral and dot)—dark charcoal in Dark Mode, elevated stone cream in Light Mode.
- **Route Vermilion** (`vermilion-route` / `vermilion-route-light`): Map polyline core and walk finish marker dot rendered over `OsmRouteMapView` tiles and `RoutePathThumbnail` canvases.
- **Vermilion Tint** (`vermilion-tint` / `vermilion-tint-light`): Material `secondaryContainer` backing paired with `ink-primary` (Dark Mode) or `vermilion-light` (Light Mode) foregrounds.

### Tertiary
- **Forest Green** (`forest-green` / `forest-green-light`): Reserved for goal-met states (`Goal met`, progress bar completion, weekly bars, calendar goal dots, selected day/row totals), `#1` leaderboard totals, active `Auto-Tracking` switch track, connected `Rooms Sync` indicator, and walk-start map markers.
- **Forest Green Tint** (`forest-green-tint` / `forest-green-tint-light`): Soft muted-emerald wash complementing `forest-green` state indicators.

### Neutral
- **Ground** (`putty-ground` / `putty-ground-light`): Root `Scaffold`, edge-to-edge system status/navigation bars, full-screen `RouteDetailDialog`, `DayWalksSheet` container, inverted text on `ink-primary` controls, and checked thumb on the `Dark Mode` switch.
- **Stone Surface** (`stone-surface` / `stone-surface-light`): Walk cards, `Rooms` quick-action tile, day rows, inactive navigation pills, segmented toggle tracks, empty progress/chart tracks, and unchecked switch tracks.
- **Stone Elevated** (`stone-elevated` / `stone-elevated-light`): Raised `ModalBottomSheet` containers (`SettingsSheet`, `GoalEditorSheet`, `CreateGroupSheet`, `JoinGroupSheet`, `CloudSetupSheet`, `RoomInviteQrSheet`), checked `Auto-Tracking` switch thumb, and `RoutePathThumbnail` marker rings.
- **Map Canvas** (`day-map-canvas` / `day-map-canvas-light`): Grounded backing behind `OsmRouteMapView` and `RoutePathThumbnail` before tiles load or when a walk has fewer than two GPS points.
- **Map Casing** (`map-casing` / `map-casing-light`): `17px` polyline halo and `3dp` oval marker border separating route geometry from OpenStreetMap street labels (`#161513` in Dark Mode, `#FAF8F2` in Light Mode).
- **Rule Line** (`rule-line` / `rule-line-light`): `1dp` horizontal dividers between screen sections, leaderboard rows, and settings rows, plus goal baseline reference lines in weekly charts (`alpha = 0.7f`).
- **Rule Strong** (`rule-strong` / `rule-strong-light`): Material `outline` stroke for `OutlinedTextField` inputs and higher-emphasis bounds.
- **Secondary Ink** (`ink-secondary` / `ink-secondary-light`): Supporting metadata, unit labels, inactive tab text, `Cancel` / `Close` text buttons, and muted row icons.
- **Disabled Ink** (`ink-disabled` / `ink-disabled-light`): Disabled month navigation arrows and future calendar dates.
- **QR Plate White** (`qr-plate`): Pure white high-contrast framing plate exclusively behind generated QR codes in `RoomInviteQrSheet` across both themes.
- **Crimson Error & Error Container** (`crimson-error` / `crimson-error-light`, `error-container` / `error-container-light`, `on-error-container`): Sync error messages, destructive `Delete` confirmation text, and Material `errorContainer` states.

### Named Rules
**The Three-Voice Color Rule.** Every screen stays within primary ink (`ink-primary`), vermilion (`vermilion` / `vermilion-route`), and forest green (`forest-green`) across three matte mineral surfaces (`putty-ground`, `stone-surface`, `stone-elevated`) in both Dark Mode (default) and Light Mode (`*-light`), pairing solid `vermilion` surfaces strictly with `on-vermilion`; never introduce fourth brand hues or pure `#000000` / neon accents.
**The Goal-Earned Green Rule.** Forest green (`forest-green`) appears only when a daily target is met, a user holds `#1` on a leaderboard, auto-tracking or cloud sync is active, or a walk begins—never as decorative styling.

## Typography

**Display Font:** Roboto / Android System Sans-Serif (`fontFeatureSettings = "tnum"` on numeric tiers)
**Body Font:** Roboto / Android System Sans-Serif

**Character:** Unadorned, high-legibility sans-serif typography anchored by tight-tracked tabular numerals (`tnum`) so changing step counts never jitter horizontally and glances resolve immediately in dark or daylight conditions.

### Hierarchy
- **Display** (`display`, Bold `700`, `68sp` / line-height `68sp`, `-2.4sp` tracking, `tnum`): Today hero step count only.
- **Display Medium** (`display-medium`, Bold `700`, `42sp` / line-height `46sp`, `-1.4sp` tracking, `tnum`): Weekly total and all-time step totals on Overview.
- **Headline** (`headline`, Bold `700`, `22sp` / line-height `28sp`, `-0.4sp` tracking, `tnum`): Section headings (`Walks Today`, `Weekly`, `Calendar`, `Overall`), modal titles, and summary stat readouts.
- **Title** (`title`, Bold `700`, `18sp` / line-height `23sp`, `-0.2sp` tracking): Top app bar header, card titles (`WalkSessionItem`, `DayRowItem`), leaderboard names, and settings labels.
- **Body** (`body`, Regular `400`, `15sp` / line-height `21sp`): Supporting copy, date/time ranges, empty-state explanations, and onboarding instructions.
- **Label** (`label`, Bold `700`, `16sp` / line-height `20sp`, `tnum`): Bottom navigation tabs, primary/secondary button labels, segmented period tabs, and inline `Map ->` links.
- **Label Medium** (`label-medium`, SemiBold `600`, `14sp` / line-height `19sp`, `0sp` tracking, `tnum`): Stat captions, calendar weekday initials, 6-month axis labels, and Settings pill text.

### Named Rules
**The 14sp Floor Rule.** No Compose text style drops below `14sp` (`label-medium`)—no uppercase `11px` kickers, micro-eyebrows, or sub-`14sp` captions.
**The Tabular Numerals Rule.** Every numeric counter, chart value, and button metric (`display`, `display-medium`, `headline`, `label`, `label-medium`) enforces `tnum` alignment so step digits stay locked in place.

## Layout

TrailLog uses an edge-to-edge single-column layout (`enableEdgeToEdge`) that updates `SystemBarStyle` reactively from `darkTheme` (`SystemBarStyle.dark(#161513)` by default; `SystemBarStyle.light(#EDEAE2, #EDEAE2)` in Light Mode), while `DayWalksSheet` synchronizes dialog window status/navigation bar icon polarity via `WindowCompat.getInsetsController`. Primary screens (`TodayScreen`, `OverviewScreen`, `CompeteScreen`) maintain `20dp` horizontal outer margins (`14dp` in the bottom navigation container) and strict top-to-bottom section rhythm separated by `1dp` `HorizontalDivider` rules in `rule-line` with `18dp–26dp` vertical breathing room.

Interactive targets enforce generous touch sizing: `48dp` minimum height for header pills and month steppers, `54dp` minimum height for bottom navigation tabs and standard buttons, `56dp` for full-width primary CTAs, and `58dp–64dp` for summary action rows (`DayRowItem`, quick-action tiles, and selected calendar summary cards).

### Named Rules
**The Touch-Floor Rule.** Every tappable pill, navigation tab, and action row meets at least `48dp` height (`54dp–60dp` for primary navigation and quick-action tiles) so outdoor one-handed taps never require precision hunting.

## Elevation & Depth

TrailLog is flat by design with zero drop shadows (`0dp` elevation on cards, buttons, and navigation bars). Visual hierarchy is communicated exclusively through tonal surface stepping—moving from `putty-ground` to grouped `stone-surface` cards, and stepping up to `stone-elevated` for modal bottom sheets in both Dark Mode (`#161513` -> `#23211E` -> `#2D2A26`) and Light Mode (`#EDEAE2` -> `#E2DDD3` -> `#F6F4EE`)—reinforced by `1dp` `rule-line` dividers.

### Named Rules
**The Flat-Tonal Layering Rule.** Surfaces rest flat without ambient or offset drop shadows; use three-step matte tonal planes and `1dp` `rule-line` hairlines to separate content planes.

## Shapes

All interactive controls and containers use soft, continuous rounded rectangles without sharp `0dp` corners or decorative asymmetric cuts. Outer container cards and map detail frames step smoothly around inner media: `18dp` outer cards (`WalkSessionItem`, live walk card, selected calendar summary, full-screen map container) wrap `14dp` inner map viewports (`OsmRouteMapView`), while primary buttons, quick-action tiles, bottom navigation tabs, and `DayRowItem` rows standardize on `16dp`. Compact chips, header pills, and segmented containers use `14dp` (with `11dp` inner active thumbs and `12dp` compact action buttons), chart bars cap at `6dp` top corners, and progress bars and calendar date cells use full pills (`999dp` / `CircleShape`).

## Components

Components rely on high-contrast solid fills, generous internal padding, and unmistakable state contrast across both Dark and Light palettes.

### Buttons
- **Shape:** Rounded rectangle (`16dp` for primary, accent, and quick-action buttons; `14dp` for compact header/room pills; `12dp` for inline `Save Walk`).
- **Primary:** `ink-primary` fill with `putty-ground` text, `16sp` Bold (`label`), `52dp–56dp` height (`16dp` horizontal / `12dp` vertical padding on quick-action tiles).
- **Accent:** `vermilion` fill with `on-vermilion` text, used for permission setup prompts, `+ New Room`, `Create Room`, `Invite QR / Link`, and `Scan QR`.
- **Secondary / Text:** `stone-surface` fill with `ink-primary` text (`Settings`, `Rooms` quick tile, `Enter Code`), or borderless `TextButton` (`52dp` height in modal sheets, `ink-secondary` text) for modal dismissals (`Cancel`, `Close`).

### Switches & Settings Rows
- **Style:** Full-width rows inside `SettingsSheet` separated by `1dp` `rule-line` dividers (`14dp` vertical padding on switch rows, `18dp` on action rows), pairing `18sp` Bold (`title`) labels with Material 3 `Switch` controls.
- **Auto-Tracking Switch:** `forest-green` checked track with `stone-elevated` checked thumb; `stone-surface` unchecked track with `ink-secondary` unchecked thumb.
- **Dark Mode Switch:** `ink-primary` checked track with `putty-ground` checked thumb; `stone-surface` unchecked track with `ink-secondary` unchecked thumb.

### Chips & Segmented Controls
- **Style:** Room selector tabs use `48dp` minimum height, `14dp` radius, `16dp` horizontal padding (`ink-primary` active / `stone-surface` inactive; `vermilion` with `on-vermilion` text for `+ New Room`).
- **Segmented Toggle:** `Today` / `This Week` switch sits inside a `stone-surface` container (`14dp` radius, `4dp` inner padding) with `44dp` min-height tabs and an `11dp` `ink-primary` active thumb.

### Cards & Walk Containers
- **Corner Style:** `18dp` outer card (`WalkSessionItem`, live walk card, selected calendar card); `16dp` for `DayRowItem` and onboarding checklist cards.
- **Background:** `stone-surface`, housing `14dp`-clipped `day-map-canvas` map thumbnails (`176dp` height).
- **Shadow Strategy:** Flat (`0dp` shadow); relies on `stone-surface` contrast against `putty-ground`.
- **Internal Padding:** `12dp` around media cards; `16dp–18dp` on text-only rows.

### Inputs / Fields
- **Style:** Material 3 `OutlinedTextField` inside `stone-elevated` modal sheets, `singleLine = true`, `10dp–14dp` vertical stack spacing, `imePadding()` on sheet containers.
- **Focus & Actions:** Paired with bottom `52dp` Cancel / Save action row (`10dp` gap).

### Navigation
- **Top Bar:** `putty-ground` bar with `18sp` Bold date/section title on the left and a `48dp`-tall `stone-surface` `Settings` pill (`14dp` radius, `18dp` outlined gear icon) on the right.
- **Bottom Bar:** `1dp` `rule-line` top divider above three equal-width `54dp` solid pill tabs (`Today`, `Overview`, `Rooms`, `16dp` radius, `8dp` gap). Active tab uses `ink-primary` fill with `putty-ground` text; inactive tabs use `stone-surface` fill with `ink-secondary` text.

### Signature Component: Dual-Mode Route Map (`OsmRouteMapView` / `RoutePathThumbnail`)
- **Tiles & Canvas:** OpenStreetMap Mapnik tiles (`TileSourceFactory.MAPNIK`, zoom `4.0–18.0`) over `day-map-canvas`, falling back to a custom Canvas path when fewer than two GPS points exist.
- **Dark Map Filter:** When `TrailPalette.isDark` is true, `OsmRouteMapView` applies a luminance-preserving `ColorMatrixColorFilter` (`[0.4943, -1.2301, -0.1242, 0, 239.7; -0.3657, -0.3701, -0.1242, 0, 239.7; -0.3657, -1.2301, 0.7358, 0, 239.7; 0, 0, 0, 1, 0]`) to `tilesOverlay` so map backgrounds invert onto charcoal while retaining green parks, amber roads, and blue water; Light Mode clears the filter (`null`).
- **Route Trace:** Two-pass polyline with a `17px` `map-casing` halo under a `10px` `vermilion-route` core, anchored by `14dp` `map-casing`-stroked circular markers (`forest-green` Start, `vermilion-route` Finish).

## Do's and Don'ts

### Do:
- **Do** default to the matte charcoal palette (`putty-ground`, `stone-surface`, `stone-elevated`) and preserve the `Putty & Vermilion` light tokens (`*-light`) via `SettingsSheet`, with zero drop shadows.
- **Do** pair every solid `vermilion` container with `on-vermilion` (`TrailPalette.OnVermilion`) rather than `StoneElevated` or `#FFFFFF`.
- **Do** enforce `tnum` tabular figures on all step counts, metrics, and chart values, keeping every text style at `14sp` or larger.
- **Do** maintain at least `48dp` touch height (`54dp–60dp` for tabs and primary actions) across all interactive elements.
- **Do** restrict `forest-green` to goal-met progress/totals, `#1` leaderboard rank, active auto-tracking toggle, connected sync status, and walk start markers.
- **Do** frame OpenStreetMap routes with a `map-casing` stroke underneath the `vermilion-route` line, using the luminance-preserving `ColorMatrixColorFilter` in Dark Mode and unfiltered Mapnik tiles in Light Mode.

### Don't:
- **Don't** introduce pure-black `#000000` backgrounds, neon accents, glowing progress effects, or uncalibrated fourth brand colors.
- **Don't** use naive negative RGB inversion (`-1` matrix diagonal) on map tiles, which turns parks magenta and water orange.
- **Don't** add `11px` uppercase eyebrows, micro-kickers, or low-contrast hairline text links.
- **Don't** use elevation drop shadows or glassmorphic blur on cards, buttons, or navigation bars.
