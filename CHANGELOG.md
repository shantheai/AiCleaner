# Changelog

All notable changes to **Ai Cleaner** are documented in this file.

---

## [2.1.3] — Memory Inspector, 6-Section Battery Hub, Persistent Files & Clean Re-Scan

**Release Tag:** `v2.1.3` • **Version Code:** `24`

### New Features & Upgrades
- **Always-Visible Clean Tab Re-Scan**: Added a frosted glass Re-scan button in the Clean tab header plus a contextual Re-scan bar beneath the `Quick | Deep` toggle so switching scan modes can immediately re-scan even when cleanup items are already selected.
- **Persistent Files Tab & Silent Background Auto-Refresh**: Persisted the last scan's file distribution and category counts locally (Room v9 non-destructive migration) so the donut chart and category tiles never reset to `0` on app restart, paired with throttled silent background auto-refresh when storage access is granted.
- **Dedicated Memory Inspector Window**: Tapping the Memory ring on Home now opens a dedicated Frosted Liquid Glass Memory Inspector displaying live Android RAM telemetry (Total, Used, Available, Low-Memory threshold), ranked recently active & installed apps, one-tap guided Android App Info Force Stop, and safe background process trimming with honest available-RAM delta reporting.
- **Upgraded 6-Section Battery & Charging Hub**: Rebuilt Tools → Battery & Charging with scrollable frosted glass sub-tabs (*Overview*, *Charging*, *Health*, *Usage*, *Thermal*) plus a top-right *Battery Settings* view:
  - Fixed the 6-metric telemetry grid (*Power*, *Voltage*, *Current*, *Health*, *Temperature*, *Thermal*) so labels and tabular readings never clip or truncate.
  - Added locally persisted **Charging Session History**, honest time-to-80% / 100% estimates, and `80% / 85% / 90% / 100%` reminder-only charge targets.
  - Added a **Battery Health Laboratory** with API-guarded Android 14+ cycle count, rated vs. estimated capacity provenance, local voltage trend chart, and a transparent **Diagnostics Availability Panel** (`Available`, `Estimated`, `Unsupported`, `Permission required`).
  - Added **Usage Analytics** (`%/hr` drain rate, `6h / 24h / 7d` real local battery-level charts, and opt-in foreground screen-time insights) and a **Thermal Monitor** with configurable temperature & smart alert thresholds.

---

## [2.1.2] — Frosted Liquid Glass Redesign & Curated 6-Theme Gallery

**Release Tag:** `v2.1.2` • **Version Code:** `23`

### Visual & UI Redesign
- **System-Wide Frosted Liquid Glass Design**: Introduced a unified, luminous translucent glass design language across all five tabs (*Home*, *Clean*, *Files*, *Tools*, *Settings*) and detail screens, featuring multi-layer frosted surfaces, directional specular bevels, soft ambient depth shadows, and generous squircle geometry.
- **Floating Liquid Glass Navigation Capsule**: Detached floating bottom navigation dock hovering cleanly above Android gesture navigation insets with a glossy elevated active pill indicator (and adaptive Material 3 Navigation Rail on tablets and foldables).
- **Refined Home, Clean & Settings Surfaces**:
  - **Home**: Floating circular frosted Search orb, luminous sky-blue & mint-emerald rounded storage/memory ring gauges, pill-rounded two-tone storage bar, glossy sky-blue *Quick clean* capsule, frosted *Scan for cleanups* pill, and 4 separate floating 2×2 Liquid Glass Bento cards (*Sleep Mode*, *Tips*, *Media*, *Apps*).
  - **Clean**: Floating frosted *Safe Trash* header capsule, full-width recessed Liquid Glass `Quick | Deep` segmented capsule toggle, and circular frosted icon badges inside the unified cleanup checklist sheet.
  - **Settings**: Custom animated Frosted Liquid Glass switches, recessed `7d | 15d | 30d` retention capsule, and a 2×3 visual Theme Swatch Gallery.
- **New Frosted Liquid Glass Adaptive App Icon**: Replaced the launcher icon with a custom full-bleed ocean-blue to emerald-teal adaptive icon showcasing a diagonal frosted liquid glass broom inside a translucent halo ring, complete with Android 13+ themed monochrome icon support and updated *About Ai Cleaner* branding.

### Curated 6-Theme Appearance Gallery
- **AMOLED Glass (Default)**: Pure `#000000` OLED black canvas paired with luminous frosted glass panes for maximum contrast and OLED power efficiency.
- **Ocean Glass**: Deep ocean-blue to emerald-teal atmospheric gradient harmonized with the new app icon.
- **Midnight Glass**: Deep slate-obsidian canvas with subtle cool blue ambient refraction.
- **Soft Slate**: Airy charcoal-slate glass surfaces with crisp frosted borders.
- **Emerald Glass**: Deep pine-emerald obsidian with translucent mint-glass accents.
- **Emerald Light (Normal)**: Clean flat Material 3 light theme (`#F5F7FA` canvas, `#FFFFFF` cards, `#10A85B` emerald CTA) for users who prefer a classic non-glass look.
- Full support for **Reduced Transparency**, **Reduced Motion**, and **High Contrast** accessibility toggles across every theme.

### Storage Access, Privacy & Safety
- **Restored All Files Access with Prominent Disclosure & SAF Fallback**: Android 11+ `MANAGE_EXTERNAL_STORAGE` deep scanning (hidden `.thumbnails` bloat, temporary junk, empty folders, obsolete APKs, uninstalled app leftovers) is gated behind a transparent in-app disclosure, with a built-in **SAF-Only Fallback Mode** and zero-permission Android Photo Picker option.
- **100% Offline & Play Protect Hardened**: `INTERNET` and `ACCESS_NETWORK_STATE` remain stripped from the merged manifest; zero analytics, zero ads, and zero cloud uploads.

---

## [2.1.1] — Play Protect Hardening & Privacy Architecture

**Version Code:** `22`

- Hardened Play Protect compliance by removing invasive background listener patterns, non-exporting internal automation receivers, and verifying zero network permissions in the merged manifest.
- Added Apps Overview, Sleep Mode guidance, Smart Tips, Media Overview, and repeatable Home scan controls.
- Verified automated signed Release APK and Google Play AAB CI/CD builds with `apksigner` and `jarsigner` checks.
