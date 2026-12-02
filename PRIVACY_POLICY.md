# Privacy Policy — Ai Cleaner

**Effective Date:** December 2026  
**Application:** Ai Cleaner (`com.aicleaner.shan`)  
**Developer:** Shan ([github.com/shantheai/AiCleaner](https://github.com/shantheai/AiCleaner))

---

## 1. Zero Data Collection & 100% Offline Architecture

**Ai Cleaner does not collect, transmit, sell, or share any personal or device data.**

- **No Internet Permission:** Both `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` are explicitly removed from the merged `AndroidManifest.xml` using `tools:node="remove"`. The application is technically incapable of opening network sockets or transmitting data off your device.
- **No Accounts or Tracking:** Ai Cleaner requires no sign-in, no cloud account, no advertising SDKs, no crash-reporting SDKs, and no analytics libraries.
- **On-Device Processing Only:** Storage scanning, SHA-256 duplicate detection, on-device photo classification (bundled TensorFlow Lite model), EXIF metadata scrubbing, URL tracker stripping, hardware diagnostics, and encrypted Private Media Vault storage run exclusively on your phone.

---

## 2. Permissions Used and Why

Ai Cleaner requests only permissions strictly required for user-initiated on-device storage management and privacy tools:

| Permission | Android Versions | Purpose | Optional / Fallback |
|---|---|---|---|
| **All Files Access** (`MANAGE_EXTERNAL_STORAGE`) | Android 11+ (API 30+) | Enables full offline scanning of shared device storage for temporary junk, hidden `.thumbnails` cache bloat, exact duplicates, obsolete APKs, empty folders, and uninstalled app leftovers. Requested only after a prominent in-app disclosure. | **Yes.** Users may decline and scan specific folders using Android's **Storage Access Framework (SAF)** or **Android Photo Picker**, or enable **SAF-Only Fallback Mode** in Privacy Center. On Android 7–10 (API 24–29), legacy `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` permissions are not requested; those devices use SAF and Photo Picker directly. |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Android 7+ (API 24+) | Reads Android `StorageStatsManager` estimates for installed app sizes (APK, user data, cache) and last-used timestamps to highlight dormant apps. | **Yes.** App Manager still lists installed apps and opens Android App Info without Usage Access. |
| **Notifications** (`POST_NOTIFICATIONS`) | Android 13+ (API 33+) | Displays user-configurable local storage threshold alerts and weekly storage summaries. | **Yes.** All core scanning and cleaning features operate with notifications denied. |
| **Biometrics** (`USE_BIOMETRIC`) | Android 7+ (API 24+) | Unlocks the optional App Lock and local Private Media Vault using device biometrics or PIN. | **Yes.** Optional feature; PIN fallback supported. |
| **Background Process Trimming** (`KILL_BACKGROUND_PROCESSES`) | Android 7+ (API 24+) | Supports the user-initiated *Trim background apps* maintenance action inside Memory Inspector, displaying real before-and-after available RAM deltas from `ActivityManager.MemoryInfo`. Never runs automatically in the background. | **Yes.** Triggered only when manually tapped by the user. |

---

## 3. On-Device Data Storage & Deletion

- **Local Databases & Preferences:** Scan summaries, cleaning history, custom whitelist rules, automation schedules, battery telemetry samples, and app preferences are stored solely in app-private storage (Room SQLite and Jetpack DataStore) with `android:allowBackup="false"` and explicit cloud-backup/device-transfer exclusions.
- **Safe Trash Vault:** Reversible deletions move local files into an app-private directory inside internal storage (`files/ai_cleaner_trash`) until you restore them, empty Safe Trash manually, or the retention period you chose (7, 15, or 30 days) expires.
- **Private Media Vault:** Imported files are encrypted on-device with AES-256-GCM using keys stored in the Android Hardware Keystore. Decryption occurs solely on your device after authentication.
- **Encrypted Settings Backups:** If you manually export a settings backup, it is encrypted locally using PBKDF2-HMAC-SHA256 + AES-256-GCM with a passphrase you choose and saved only to the file location you pick via Android's document picker.
- **Uninstalling the App:** Uninstalling Ai Cleaner permanently removes all app-private databases, preferences, Safe Trash contents, and Private Media Vault data from your device.

---

## 4. Third-Party Services & Children's Privacy

- **Third-Party Sharing:** None. Zero third-party SDKs receive user data.
- **Children's Privacy:** Because Ai Cleaner collects no personal data from any user of any age, it does not knowingly or unknowingly collect personal information from children.

---

## 5. Open-Source Transparency & Contact

Ai Cleaner is open source under the Apache License 2.0. Anyone can inspect the merged manifest, Gradle dependencies, and source code at:

- **Source Repository:** [https://github.com/shantheai/AiCleaner](https://github.com/shantheai/AiCleaner)
- **Issues & Privacy Inquiries:** [https://github.com/shantheai/AiCleaner/issues](https://github.com/shantheai/AiCleaner/issues)

If this policy is updated in a future release, the revised version will be published in this repository and at the hosted Privacy Policy page with an updated effective date.
