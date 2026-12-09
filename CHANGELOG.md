# Changelog

All notable changes to **Ai Cleaner** are documented in this file.

---

## [2.4.1] — Android Device Install Compatibility, Widget Receiver Hardening & v1/v2/v3 Release Signing

**Release Tag:** `v2.4.1` • **Version Code:** `33`

### Android Installation & Packaging Hardening
- **Full v1 + v2 + v3 APK Signing & 16 KB Page Alignment**: Updated the release build pipeline to explicitly align `app-release.apk` on 16 KB page boundaries (`zipalign -P 16 4`) and sign with APK Signature Schemes **v1, v2, and v3** for seamless installation across Android 7–16 devices and strict OEM package installers.
- **Widget Receiver & Quick Settings Tile Manifest Hardening**: Removed unprotected custom broadcast actions and deprecated implicit power broadcast filters from the three exported home-screen widget receivers (retaining explicit-intent refreshes and canonical `APPWIDGET_UPDATE` declarations), and switched `QuickCleanTileService` to the lightweight monochrome vector tile icon (`@drawable/ic_launcher_monochrome`).
- **Offline Notifications, Hindi Localization & Test/Lint Parity**: Included full Hindi translations for all battery notification channels and Aurora Liquid Glass widgets, fixed `StringFormatInvalid` in widget descriptions, tightened external widget routes to 6 public destinations (keeping Safe Trash Vault strictly internal-only), and bumped to `versionName = "2.4.1"` (`versionCode = 33`) for clean in-place upgrades over `v2.4.0`.

---

## [2.4.0] — System-Wide Obsidian Liquid Glass UI Redesign & AGSL Bezel Optics

**Release Tag:** `v2.4.0` • **Version Code:** `32`

### Obsidian Refractive Liquid Glass Engine & Typography
- **Obsidian Glass Default Theme**: Promoted **Obsidian Glass** (`AppThemeMode.LIQUID_GLASS`) to the default fresh-install atmosphere, pairing a pitch-obsidian `#0B0C0E` canvas and 6 drifting luminous rounded pills with coordinate-aware frosted glass refraction across every screen (while preserving *AMOLED Glass*, *Midnight Glass*, *Soft Slate*, *Emerald Glass*, and flat *Crisp Emerald Light* in Settings).
- **Native AGSL + Canvas Optical Engine (`com.example.ui.liquidglass`)**: Built an isolated, zero-dependency native Liquid Glass UI library implementing Glisse-modeled curved bezel ray-bending, live blurred backdrop pill sampling, RGB chromatic dispersion, specular top/bottom rim highlights, and automatic degradation under **Reduced Motion**, **Reduced Transparency**, **High Contrast**, and **Performance Mode**.
- **Geometric Display Typography & Deep Squircle Cards**: Bundled local **Outfit** geometric numerals paired with **Plus Jakarta Sans** headings, **Inter** body labels, and deep `28–34.dp` squircle `GlassCard` surfaces.

### System-Wide Interactive Liquid Glass Controls
- **Floating Traveling Lens Navigation**: Upgraded the bottom dock (`GlassLensNavDock`), tablet/foldable navigation rail (`GlassLensNavRail`), and segmented controls (`GlassTabs`) to share a single spring-driven refracting `GlassLens` pill that glides between destinations.
- **Merging Async Action Buttons (`GlassActionButton`)**: Upgraded Home's repeatable *Scan for cleanups* control to a droplet-merging `GlassActionButton` (floating circular droplet → gooey metaball merge with spinner → center light-up flash + self-drawing checkmark ✓).
- **Slide-to-Confirm Destructive Safety (`GlassSlideToConfirm`)**: Embedded a frosted-to-clear refracting slide-to-confirm track inside permanent clean confirmation dialogs and Safe Trash Empty dialogs (confirming at 90% release or 100% end, plus TalkBack custom confirmation actions).
- **100% System-Wide Control Replacement**: Replaced every raw Material 3 interactive surface across all Home, Clean, Storage, Media, Apps, Vault, Privacy, Diagnostics, Onboarding, and Settings screens with frosted `GlassButton`, `GlassButtonGroup`, `GlassChip`, `GlassCheckbox`, `GlassSwitch`, `GlassRadio`, `GlassSlider`, `GlassSearch`, `GlassInput`, `GlassDialog`, `GlassBottomSheet`, and `GlassToast` primitives.

