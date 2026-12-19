# Current Architecture

## High-Level Data Flow
```
[Phone: Android Auto App]
        │  TCP 127.0.0.1:5277 + Conscrypt TLS + AAP Protobuf
        ▼
   AaReceiver (aa/) ──► VideoDecoder (MediaCodec)
        │                       │ (SurfaceTexture)
        │ Nav / Media / Call    ▼
        │ metadata        DashCompositor (video/, OpenGL ES)
        │                 + Overlays (CallCard, VolumeCard, Legend)
        ▼                       │ (MediaCodec H.264 + RTP)
   DashSession ◄── VideoLoop ◄──┘
        │
        │  UDP K1G TLV + RSA/AES-256 (WifiNetworkSpecifier)
        ▼
[Royal Enfield Tripper Dash (192.168.1.1)]
```

## Key Subsystems
- **Entry & Lifecycle:** `REauApp.kt` (process init, crash/exit reporting, encrypted pairing warm-up) and `MainActivity.kt` (single-activity host).
- **Foreground Service:** `service/ProjectionService.kt` (`connectedDevice | microphone | location`), wake/Wi-Fi locks (`ProjectionLocks.kt`), and `ProjectionMachine.kt` (dual-side state machine for `AaLinkState` and `DashLink`).
- **Integration Coordinator:** `service/LiveSides.kt` (1,470+ lines wiring `AaReceiver`, `DashCompositor`, `VideoLoop`, `DashSession`, `JoystickMap`, `PhoneCalls`, and `PhoneStatusReader`).
- **Android Auto (`aa/`):** 100+ files implementing AAP transport, Conscrypt TLS handshake, Protobuf message handling (`aa/proto/`), H.264 decoding, audio/mic routing, and joystick-to-AA key/wheel mapping.
- **Tripper Dash (`dash/`):** K1G TLV packet codec (`dash/protocol/`), RSA/AES-256 auth, `WifiNetworkSpecifier` per-socket network binding (`DashWifiManager.kt` — deliberately avoids `bindProcessToNetwork`), `SilenceHold` / `QuietGrace` / `ReconnectPace` link stability, and `DashReadings` telemetry store.
- **Local Persistence:** `KeystoreBackedPrefs.kt` (encrypted dash SSID/password), `SettingsStore.kt` (`SharedPreferences`), and `TripRepository.kt` (local JSON trip history).
