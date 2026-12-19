# Dependency & Permission Audit

## Runtime Dependencies (`gradle/libs.versions.toml`)
- `androidx.core:core-ktx` (`1.10.1`)
- `androidx.lifecycle:lifecycle-runtime-ktx` & `lifecycle-runtime-compose` (`2.6.1`)
- `androidx.activity:activity-compose` (`1.8.0`)
- `androidx.compose:compose-bom` (`2026.02.01`) — `ui`, `ui-graphics`, `material3`
- `com.google.protobuf:protobuf-java` (`4.33.6`) — **Required** for AAP wire messages.
- `org.conscrypt:conscrypt-android` (`2.6.1`) — **Required** for AAP TLS handshake & 16 KB page-size compatibility.
- **Assessment:** Zero bloated networking, DI, image-loading, or analytics SDKs. Dependency footprint is minimal and purposeful.

## Manifest Permissions (`app/src/main/AndroidManifest.xml`)
- `INTERNET` — Required by Android for loopback (`127.0.0.1`) and local Wi-Fi (`192.168.1.1`) sockets.
- `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE`, `CHANGE_NETWORK_STATE` — Required for `WifiNetworkSpecifier` & dash network binding.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — Required by Android for `WifiManager.getScanResults()` + local GPS trip tracking.
- `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `FOREGROUND_SERVICE_LOCATION`, `FOREGROUND_SERVICE_MICROPHONE`, `WAKE_LOCK`, `POST_NOTIFICATIONS` — Required for stable screen-off projection.
- `ANSWER_PHONE_CALLS`, `READ_PHONE_STATE` — Required for joystick call answering.
- `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS` — Required for Gemini voice assistant via handlebar joystick.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — Prevents OEM battery savers from killing active navigation projection.