---

## [2.3.1] — Safe Trash Atomicity, SAF Save-As Restore & Accuracy Polish

**Release Tag:** `v2.3.1` • **Version Code:** `31`

### Safe Trash & Cross-Version Reliability
- **Atomic DB-First SAF Trash Ordering**: Updated `TrashVaultManager.moveSafFileToTrash()` and `CleanerDao.insertTrashItem()` (returning row ID with zero schema change) to persist the tracked Room record *before* deleting the source SAF document via `DocumentsContract.deleteDocument()`. If DB insertion fails, the source document remains untouched; if source deletion fails, both the pending Room row and copied trash file are rolled back cleanly so no deleted document ever sits untracked for the orphan sweeper.
- **SAF "Save As" Restore Fallback (Android 7–10 & SAF-Only Mode)**: Added `TrashRestoreResult.RequiresSafSaveAs` and `restoreFromTrashToUri()` wired to Android's zero-permission `CreateDocument` picker whenever direct filesystem restore is unavailable (Android 7–10 without legacy storage permissions or Android 11+ SAF-Only mode). Restores now work cleanly across all supported API levels, and canceling the picker leaves the file intact in Safe Trash.

### Simulator Parity & Transparent Disclosures
- **Dry-Run Cleanup Simulator Parity**: Added an explicit exclusion branch for `EXTERNAL_STORAGE` items with missing/blank paths (`"Missing local file path"`) so the pre-clean Dry-Run breakdown matches `CleaningEngine` runtime behavior 1:1.
- **Residual Leftover Visibility Disclosure**: Added an in-app note inside *Folder Explorer*'s **Uninstalled App Leftovers** card when Usage Access is not granted (with a one-tap **Grant Usage Access** shortcut) and clarified package visibility boundaries in documentation: without Usage Access on Android 11+, non-launcher apps absent from `<queries>` and usage stats can still appear as candidates, which is why leftover cleanup remains strictly manual-confirm and whitelist-aware.

---

## [2.3.0] — Deep Audit Hardening, Interactive Storage Treemap, Dry-Run Simulator & Android 15 App Archiver

**Release Tag:** `v2.3.0` • **Version Code:** `30`

### New Competitive Features
- **Dry-Run Cleanup Simulator**: Tap **Dry Run** on the Clean tab before deleting to inspect an exact, zero-mutation breakdown of what will move to Safe Trash, what will be permanently deleted, what requires an Android confirmation prompt, and what stays protected by Whitelist or Safety rules.
- **Interactive Storage Treemap Canvas**: Upgraded *Folder Explorer* with a touch-interactive squarified treemap (`BoxWithConstraints` + Compose `Canvas`) featuring recoverable-ratio tinting, tap-to-inspect details, and breadcrumb drill-down zooming.
- **WhatsApp & Telegram Cleaner Upgrades**: Added age filters (**All**, **30d+**, **90d+**, **180d+**) and one-tap **Compress in Place** for messenger photos with live progress tracking.
- **Swipe-Up to Private Vault & Persistent Swiper Progress**: Upgraded Photo Swiper to 3-way gestures (**Left** = Trash, **Up** = AES-256-GCM Private Vault, **Right** = Keep) with a 3-button action bar, inline PIN setup prompt, and DataStore-persisted session resume across app restarts.
- **Android 15+ OS-Native App Archiver**: Added one-tap **Archive** actions on *Heavy + Forgotten (90+ days)* and dormant user apps using `PackageInstaller.requestArchive()` on Android 15+ (preserving user data, credentials, and launcher icon while reclaiming APK space), with a clean App Info fallback on Android 7–14 or unsupported installers.

