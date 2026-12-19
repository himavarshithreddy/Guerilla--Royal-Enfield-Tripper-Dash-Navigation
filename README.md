<h1 align="center">Guerilla</h1>

<p align="center">
  <b>Low-power, zero-drop Android Auto navigation for the Royal Enfield Tripper Dash.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10 or newer">
  <img src="https://img.shields.io/badge/License-AGPL--3.0-blue" alt="AGPL-3.0">
  <img src="https://img.shields.io/badge/Languages-EN%20%C2%B7%20PT%20%C2%B7%20ES%20%C2%B7%20HI-555" alt="English, Portuguese, Spanish, Hindi">
</p>

> **About the Name:** **Guerilla** is not a brand or company—the app name is inspired by a weird story about a sleep-deprived silverback **gorilla** who tried reading maps on a round motorcycle dash, threw a banana at a disconnecting Wi-Fi router, and demanded an app that never drops a turn. Built for the **Royal Enfield Tripper Dash** under **GNU AGPL-3.0**, based on the protocol foundation of [REau](https://github.com/murkiriel/reau), with no affiliation to Royal Enfield, Google, Waze, or Meta.

---

## Design & User Experience

Guerilla is shaped around one priority: **getting turn-by-turn navigation onto your motorcycle dash with minimal friction and keeping it alive for the entire ride.**

* **Navigation-First Flow:** Built to minimize taps from launch to active projection so you spend less time on your phone before riding.
* **Glanceable Dark Cockpit:** High-contrast dark visual hierarchy tuned for outdoor sunlight and night riding, with phone appearance and dash day/night signaling managed independently so neither compromises readability.
* **Clean Information Hierarchy:** Reduces visual clutter and onboarding friction while keeping every essential status, alert, and control immediately scannable.
* **Ergonomic Phone Interaction:** Generous touch targets, responsive state transitions, and flexible orientation support so interacting with Android Auto on your phone stays comfortable even when system portrait lock is enabled.
* **Complete Companion Capability:** Supports round-display framing and DPI scaling, handlebar joystick control, live motorcycle telemetry, weather/maneuver info ring, spoken headset alerts, pocket lock mode, and multi-profile configurations—all while keeping mobile data active for maps and audio.

---

## How It Works (Technical Deep Dive)

The Tripper Dash does not run Android Auto natively—it acts as a dedicated Wi-Fi display and telemetry cluster speaking the K1G protocol. Guerilla runs locally on your phone as a real-time **AAP-to-K1G bridge**:

### 1. Android Auto Head Unit Emulation (`127.0.0.1:5277`)
* **Local AAP Client:** Guerilla connects to Android Auto's built-in Head Unit Server over TCP `127.0.0.1:5277` using TLS framing and Protocol Buffers (`ServiceDiscoveryResponse`), announcing itself as a motorcycle head unit (`vehicle_type = 3`).
* **Advertised Channels:** Registers a video sink (`800×480` H.264 baseline @ `30 fps`), input source (touch + scroll wheel + media/nav/call/Assistant keys), sensors (`DRIVING_STATUS`, `NIGHT`), and audio/microphone channels.
* **Process Wake Handling:** Before dialing, Guerilla checks if Android's background freezer suspended the projection process after a prior session and wakes it cleanly so handshakes don't stall.

### 2. Hardware Video Decode & OpenGL ES Circular Compositing
* **Decode & Transform:** Incoming H.264 frames from Android Auto are decoded via hardware `MediaCodec` onto an OpenGL ES texture.
* **Round-Screen Geometry:** `CompositorGl` applies circular masking, scaling, crop positioning, and zoom—plus optional overlays (maneuver/weather info ring, call status, volume, and joystick legend)—so rectangular Android Auto UI fits cleanly inside the round Tripper Dash bezel.
* **Frame-Gated Readback:** Instead of polling `glReadPixels()` at a fixed 20 Hz on static screens, readbacks settle after `3` consecutive frames and reuse preallocated pixel buffers before H.264 re-encoding and RTP packetization.

### 3. K1G Dash Transport & Dual-Network Routing
* **Encrypted Control Plane (UDP `:2000` TX / `:2002` RX):** Performs RSA/AES key exchange (`07 00` / `07 03` → `07 01 01`), switches the dash into navigation video mode, and maintains a `4 Hz` projection heartbeat, `1 Hz` route-card keep-alive, and `15s` first-frame / RX silence watchdogs.
* **RTP Video Stream (UDP `192.168.1.1:5000`):** Streams the re-encoded H.264 video directly to the Tripper Dash decoder.
* **Bidirectional Joystick Input (`09 00`):** Captures handlebar joystick presses, holds, and double-taps from the dash and translates them into AAP key/scroll events.
* **Dual-Network Socket Binding:** Because the bike's Wi-Fi has no internet, Guerilla binds its dash UDP sockets directly to the motorcycle Wi-Fi `Network` handle (`network.bindSocket`), leaving Android's default internet route on **4G/5G mobile data** for Google Maps traffic and music streaming.

---

## Battery & Connectivity Efficiency

Continuous wireless video projection is naturally demanding, especially on phones running **Battery Saver 24/7**. Rather than weakening keep-alives or dropping connections, Guerilla optimizes GPU readback, Wi-Fi locking, location requests, and background loops:

* **GPU & Decoder Tuning:** Frame-gated OpenGL readbacks, preallocated buffers, and `250 ms` decoder output polling cut idle GPU/CPU wakeups and GC pressure.
* **Scoped Wi-Fi Locks:** `WIFI_MODE_FULL_HIGH_PERF` is held only while actively `CONNECTING` or `READY`, rather than staying locked during idle/search.
* **Passive / Fused Location:** Uses `PASSIVE_PROVIDER` in Battery Saver mode (piggybacking on Google Maps' active GNSS instead of running a duplicate `1 Hz` request) and `FUSED_PROVIDER` on Android 12+, reusing recent fixes (`< 15 min`).
* **Coalesced Background Work:** Batched log flushes (`2 s`, skipped when paused), throttled info-ring/weather polling, `3 s` cached system status reads, disabled unused update jobs, and gated diagnostic formatting.

### Measured Results (With Battery Saver Enabled)

| Scenario | Metric | Before Optimization | After Optimization |
|---|---|---|---|
| **15-min Bench (No Dash)** | App CPU time | `2m 42.27s` | **`1m 59.03s` (`-26.6%`)** |
| **15-min Bench (No Dash)** | App wakelock drain | `2.21 mAh` | **`0.348 mAh` (`-84.2%`)** |
| **15-min Bench (No Dash)** | Idle Full Wi-Fi Lock | `15m 39s` (`99.4%`) | **`773 ms` (`0.1%`, `-99.9%`)** |
| **15-min Bench (No Dash)** | System Wi-Fi drain | `4.90 mAh` | **`2.99 mAh` (`-39.0%`)** |
| **16-min Live Ride (Screen Off)** | Video streamed / Drops | — | **`71.44 MB` RTP / `0` drops** |
| **16-min Live Ride (Screen Off)** | Guerilla / Total Phone Drain | — | **`16.8 mAh` / `~4–5%` total** |

---

## Getting Started

1. **Enable Android Auto Head Unit Server:**
   * Open **Android Auto** settings on your phone → tap **Version** 10 times to unlock Developer Mode.
   * Open the **⋮** menu → **Developer settings** → tap **Start head unit server**.
2. **Install Guerilla:**
   * Download `Guerilla-release.apk` from [Releases](../../releases) and install it. *(If migrating from `com.reau.app`, uninstall the older app first so both don't compete for the dash Wi-Fi.)*
3. **Grant Permissions:**
   * Allow Location, Nearby Wi-Fi Devices, Notifications, and **Unrestricted Battery Usage** so Android doesn't suspend projection when your screen turns off.
4. **Ride:**
   * Turn on your bike ignition, open Guerilla, pair your dash Wi-Fi if needed, and start navigation. Keep mobile data enabled for Maps and music.

---

## Building from Source

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'C:\AndriodStudio'
.\gradlew.bat :app:lintVitalRelease :app:assembleRelease -PreauDebugSigned=true --dependency-verification=lenient
```

APK output: `app/build/outputs/apk/release/app-release.apk`

---

## License & Attribution

* Licensed under **GNU AGPL v3.0** ([LICENSE](LICENSE) · [NOTICE](NOTICE)).
* Built upon the reverse-engineered Tripper Dash & Android Auto protocol work of [Murkiriel/reau](https://github.com/murkiriel/reau).
