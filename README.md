# Ai Cleaner

**Smart Clean. More Space.**  
A privacy-first, 100% offline Android storage manager and device cleaner built with Kotlin and Jetpack Compose.

---

## Core Highlights

- **100% Offline & Zero Network Permissions**: `INTERNET` and `ACCESS_NETWORK_STATE` are explicitly stripped from the merged `AndroidManifest.xml`. Every scan, duplicate hash, photo analysis, and vault operation stays strictly on your device.
- **Deep Storage Cleaning (All Files Access + SAF Fallback)**:
  - Finds temporary junk, hidden `.thumbnails` cache bloat, 0-byte stubs, obsolete APKs, empty folders, and uninstalled app leftovers via Android 11+ **All Files Access** (gated behind a prominent in-app disclosure).
  - Includes an optional **SAF-Only Fallback Mode** in Privacy Center and native **Android Photo Picker** support for users who prefer folder-scoped access.
- **Exact & Visual Duplicate Detection**: SHA-256 exact duplicate finder, burst/blurry photo review, similar video detection, and swipe-to-triage photo cleanup.
- **Safe Trash Vault & Protected Whitelist**: Reversible deletion with configurable 7d / 15d / 30d retention, plus custom folder/extension whitelist rules so personal files are never auto-cleaned.
- **Apps Overview & Guided Cache Cleanup**: Inspect installed app sizes, dormant apps, and growth trends; open native Android App Info, Notification History, and per-app mute settings with zero invasive services.
- **Offline Privacy & Device Tools**: Hardware-backed Android Keystore Private Media Vault, EXIF GPS metadata scrubber, URL tracker stripper, offline charging/battery telemetry, and hardware diagnostics.
- **Frosted Liquid Glass UI & 6-Theme Appearance Gallery**: System-wide translucent Frosted Liquid Glass interface with a floating glass navigation capsule, defaulting to **Pure AMOLED Glass** (`#000000`) alongside *Ocean Glass*, *Midnight Glass*, *Soft Slate*, *Emerald Glass*, and a classic flat **Crisp Emerald Light** theme — plus bilingual English/Hindi support, Quick Settings Tile, and Home Screen Widget. See [CHANGELOG.md](CHANGELOG.md) for full release notes.

---

## Permissions Explained

| Permission | Purpose | Optional / Fallback |
|---|---|---|
| `MANAGE_EXTERNAL_STORAGE` | Full offline scanning of shared storage (junk, duplicates, obsolete APKs, empty folders, residual leftovers). Requested only after prominent in-app disclosure. | Yes — users can use **SAF Folder Picker**, **Photo Picker**, or enable **SAF-Only Fallback Mode** in Privacy Center. |
| `PACKAGE_USAGE_STATS` | Reads official Android `StorageStatsManager` app/cache sizes and dormant app age. | Yes — App Manager still lists apps and opens Android App Info without it. |
| `POST_NOTIFICATIONS` | Optional local low-storage alerts (85% / 95%) and weekly summaries on Android 13+. | Yes — all core features work with notifications disabled. |
| `USE_BIOMETRIC` | Protects optional App Lock and encrypted Private Media Vault. | Yes — PIN fallback supported. |

**Explicitly excluded:** No `INTERNET`, no `ACCESS_NETWORK_STATE`, no `BIND_NOTIFICATION_LISTENER_SERVICE`, no Accessibility services, no Contacts/SMS/Call Log permissions, and no analytics or ad SDKs.

---

## Building & Signed Releases

### Local Debug Build

```bash
gradle :app:assembleDebug
```

### Automated Signed Releases (GitHub Actions)

The repository includes a GitHub Actions workflow (`.github/workflows/build-apk.yml`) that builds, verifies (`apksigner` and `jarsigner`), and publishes both a signed Release APK (`:app:assembleRelease`) and a Google Play App Bundle (`:app:bundleRelease`) on pushes to `main` or manual workflow dispatch.

Configure the following repository secrets in **Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64` — Base64-encoded `.jks` / `.keystore` upload keystore
- `KEYSTORE_PASSWORD` — Keystore password
- `KEY_ALIAS` — Signing key alias
- `KEY_PASSWORD` — Signing key password

---

## Architecture & Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Adaptive Navigation (Bottom Bar / Navigation Rail)
- **Architecture**: MVVM with `StateFlow`, Coroutines, Room Database, and Jetpack DataStore
- **On-Device ML & Media**: TensorFlow Lite (bundled quantized MobileNet V1), AndroidX Media3 Transformer, ExifInterface
- **Security**: Android Hardware Keystore (`AES-256-GCM`), BiometricPrompt, `FLAG_SECURE` screen protection