### Security, Reliability & Audit Hardening
- **Multi-Signal Residual Leftover Protection**: Hardened `ResidualLeftoverHunter` with direct `getPackageInfo()`, `getInstalledPackages()`, and `UsageStatsManager` checks plus system package prefix exclusions (`com.android.*`, `com.google.android.*`) to prevent false positives for visible installed packages *(note: on Android 11+ without Usage Access granted, non-launcher apps outside `<queries>` visibility may still appear and rely on manual confirmation and Whitelist rules)*.
- **Cooperative Clean Cancellation & SAF Safe Trash**: Upgraded `CleaningEngine` with cooperative `shouldCancel` + `CancellationException` propagation, guaranteed progress cleanup, and real SAF Safe Trash support via `TrashVaultManager.moveSafFileToTrash()`.
- **Atomic Safe Trash Rollback & Non-Colliding Restores**: Added automatic file rollback in `TrashVaultManager` if Room insertion fails, and non-colliding `_restored`, `_restored_1`, `_restored_2` restore targets so existing files are never overwritten.
- **Shredder Hardening**: Replaced predictable nanosecond temporary filenames in `SecureShredderEngine` with `UUID.randomUUID()` and added cooperative coroutine cancellation (`ensureActive()`) inside overwrite passes.
- **Monotonic Lockout & Tamper-Resistant Dead Man's Switch**: Switched `DuressPinManager` brute-force lockout timers to `SystemClock.elapsedRealtime()` (preventing wall-clock rollback bypasses), added an explicit `PinAuthOutcome.LOCKED_OUT` state handled in Private Vault, and made Dead Man's Switch resistant to backwards clock tampering.
- **Duplicate Detector IO & Content-URI Fallback**: Moved `DuplicateDetector.findExactDuplicates` onto `Dispatchers.IO` and added `ContentResolver.openInputStream(uri)` fallback when direct file reads are unavailable.
- **Honest Scan Truncation & Limited-Scope Banner**: Propagated SAF enumeration truncation into `ScanResultSummary` and surfaced an explicit coverage disclosure banner on the Clean tab whenever a scan cap or limited SAF/Photo Picker scope applies (while preserving full Android 11+ All Files Access).
- **Least-Privilege GitHub Actions Workflow**: Scoped top-level `.github/workflows/build-apk.yml` permissions to `contents: read` and elevated `contents: write` exclusively on `build-release`.

---

## [2.2.1] — AVIF Spec Hardening, Background Performance & Streamlined Home

**Release Tag:** `v2.2.1` • **Version Code:** `29`

### AVIF Container & Encoder Hardening
- **HEIF/AVIF Spec Compliance (`ispe` Essential Flag)**: Updated the `ipma` item property association byte for `ispe` from `0x01` to `0x81` (marking spatial extents essential per ISO/IEC 23008-12 / AVIF v1.1) so strict decoders do not force unnecessary WebP fallbacks.
- **Automatic In-Band AV1 Sequence Header Injection**: Added pure-Kotlin AV1 OBU inspection and normalization in `AvifIsoBmffBuilder` and preserved both `csd-0` and `BUFFER_FLAG_CODEC_CONFIG` chunks in `MediaCompressorEngine`. When a device AV1 encoder emits `OBU_SEQUENCE_HEADER` only out-of-band in codec-config, it is now automatically prepended in-band to `mdat` and wrapped inside a valid `0x81`-prefixed `av1C` box.

### Performance & Accuracy Improvements
- **Background Dispatcher Offloading**: Added `.flowOn(Dispatchers.Default)` to `preEditBackups` and `heavyForgottenApps` reactive flows in `CleanerViewModel` so O(n) scan analysis never runs on the Main UI thread.
- **Cached Demystify "Other" Magic Bytes**: Added an in-memory cache keyed by `(fileId, sizeBytes, lastModifiedMs)` in `OtherFileExplainer.inspectWithCache` / `CleanerViewModel` so post-clean refreshes reuse cached binary header lookups for unchanged files while pruning deleted or modified entries.
- **Accurate Mixed-Group Duplicate Watch Counting**: Updated `DuplicateWatchEvaluator` to count only actual non-original `FileCategory.IMAGES` extras in mixed-category duplicate groups instead of counting every extra as a photo.

