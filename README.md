# Ai Cleaner

**Smart Clean. More Space. See every file before it's gone.**  
A privacy-first, 100% offline Android storage manager and device cleaner built with Kotlin and Jetpack Compose.

- **Privacy Policy:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) • Hosted page: `https://shantheai.github.io/AiCleaner/privacy-policy.html`
- **Play Store & Release Guide:** [PLAY_STORE_SUBMISSION.md](PLAY_STORE_SUBMISSION.md)
- **Release Notes:** [CHANGELOG.md](CHANGELOG.md)

---

## Core Highlights

- **100% Offline & Zero Network Permissions**: `INTERNET` and `ACCESS_NETWORK_STATE` are explicitly stripped from the merged `AndroidManifest.xml`. Every scan, duplicate hash, photo analysis, and vault operation stays strictly on your device.
- **Deep Storage Cleaning & "Demystify Other"**:
  - Finds temporary junk, hidden `.thumbnails` cache bloat, 0-byte stubs, obsolete APKs, empty folders, and uninstalled app leftovers via Android 11+ **All Files Access** (gated behind a prominent in-app disclosure), with **SAF-Only Fallback Mode** and **Android Photo Picker** support (Android 7–10 uses SAF directly with zero legacy storage permissions).
  - **"Demystify Other"** inspects mystery `.dat`/`.bin`/extensionless files using binary Magic Bytes headers with plain-language explanations while automatically excluding OS, hidden, keystore, and active database sidecar files.
- **Honest Accounting, Reversible Safe Trash & Honest Motivation**: Moves local deleted files into app-private internal Safe Trash (`files/ai_cleaner_trash`) with configurable 7d / 15d / 30d retention, reports real before-and-after `StatFs` free-space deltas, and shows verified lifetime savings with calm weekly streaks and real-world storage equivalents (songs, photos, or 1080p video hours).
- **Duplicates, Duplicate Watch & Pre-Edit Backup Review**: SHA-256 exact duplicate finder with **Duplicate Watch** (hash-set post-clean monitoring + strict 7-day notification cap), **Pre-Edit Backup Cleaner** (strict original↔edited pair matching & editor backup folders, always `REVIEW_FIRST`), burst/blurry photo triage, and custom Protected Whitelist rules with `*` / `?` glob wildcards.
- **Opportunistic AVIF, WebP & JPEG Photo Compression**: On-device photo and video compression featuring a 3-tier **JPEG / WebP / AVIF** selector with opportunistic native AVIF encoding on supported Android 14+ devices (pure-Kotlin ISO-BMFF packaging + live decode verification) and automatic WebP fallback.
- **Heavy + Forgotten Apps (90+ Days) & Honest Memory Inspector**: Surfaces large user-installed apps untouched for 90+ days with direct Uninstall and App Info shortcuts, alongside growth tracking and honest live `ActivityManager.MemoryInfo` telemetry — zero "RAM Booster" claims.
- **Offline Privacy & Hardware Tools**: Streaming AES-256-GCM Hardware Keystore Private Media Vault, optional `FLAG_SECURE` screen protection (off by default so screenshots work normally), EXIF GPS metadata scrubber, URL tracker stripper, passphrase-encrypted settings backup (`AI_CLEANER_ENC_V2` with 100,000 PBKDF2 iterations), offline battery & charging hub, and hardware diagnostics.
- **Frosted Liquid Glass UI & 6-Theme Appearance Gallery**: Translucent Frosted Liquid Glass interface defaulting to **Pure AMOLED Glass** (`#000000`) alongside *Ocean Glass*, *Midnight Glass*, *Soft Slate*, *Emerald Glass*, and flat **Crisp Emerald Light** — plus bilingual English/Hindi support, Quick Settings Tile, and Home Screen Widget.

---

## Permissions Explained

