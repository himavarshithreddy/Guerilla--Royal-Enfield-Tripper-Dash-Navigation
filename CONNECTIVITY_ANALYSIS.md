# Connectivity Analysis

## Android Auto Link (`aa/`)
- **Transport:** TCP `127.0.0.1:5277` (phone's AA Head Unit Server) + TLS via `Conscrypt` (`AapSslContext`) + Protobuf framing (`AapRead`). Also supports legacy AA <= 17.3 call-in (`AaCallsIn`).
- **Media & Recovery:** Decodes H.264 into `DashCompositor`'s `SurfaceTexture`. `VideoRecoveryPolicy`, `VideoSilence`, and `StaleImage` monitor frame health and request keyframes without tearing down the session.

## Tripper Dash Link (`dash/`)
- **Wi-Fi Joining:** `DashWifiManager` uses `WifiNetworkSpecifier` + `ConnectivityManager.requestNetwork()`. Crucially, it binds **only dash UDP sockets** via `Network.bindSocket()` rather than `bindProcessToNetwork()`, preserving cellular internet for Google Maps/Waze on the phone.
- **K1G Protocol:** UDP control (`2000`/`2002`) + RTP H.264 video. RSA public key exchange -> AES-256 session key (`DashAuth`).
- **Stability Mechanisms:**
  - `SilenceHold` holds video frames after 2s of dash silence while keeping 1 Hz heartbeats alive, resuming with a small keyframe when the dash responds (up to 10s `QUIET_WATCHDOG_MS`).
  - `QuietGrace` and `ReconnectPace` prevent reconnect storms when the dash AP is momentarily busy.
  - `LocalAddressRetry` handles rare Android `Network.bindSocket()` refusals.
