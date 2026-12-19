# AGENTS.md — Guerilla Project Memory

## Product Identity
- **Product Name:** **Guerilla**
- **Purpose:** 100% local, zero-drop Android Auto → Royal Enfield Tripper Dash navigation & motorcycle companion.
- **#1 Priority:** Uninterrupted Maps & Navigation projection (no mid-ride drops or reconnect loops).
- **License:** GNU AGPL-3.0 (preserving `LICENSE` and `NOTICE` upstream attributions; independent brand with no OEM affiliation).

## Installed Design Skills (`.agents/skills/`)
- `ui-master` (orchestration, zero pills, no icon box fills)
- `ui-anti-slop`, `ui-layout-responsive`, `ui-motion`, `ui-accessibility`, `ui-visual-qa`, `ui-assets`
- `frontend-design` (distinctive typography-driven composition)
- `web-design-guidelines` (accessibility, focus, contrast)
- `emil-design-eng` (purposeful fast `ease-out` transitions & press feedback)

## Build & Verification Rules
- Branch: `reinvention` (`main` preserved at original REau `0.4.1`).
- Windows Gradle command:
  `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'; $env:ANDROID_HOME = 'C:\AndriodStudio'; .\gradlew.bat <task> --dependency-verification=lenient`
- `allWarningsAsErrors = true` and `lint.warningsAsErrors = true` are enforced.
- Never rewrite working `aa/` or `dash/protocol/` wire logic without hardware verification.
