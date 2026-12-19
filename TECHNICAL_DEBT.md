# Technical Debt & Quality Assessment

## Strengths
- Proven, battle-tested reverse-engineered K1G and AAP protocol implementations with extensive inline engineering notes.
- Strict compiler hygiene (`allWarningsAsErrors = true`, `lint.warningsAsErrors = true`).
- Minimal runtime dependencies.

## Key Technical Debt
1. **God Classes:** `LiveSides.kt` (~1,470 lines), `DashSession.kt` (~2,650 lines), `DashWifiManager.kt` (~1,330 lines), `ProjectionService.kt` (~1,140 lines), and `MainActivity.kt` (~920 lines) concentrate too many responsibilities in single files.
2. **File Fragmentation:** Over 500 small Kotlin files with many single-function micro-files in `service/`, `dash/`, and `ui/`.
3. **State & Navigation:** `MainActivity.kt` manages navigation via nested `mutableStateOf` flags instead of a clean ViewModel + state-driven navigation architecture.
4. **Legacy UI Identity:** Existing `ui/` screens, `Aurum` theme tokens, and `REau` branding/terminology are still present in secondary screens (`WifiScreen`, `JoystickScreen`, `AndroidAutoScreen`, `ScreenLockScreen`, `PermissionsScreen`, `AboutDataScreen`, `TermsScreen`, `CreditsScreen`).
5. **Windows Build Verification:** `gradle/verification-metadata.xml` lacks the Windows `aapt2` checksum, requiring `--dependency-verification=lenient` on Windows hosts.
