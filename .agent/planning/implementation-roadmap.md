# Implementation Roadmap — Guerilla Reinvention

## Phase A: Brand Identity & Design System Foundation
1. Create `GuerillaTheme` (`Color.kt`, `Theme.kt`, `Type.kt`) implementing Tachometer Red & Graphite (`#0F1012`, `#181A1E`, `#E53935`).
2. Create custom `Guerilla` app icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_stat_reau.xml` -> Guerilla monogram) and update `app_label` to **Guerilla** (`strings.xml` + `values-pt/es/hi`).
3. Build reusable Precision Instrument Cluster components (`InstrumentDivider`, `InstrumentRow`, `StatusIndicator`, `ActionBarButton`) with **zero pills** and **no icon box fills**.

## Phase B: Full Clean-Room UI Reinvention (All Screens)
1. **Primary 3-Tab Shell (`GuerillaShell`):** `Ride` | `Bike` | `Settings` with clean bottom bar and `1dp` top hairline.
2. **Ride Screen (`RideScreen`):** Navigation-first open layout — Live Map Preview, Connection Status strip (Phone/AA & Bike), Active Ride & Fuel Range readouts, inline Setup Checklist, and `56dp` Tachometer Red Connect/Stop button.
3. **Bike & Rides Screen (`BikeScreen`):** Bike telemetry (fuel range, low-fuel alert, firmware/units) + Local Ride History list.
4. **Reinvented Secondary Screens (Clean-Room):**
   - `WifiScreen` (Bike Wi-Fi Pairing)
   - `AndroidAutoScreen` & `FitPanel` (Screen Fit & Fit Assistant)
   - `JoystickScreen` (Handlebar Controls)
   - `ScreenLockScreen` (Pocket Screen Lock)
   - `PermissionsScreen`, `AboutDataScreen`, `TermsScreen`, `CreditsScreen`

## Phase C: Visual QA, Build & Test Verification
1. Inspect all screens for `ui-master` / `ui-anti-slop` compliance (zero pills, zero icon box fills, contrast, touch targets).
2. Run `:app:assembleDebug`, `:app:assembleRelease -PreauDebugSigned=true`, `:app:lintDebug`, and `:app:testDebugUnitTest`.
3. Install on connected `SM_S911B` device and verify launch.