| Permission | Purpose | Optional / Fallback |
|---|---|---|
| `MANAGE_EXTERNAL_STORAGE` (Android 11+) | Full offline scanning of shared storage (junk, duplicates, obsolete APKs, empty folders, residual leftovers). Requested only after prominent in-app disclosure. | Yes — users can use **SAF Folder Picker**, **Photo Picker**, or enable **SAF-Only Fallback Mode** in Privacy Center. Android 7–10 devices use SAF directly without legacy storage permissions. |
| `PACKAGE_USAGE_STATS` | Reads official Android `StorageStatsManager` app/cache sizes and dormant app age. | Yes — App Manager still lists apps and opens Android App Info without it. |
| `POST_NOTIFICATIONS` (Android 13+) | Optional local low-storage alerts (85% / 95%) and weekly summaries. | Yes — all core features work with notifications disabled. |
| `USE_BIOMETRIC` | Protects optional App Lock and encrypted Private Media Vault. | Yes — PIN fallback supported. |
| `KILL_BACKGROUND_PROCESSES` | Powers the manual, user-tapped *Trim background apps* maintenance action in Memory Inspector with measured available RAM deltas. | Yes — manual-only, never runs in the background. |

**Explicitly excluded:** No `INTERNET`, no `ACCESS_NETWORK_STATE`, no `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE`, no `BIND_NOTIFICATION_LISTENER_SERVICE`, no Accessibility services, no Contacts/SMS/Call Log permissions, and no analytics or ad SDKs.

---

## Building & Signed Releases

### Local Debug Build (Fresh Clone Ready)

Ai Cleaner ships with the Gradle 9.3.1 wrapper (`./gradlew`) and a non-invasive `ensureDebugKeystore` pre-build task that automatically bootstraps a local `debug.keystore` on fresh clones (decoding `debug.keystore.base64` if present, copying `~/.android/debug.keystore`, or generating a fresh local debug keystore via `keytool`):

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

### Automated CI & Tag-Gated Signed Releases (GitHub Actions)

`.github/workflows/build-apk.yml` runs on pull requests, pushes to `main`, `v*` version tags, and manual `workflow_dispatch`:
- **`verify` job**: Runs the full JVM + Robolectric unit test suite (`:app:testDebugUnitTest`) and Android Lint (`:app:lintDebug`).
- **`build-release` job**: Builds and cryptographically verifies (`apksigner` and `jarsigner`) both the signed Release APK (`:app:assembleRelease`) and Play Store AAB (`:app:bundleRelease`), uploading them as Actions workflow artifacts on `main` pushes and publishing a public GitHub Release **only on `v*` version tags or manual `workflow_dispatch`**.

Configure the following repository secrets in **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — Base64-encoded `.jks` / `.keystore` upload keystore
- `KEYSTORE_PASSWORD` — Keystore password
- `KEY_ALIAS` — Signing key alias
- `KEY_PASSWORD` — Signing key password

---

## Architecture & Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Adaptive Navigation (Bottom Bar / Navigation Rail)
- **Architecture**: MVVM with `StateFlow`, Coroutines, Room Database (schema v10 with exported schemas & non-destructive migrations v1→v10), and Jetpack DataStore
- **On-Device ML & Media**: TensorFlow Lite (bundled quantized MobileNet V1), AndroidX Media3 Transformer, ExifInterface
- **Security**: Android Hardware Keystore (`AES-256-GCM` streaming vault), PBKDF2-HMAC-SHA256 backups, BiometricPrompt, `FLAG_SECURE` screen protection, allowlisted external intent routing
- **License**: [Apache License 2.0](LICENSE)
- **Workspace Note**: Google Play and Android identify the app by `applicationId = "com.aicleaner.shan"`. Compile-time `namespace = "com.example"` and root `metadata.json` are preserved strictly for Google AI Studio workspace compatibility and never enter or affect the compiled APK/AAB (see Part 3 of [PLAY_STORE_SUBMISSION.md](PLAY_STORE_SUBMISSION.md) for optional standalone post-export refactoring steps).