### Streamlined Home Dashboard
- **Removed Redundant Home Sections**: Removed the *Heavy + Forgotten (90+ days)* card (already in *Apps Overview*) and the *Review* section (already in the *Clean* and *Storage* tabs) from the Home screen while keeping the Hero Card, conditional *Duplicate Watch* alert banner, and 2×2 Quick-Hub Grid.

---

## [2.2.0] — Transparent Storage Intelligence, Duplicate Watch & AVIF Compression

**Release Tag:** `v2.2.0` • **Version Code:** `28`

### Screenshot Protection Fix
- **Optional `FLAG_SECURE` Defaulting to Off**: Changed `flagSecureEnabled` default from `true` to `false` across `UserPreferences` and `UserPreferencesRepository` so normal screenshots and screen recordings work out of the box. Consolidated `WindowManager.LayoutParams.FLAG_SECURE` ownership exclusively in `MainActivity` (removing per-screen flag overrides in Private Vault, Privacy Toolkit, and Privacy Center) so toggling Screen Protection off immediately restores screenshots everywhere.

### Transparent Storage & Clutter Intelligence
- **"Demystify Other" Inspector (`DemystifyOtherScreen`)**: Tap the **Other** storage category or the Clean review row to inspect unknown, `.dat`, `.bin`, and extensionless files ranked largest-first. Combines `MagicBytesDetector` binary-header identification with plain-language "Why this exists" guidance, safety-hint badges, quick Whitelist protection, Safe Trash cleanup, and an explicit auto-exclusion policy that automatically skips `/Android/data`, `/Android/obb`, `/Android/media`, `/LOST.DIR`, system roots, hidden dotfiles, keystores, and active SQLite sidecars. Kept strictly as an internal navigation route outside the 5-route external shortcut allowlist.
- **Duplicate Watch (Post-Clean Monitoring)**: Captures a compact, deterministically bounded post-clean baseline of 32-char SHA-256 duplicate fingerprints (up to 20,000 entries) and compares subsequent scans strictly by content hash-set membership so file moves and renames never trigger false alarms. Surfaces a calm Home alert banner, a default-ON toggle in Settings (with encrypted V2 backup parity), and a strict 7-day notification cap routed through the allowlisted `clean` shortcut destination.
- **Pre-Edit Backup Cleaner**: Identifies silent pre-edit originals via strict original↔edited pair matching (`IMG_1234.jpg` + `IMG_1234_edited.jpg`, `~2`, `-01`, Snapseed/Lightroom/VSCO/PicsArt siblings) and dedicated editor backup folders. Always classifies candidates as `REVIEW_FIRST` (never auto-selected) and strictly skips Protected and Whitelisted items.
- **"Heavy + Forgotten" Apps Card (90+ Days)**: Surfaces large user-installed apps untouched for 90+ days on Apps Overview (ranked by storage footprint) with direct Uninstall, Android App Info, and Usage Access guidance.

### Media Compression & Honest Motivation
- **Opportunistic AVIF Compression Tier (on Supported Devices)**: Added a 3-tier **JPEG / WebP / AVIF** selector in Media Compressor backed by a runtime `MediaCodecList` AV1 encoder probe, a zero-dependency pure-Kotlin ISO-BMFF `.avif` container builder (`AvifIsoBmffBuilder`), and a live `ImageDecoder` decode-verification guard on Android 14+ (API 34+). Automatically and seamlessly falls back to WebP on unsupported devices or if hardware AV1 encoding/verification fails.
- **Honest-Motivation Layer & Transparent Tagline**: Replaced hype with verified lifetime reclaimed storage, calm weekly streak tracking, conservative real-world equivalents (songs, photos, or 1080p video hours), and the signature tagline **"See every file before it's gone"** across Home, Clean & Demystify Other confirmation dialogs, Onboarding, and About.

