# Project Overview

## Summary
This workspace contains the **REau** Android application (`com.reau.app`, `minSdk = 29`, `targetSdk = 36`, Kotlin 2.2.10, Jetpack Compose + Material 3), an AGPL-3.0 motorcycle infotainment bridge that projects a phone's Android Auto session onto a **Royal Enfield Tripper Dash** over the dash's local Wi-Fi hotspot (`192.168.1.1`) while forwarding turn-by-turn maneuvers, media/call metadata, and handlebar joystick inputs.

## Modules & Structure
- `:app` — Main Android application (`app/src/main/java/com/reau/app/`).
- `:macrobenchmark` — Startup benchmark and Baseline Profile generator (`macrobenchmark/`).
- `scripts/` — 125 Python analysis, emulator, stub, and ride-log inspection scripts.

## Current Branch Context
- `main` holds the upstream REau commit (`0.4.1`).
- `reinvention` is the active development branch for the complete brand, design, and architectural reinvention.
- Earlier in this session, a preliminary prototype pass removed `weather/`, `web/`, `card/`, `update/`, `LogViewerScreen`, and `KeepAlive*` and added `trips/` and `ui/cockpit/`. Under the Master Project Mission, we are now performing a full brand, visual, and architectural reinvention from first principles while preserving the proven connectivity and protocol core.

## License & Legal Constraints
- **GNU AGPL-3.0** ([LICENSE](LICENSE), [NOTICE](NOTICE)).
- Incorporates code from **OpenCfMoto** (AGPL-3.0), **EstrelaAustral** (Apache-2.0), **NorthStar** (Apache-2.0), **better-dash**, **recon-dash**, and **open-dash**.
- All AGPL-3.0 and attribution notices must be preserved; the new brand must not imply affiliation with Royal Enfield, Google, or Waze.
