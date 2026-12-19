# Feature Inventory (Baseline & Current State)

| Feature | Implementation | Status / Notes |
|---|---|---|
| **Android Auto → Tripper Dash Projection** | `aa/AaReceiver`, `video/DashCompositor`, `stream/VideoLoop`, `dash/DashSession` | **Core P0** — Proven hardware/protocol pipeline. |
| **Navigation-First Stability (`SilenceHold` & Auto-Resume)** | `dash/SilenceHold`, `service/ProjectionResume`, `settings/REauSettings` | **Core P0** — Promoted to all builds so brief silences do not drop/reconnect mid-ride. |
| **Screen Fit & Fit Assistant** | `ui/AndroidAutoScreen`, `ui/FitPanel`, `ui/FitAssistant`, `video/FrameFit` | **Core P0** — Calibrates crop/zoom/position for Nav vs. Apps. |
| **Handlebar Joystick Controls** | `aa/JoystickBindings`, `aa/JoystickMap`, `ui/JoystickScreen` | **Core P0** — Map pan/zoom, media, volume, calls, Gemini. |
| **Video HUD Overlays** | `dash/CallCards`, `dash/VolumeCards`, `dash/ActionEcho`, `dash/ActionLegend`, `dash/BatteryPill` | **P1** — Drawn on-dash via `DashCompositor`. |
| **Pocket / Screen Lock Mode** | `ui/ScreenLockScreen`, `ui/ScreenLockMode`, `service/ProximityLock` | **P0** — AMOLED `#000000` lock with proximity dimming. |
| **Motorcycle Telemetry (`DashReadings`)** | `dash/DashReadings`, `dash/DashReport`, `ui/BikeDataGroups` | **P1** — Fuel range (`0C07`), low-fuel alert (`0C05`), firmware/units. |
| **Local Ride & Trip Tracking** | `trips/TripTracker`, `trips/TripRepository` | **P1** — Local duration, distance, avg/max speed, GPS route. |
| **Weather, Browser Mirror, Card Mode, Update Checker, Log Viewer, Keep-Alive Guide** | Previously in `weather/`, `web/`, `card/`, `update/`, `LogViewerScreen`, `KeepAlive*` | **Removed** in earlier cleanup pass (recoverable from `main` branch if ever needed). |