---

## [2.1.6] — Intent Route Hardening, Preference Clarity & CI Polish

**Release Tag:** `v2.1.6` • **Version Code:** `27`

### Security & Navigation Hardening
- **Allowlisted External Shortcut & Widget Routes (P1-1)**: Hardened exported `MainActivity` and `CleanerNavHost` so `EXTRA_SHORTCUT_ROUTE` (and legacy shortcut extra) strictly accept only the 5 public launcher-shortcut and home-screen widget destinations (`clean`, `charging_studio`, `hardware_lab`, `threat_lab`, `swipe_review`). Unknown, malformed, or private destinations (such as `private_vault`, `trash_vault`, or `settings`) are rejected at both Activity ingress and NavHost with a safe exception guard, and `ACTION_SEND` shared text is bounded cleanly.
- **App Lock Enforcement on External Launches**: Deferred intent-driven route navigation, widget Quick Scan launches, and shared-link routing until after the Biometric/PIN App Lock and onboarding gates clear so locked sessions cannot be bypassed or crashed by external intents.

### Preference & Backup Clarity
- **Renamed Active Charge Target Reminder Preference (P2-6)**: Renamed `batteryLimit80AlertEnabled` to `batteryChargeTargetReminderEnabled` across domain state, Battery Hub, Charging Studio, ViewModel, and encrypted V2 backups while keeping the underlying DataStore key unchanged and importing both new and legacy keys on backup restore so existing users retain their saved toggle seamlessly.

### Documentation & CI Hygiene
- **Transparent Workspace Constraints & Post-Export Guide (P2-1 / P2-2)**: Clarified that `namespace = "com.example"` and root `metadata.json` (`MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`) are preserved strictly for AI Studio workspace compatibility and do not enter or affect the compiled Play Store AAB (`applicationId = "com.aicleaner.shan"`), and added a standalone post-export local refactoring checklist in `PLAY_STORE_SUBMISSION.md`.
- **Warning-Free GitHub Actions Pipeline**: Marked `gradlew` executable (`chmod +x`) and upgraded GitHub Actions steps (`checkout`, `setup-java`, `upload-artifact`, `setup-gradle`) to Node 24-native `v6` releases.

---

## [2.1.5] — Engineering Audit Remediation & Play Store Readiness

**Release Tag:** `v2.1.5` • **Version Code:** `26`

### Storage, Cleaning & Scan Engine Hardening
- **Three-State Deletion Accounting & Verified Free-Space Delta**: Refactored `CleaningEngine` so files that vanished before deletion are recorded as `ALREADY_ABSENT` (`skippedCount`) rather than inflating `bytesFreed` or `filesRemoved`, while still pruning stale items from UI state and reporting real before-and-after `StatFs` free-space deltas in the cleanup report.
- **App-Private Safe Trash & Unified Retention**: Relocated Safe Trash storage to app-private internal storage (`files/ai_cleaner_trash` with `.nomedia`) so other gallery apps and third-party cleaners cannot access trashed files, while preserving backward-compatible restore/delete for legacy external trash entries. Consolidated background `AutomationWorker` trash purging through `TrashVaultManager.purgeExpiredItemsWithBytes()` so the user's configured 7d / 15d / 30d retention is enforced uniformly everywhere.
- **Honest Scan Caps & Multi-Volume Storage Telemetry**: Raised external scan limits cleanly (`25,000` Quick / `60,000` Deep), surfaced explicit truncation disclosures in scan coverage notes whenever a cap is reached, aggregated secondary/removable SD storage volumes on Android 11+ (`StorageManager.storageVolumes`), and corrected archive MIME mappings (`.rar`, `.7z`, `.tar`, `.gz`, `.bz2`, `.xz`, `.iso`).
- **Whitelist Glob Wildcards & Safer Residual Rules**: Upgraded `FILE` whitelist matching to support `*` and `?` glob wildcards alongside exact and keyword matching (documented in the Whitelist UI), and prioritized durable `Android/media/<package>` residual detection with strict target-path guards.
- **Android 7–10 (API 24–29) SAF Experience**: Clarified All Files Access as Android 11+ across Onboarding, Storage, Settings, Privacy Center, and recommendations, routing Android 7–10 devices directly into the Storage Access Framework (SAF) folder picker instead of a dead-end Settings screen while keeping zero legacy storage permissions.

