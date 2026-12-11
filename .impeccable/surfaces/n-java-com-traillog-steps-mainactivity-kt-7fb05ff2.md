---
version: 1
slug: "n-java-com-traillog-steps-mainactivity-kt-7fb05ff2"
primary_target: "app/src/main/java/com/traillog/steps/MainActivity.kt"
related_targets: ["app/src/main/java/com/traillog/steps/ui/theme/Theme.kt","app/src/main/java/com/traillog/steps/ui/screens/TodayScreen.kt","app/src/main/java/com/traillog/steps/ui/screens/OverviewScreen.kt","app/src/main/java/com/traillog/steps/ui/screens/CompeteScreen.kt","app/src/main/java/com/traillog/steps/ui/screens/SettingsSheet.kt","app/src/main/java/com/traillog/steps/ui/components/RouteMapComponents.kt"]
---

# Surface Brief — TrailLog Android UI

## Mode & Scope
- Mode: `operate`
- Primary Target: `app/src/main/java/com/traillog/steps/MainActivity.kt`

## Direction contract
- THESIS: Replace the generic dark obsidian-and-neon interface with a daylight matte-putty step utility (`#EDEAE2`) anchored by solid carbon-ink (`#141412`) pill buttons, oversized `Today` / `Overview` / `Rooms` bottom navigation, natural daylight OpenStreetMap tiles, and a single vermilion (`#D9441A`) route/progress accent plus forest green (`#1C7C4D`) goal indicator. Refuses dark-neon hero-metric slop, tiny 11px uppercase eyebrows, and tiny low-contrast text actions.
- OWN-WORLD: Matte putty ground `#EDEAE2`, warm stone container `#E2DDD3`, subtle rule `#D1CBC0`, carbon ink `#141412`, muted stone `#55524B`, faint disabled `#948F84`, vermilion `#D9441A`, forest green `#1C7C4D`, light daylight OSM map canvas `#DCE3D6`. Sans-serif tabular typography at generous readable sizes (`15sp–16sp` tabs and primary buttons, `16sp–18sp` rows, `68sp` step hero).
- STORY: Opened once or twice daily in daylight or evening; user scans today's steps and recorded park routes effortlessly, taps oversized buttons (`Today`, `Overview`, `Rooms`, `Yesterday`, `Invite QR`, `Scan / Join`) without hunting small links, and drills into any day's full list of walks in one tap.
- FIRST VIEWPORT: Top bar (`Friday, Dec 12` title + clear `Settings` pill button), giant tabular step count with thick rounded 10dp progress bar and goal status, two big side-by-side quick-action buttons (`Yesterday` showing walk count -> opens Yesterday's walks; `Live Rooms` -> jumps to Rooms), natural light OpenStreetMap route thumbnails, and bottom 3-tab solid pill bar (`Today`, `Overview`, `Rooms` at `16sp` bold, `54dp` height).
- FORM: Candidate 4 (Putty & Vermilion Counter — matte daylight counter utility, raised by split-flap tabular numerals, reference-setting three-value restraint, j-card daylight stock contrast, bitmap-specimen hero step scale); `seed:0754202c9339a2b2`.
- FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
