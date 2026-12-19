# DESIGN.md — Guerilla Field Instrument System

## Philosophy
Guerilla is a calm, tactile motorcycle touring companion for Royal Enfield Tripper Dash (K1G) riders. Instead of imitating sci-fi dark dashboards, glowing cards, or generic Material settings templates, it borrows from physical motorcycle instruments: waxed roadbooks, matte enamel badges, and precision camera dials.

- **Zero AI tropes:** No cool blue-grey dark mode, no neon red, no monospace terminal readouts, no pill-badge soup, no nested rounded card boxes, no wireframe box icons, no walls of amber warnings.
- **One unmistakable silhouette:** The centerpiece of the app is the authentic **circular Tripper Dash dial** with subtle architectural radial tick marks and live mirrored map inside the circle.
- **Calm before the ride:** Every screen strips chrome down to typography, negative space, crisp `1dp` warm rules, and one purposeful action in the thumb zone.

## Color Tokens

### Night Asphalt (Dark)
- Canvas: `#121210`
- Elevated surface / sheet: `#1C1B18`
- Subtle press / track: `#25231F`
- Primary ink: `#F2EDE3`
- Secondary stone: `#9E988D`
- Hairline rule: `#2D2B26`
- Primary accent (**Signal Terracotta**): `#E56B3E`
- Connected / ready (**Field Sage**): `#68B37B`
- Caution (**Warm Ochre**): `#DBA13D`
- Error (**Rust**): `#E26658`

### Paper Roadbook (Light)
- Canvas: `#F4F0E7`
- Elevated surface / sheet: `#FCF9F2`
- Subtle press / track: `#EAE5D9`
- Primary ink: `#151412`
- Secondary stone: `#686258`
- Hairline rule: `#DAD4C7`
- Primary accent (**Signal Terracotta**): `#C44820`
- Connected / ready (**Field Sage**): `#347043`
- Caution (**Warm Ochre**): `#9B630C`
- Error (**Rust**): `#B83B2E`

## Typography
- **Display & Editorial Titles:** `Fraunces` (500 / 600, tight `-0.02em` tracking) — headlines, dial states, journal totals, section titles.
- **UI, Controls & Telemetry:** `Hanken Grotesk` (400 / 500 / 600, `tnum` tabular numerals on timers, distances, and speeds).
- **Credentials Only:** `JetBrains Mono` reserved strictly for Wi-Fi SSID and password inputs.

## Architecture (3 Spaces + Unified Sub-Screens)
1. **Ride** (`GuerillaRideScreen`) — Expressive `Fraunces` status headline, interactive circular Tripper Dash dial (tap to fit map), open 3-column live/readiness strip, single hairline blocker line opening the calm Readiness Sheet, glove-friendly `56dp` primary action bar (`Start ride` / `Cancel` / `Lock` + `Stop ride`).
2. **Journal** (`GuerillaJournalScreen`) — Editorial total distance hero (`Fraunces` 48sp), real `DashReport` bike snapshot (`Fuel range`, `ABS mode`, `Low fuel`, firmware), hairline-separated chronological ride log with Ride Detail sheet.
3. **Setup** (`GuerillaSetupScreen`) — 2×2 open hairline grid (`Dash fit` with live mini dial, `Bike Wi-Fi`, `Handlebar`, `Health & perms`), unboxed calm preference lists with inline underline tabs and Signal Terracotta toggles.
4. **Secondary Screens** (`GuerillaSecondaryScreens`) — `GuerillaWifiScreen`, `GuerillaFitScreen`, `GuerillaJoystickScreen`, `GuerillaPermissionsScreen`, `GuerillaAboutDataScreen`, `GuerillaLockScreen` (hold-to-unlock rain/pocket shield).