### Security, Backup & Database Integrity
- **Full-Fidelity Encrypted Backups (`AI_CLEANER_ENC_V2`)**: Upgraded encrypted settings export/import to PBKDF2-HMAC-SHA256 with `100,000` iterations, serializing all 34 user preferences (including `safOnlyMode`, `flagSecureEnabled`, `appLanguage`, and battery thresholds) while preserving backward-compatible `AI_CLEANER_ENC_V1` decryption and partial-key DataStore restore (preventing unexported settings from silently resetting).
- **Verified Primary PIN for Duress PIN Changes**: Required the verified current Primary PIN for both setting and clearing a Duress PIN, executing PBKDF2 verification off the main thread.
- **Streaming Private Media Vault & Path-Traversal Defense**: Switched Private Media Vault encryption/decryption to 64 KB chunked `CipherOutputStream` / `CipherInputStream` streaming (100% compatible with existing AES-256-GCM vault files) to eliminate large-video OOM risk, and sanitized/canonicalized restore paths to block traversal attacks.
- **Room Schema Export & Structured Automation Schedules (v10)**: Enabled Room schema export (`app/schemas/`), added non-destructive `MIGRATION_9_10` with structured `scheduleHour` and `scheduleDayOfWeek` columns so Automation rules evaluate reliably regardless of locale or label wording, and added an end-to-end v1→v10 migration test.
- **Debug `StrictMode` Disk Reads**: Added `.detectDiskReads()` alongside `.detectDiskWrites()` in debug builds.

### Play Store Readiness, Build Hygiene & CI
- **Privacy Policy & Play Console Submission Kit**: Added `PRIVACY_POLICY.md`, GitHub Pages-ready `docs/privacy-policy.html` + `docs/index.html`, and `PLAY_STORE_SUBMISSION.md` with copy-ready declarations (All Files Access, Usage Access, Data Safety, `KILL_BACKGROUND_PROCESSES` manual-only reviewer note) and maintainer GitHub settings/release-cleanup checklists.
- **Fresh-Clone Gradle Wrapper & Keystore Bootstrap**: Added the Gradle 9.3.1 wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) and a non-invasive `ensureDebugKeystore` pre-build task so fresh local clones run `./gradlew :app:assembleDebug` out of the box.
- **CI Lint Gate & Tag-Gated Releases**: Added `:app:lintDebug` to the GitHub Actions `verify` job and gated public GitHub Release publishing to `v*` version tags or manual `workflow_dispatch` (regular `main` pushes build and upload signed APK/AAB artifacts without auto-publishing).
- **Template Cleanup & Canonical Apache 2.0 License**: Replaced `LICENSE` with the verbatim official Apache 2.0 text for GitHub license detection, stripped template residue from `.env.example`, renamed `Theme.MyApplication` → `Theme.AiCleaner`, updated shortcut extras to `com.aicleaner.shan.EXTRA_SHORTCUT_ROUTE` (with legacy fallback), tightened backup/data-extraction XML exclusions, and removed unused example placeholder tests. *(Note: compile-time `namespace = "com.example"` and root `metadata.json` are intentionally preserved for AI Studio workspace compatibility; see `PLAY_STORE_SUBMISSION.md` Part 3 for details and optional standalone local refactoring steps.)*

---

## [2.1.4] — Security, Data-Safety & Reliability Hardening

**Release Tag:** `v2.1.4` • **Version Code:** `25`

### Data-Safety & Deletion Hardening
- **Zero-False-Positive Classification & Protection**: Explicitly protected `.nomedia` files (`PROTECTED`), downgraded `.bak` / `.old` backup files and non-cache `.log` / `.part` / `.crdownload` files from automatic cleanup to `REVIEW_FIRST`, and downgraded magic-byte misnamed files to `REVIEW_FIRST`.
- **Restricted Thumbnail & Residual Cleaning**: Restricted thumbnail bloat cleanup strictly to hidden gallery `.thumbnails/` caches and `.thumbdata*` files, added strict 3-segment Android package-name validation and canonical external-storage root checks to uninstalled residual folder cleaning, and protected `/Android/` paths plus Safe Trash directories across all depths.
- **Universal Whitelist Enforcement**: Enforced user whitelist rules consistently across scanning, manual cleanup, Smart Rules, empty-folder sweeping, residual-folder cleanup, and background `AutomationWorker` jobs.
- **Verified Safe Trash & Honest Confirmation**: Verified physical file deletion before removing Safe Trash Room rows or counting reclaimed bytes, prevented silent fallback to permanent deletion if moving to Safe Trash fails, and clearly distinguished reversible local files from permanent/system-confirmed SAF and Photo Picker items in the cleanup dialog.
- **EXIF-Orientation-Safe Media Compression**: Preserved JPEG EXIF orientation during photo compression, added unique timestamped filenames, cleaned up partial outputs on errors, and indexed saved media with `MediaScannerConnection`.

### Vault, PIN & Privacy Hardening
- **Vault Security & Lockout**: Added persisted exponential brute-force backoff (30s–5m after 5 failed attempts), moved PIN PBKDF2 hashing off the main thread, required the current Primary PIN before changing it, blocked PIN changes from Decoy sessions, and disabled biometric unlock whenever a Duress PIN is configured.
- **Confirmed Dead Man's Switch & Full Table Wipe**: Replaced silent auto-wipe on inactivity with an explicit PIN-verified confirmation dialog (to prevent accidental loss from clock skew or travel), and ensured confirmed wipes purge vault files, Room vault items, notes, and offline 2FA TOTP entries together.
- **App Lock, `FLAG_SECURE` & Clipboard Hygiene**: Enforced `WindowManager.LayoutParams.FLAG_SECURE` globally at the `MainActivity` window level, re-armed App Lock on background/resume according to the configured timeout, added API 24–27 device credential fallback, and cleared sensitive clipboard entries when the app enters the background.
- **Privacy Tools Accuracy**: Restricted EXIF scrubbing strictly to verified JPEG files with atomic writes and a 35 MB cap (honestly rejecting PNG/WebP/HEIC), reported 120 MB overwrite-cap unlink-only deletions transparently in the File Shredder, scoped generic URL query parameters (`s`, `t`, `ref`, `tag`, etc.) to their actual tracker hosts so YouTube/GitHub/WordPress links stay intact, and expanded JPEG trailing-payload scanning up to 1 MB.

### Settings, Telemetry, Performance & CI
- **Fully Wired Settings**: Added grouped frosted sections in Settings for *Accessibility & Performance* (Reduced Transparency, Reduced Motion, High Contrast, Performance Mode), *Alerts & Monitoring*, and *Backup & Offline AI* (encrypted backup export/import with passphrase prompts and offline model package updates).
- **Honest Diagnostics & Lifecycle Polish**: Removed hidden-API `PowerProfile` reflection and the 40% battery-health floor, fixed 0 W samples in charging-session averages and dynamic 7-day telemetry filtering, paused Battery Hub 3-second polling when backgrounded via `repeatOnLifecycle(STARTED)`, replaced pre-scan/trash/countdown visual placeholders with real metrics, preserved Swipe Review queues across rotations, and moved widget updates off the main thread via `goAsync()`.
- **Cleanup, Tests & Open-Source Hygiene**: Removed the unreachable Tasker receiver and preference, aligned language pickers strictly to implemented English & Hindi locales, added unit & Robolectric hardening tests, added a PR + unit-test verification gate in GitHub Actions, and added an Apache 2.0 `LICENSE`.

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
