# Google Play Store Submission & Maintainer Checklist — Ai Cleaner

This guide contains:
1. **Mandatory GitHub Repository & Release Hygiene Steps** (Settings toggles and one-time cleanup commands that cannot be automated inside Git).
2. **Ready-to-Paste Google Play Console Declarations** (Privacy Policy URL, All Files Access, Usage Access, Data Safety, `KILL_BACKGROUND_PROCESSES` reviewer note, and Store Listing guidance).

---

## Part 1 — Mandatory GitHub Settings & Release Hygiene (Do This First)

> **CRITICAL ORDERING RULE:** Complete **Step 1 (Enable GitHub Pages)** and verify the live HTTPS URL returns `HTTP 200` **before** filling out the Google Play Console **Data Safety** or **App Content → Privacy Policy** forms. Google Play validates the Privacy Policy URL during review and rejects dead or 404 links.

### 1. Enable GitHub Pages (Live Privacy Policy URL)
1. Open **GitHub → Repository Settings → Pages**.
2. Under **Build and deployment → Source**, select **Deploy from a branch**.
3. Choose Branch **`main`**, Folder **`/docs`**, and click **Save**.
4. Wait ~60 seconds, then verify both URLs return HTTP 200 in your browser:
   - `https://shantheai.github.io/AiCleaner/privacy-policy.html` *(paste this exact URL into Google Play Console → App content → Privacy policy)*
   - `https://shantheai.github.io/AiCleaner/`

### 2. Enable Branch Protection on `main`
Tag-gating in `.github/workflows/build-apk.yml` prevents regular pushes from auto-publishing public Releases, but force-push protection and required CI checks must be enabled in GitHub Settings:
1. Open **GitHub → Repository Settings → Branches → Add branch protection rule** (or **Rules → Rulesets**).
2. Branch name pattern: `main`.
3. Enable:
   - **Require status checks to pass before merging** → select **`verify`** (unit tests + Android Lint).
   - **Require a pull request before merging** (optional for solo maintainer, recommended).
   - **Do not allow bypassing the above settings** (optional).
   - Keep **Allow force pushes** **UNCHECKED** and **Allow deletions** **UNCHECKED**.

### 3. Clean Up Legacy Debug Releases & Build Tags (One-Time History Cleanup)
Before submitting to Google Play or sharing the repository publicly, delete the 7 legacy `"Debug APK Build #N"` releases and their `debug-apk-build-*` / `v2.1.1-build-*` tags so the GitHub Releases page shows only signed production releases (`v2.1.5+`):

```bash
# 1. Inspect existing releases and tags first
gh release list
git tag -l

# 2. Delete legacy "Debug APK Build #N" GitHub Releases and their tags
for tag in $(gh release list --limit 100 --json tagName,name --jq '.[] | select(.name | startswith("Debug APK Build")) | .tagName'); do
  echo "Deleting release & tag: $tag"
  gh release delete "$tag" --yes --cleanup-tag
done

# 3. Remove any remaining legacy debug-apk-build-* or v2.1.1-build-* tags on origin
for tag in $(git ls-remote --tags origin | awk '{print $2}' | sed 's|refs/tags/||' | grep -E '^(debug-apk-build-|v2\.1\.1-build-)'); do
  echo "Deleting remote tag: $tag"
  git push origin --delete "$tag"
done

# 4. Publish the clean v2.1.6 signed release via version tag
git tag -a v2.1.6 -m "Ai Cleaner v2.1.6 — Intent Hardening, Preference Clarity & CI Polish"
git push origin v2.1.6
```

### 4. Update GitHub Repository Description & Topics
1. Open the repository home page → click the gear icon next to **About** (top-right).
2. **Description:** `100% offline Android storage manager and privacy cleaner built with Kotlin and Jetpack Compose — zero network permissions, zero ads.`
3. **Website:** `https://shantheai.github.io/AiCleaner/privacy-policy.html`
4. **Topics:** `android`, `kotlin`, `jetpack-compose`, `material3`, `storage-cleaner`, `offline-first`, `privacy`

---

## Part 2 — Ready-to-Paste Google Play Console Declarations

### 1. App Content → Privacy Policy URL
```text
https://shantheai.github.io/AiCleaner/privacy-policy.html
```

### 2. Data Safety Form Answers
- **Does your app collect or share any of the required user data types?** → **No**
- **Is all of the user data collected by your app encrypted in transit?** → *(Not applicable — no data collected or transmitted)*
- **Verification proof for reviewers:** Both `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` are stripped from the merged `AndroidManifest.xml` using `tools:node="remove"`. Zero analytics, ad, or cloud SDKs are linked.

### 3. Permissions Declaration — All Files Access (`MANAGE_EXTERNAL_STORAGE`)

**Core functionality category:** *File management / Device storage management & cleanup*

**Declaration justification (ready to paste):**
> Ai Cleaner (`com.aicleaner.shan`) is a 100% offline Android storage management and cleanup application. Its core purpose requires cross-directory local access on Android 11+ (API 30+) to detect and safely remove fragmented storage clutter across shared storage that cannot be reached through scoped MediaStore APIs alone:
> 1. Hidden gallery `.thumbnails/` caches and `.thumbdata*` bloat files
> 2. Cross-directory SHA-256 exact duplicate files across Downloads, Documents, Messaging media, and shared folders
> 3. Empty directory trees and temporary `.tmp`/`.cache` stubs
> 4. Uninstalled application leftover folders under `Android/media/<package>`
> 5. Obsolete installer `.apk` files across shared folders
>
> All Files Access is requested **only after a prominent in-app disclosure dialog** explaining what is scanned, guaranteeing 100% offline operation (zero `INTERNET` permission), and offering an immediate zero-permission **Storage Access Framework (SAF)** folder-picking fallback as well as **SAF-Only Mode** in Privacy Center. On Android 7–10 (API 24–29), legacy `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` permissions are not declared and users scan via SAF and Photo Picker.

**Demo Video Script (record 45–60s screen capture & upload unlisted YouTube link):**
1. Launch Ai Cleaner on Android 11+ → walk through onboarding → tap **Continue to Home (No Permissions Required)** to show the app works without forced permissions.
2. Tap **Enable All Files Access** → pause 3 seconds on the **All Files Access Disclosure** dialog showing both **Allow All Files Access** and **Use SAF Folder** options.
3. Tap **Allow All Files Access** → grant the toggle in Android System Settings → return to Ai Cleaner.
4. Run a **Deep Scan** showing junk/thumbnails, exact duplicates, empty folders, and uninstalled leftovers → show Safe Trash preview & confirmation before deletion.
5. Open **Settings → Privacy Center** to show **SAF-Only Fallback Mode** and the zero-network offline posture.

### 4. Permissions Declaration — Usage Access (`PACKAGE_USAGE_STATS`)
> Optional permission requested exclusively inside **Apps Overview** and **Memory Inspector** so Ai Cleaner can read official Android `StorageStatsManager` app/data/cache size estimates and highlight dormant apps unused for 30+ days. Users can decline and still browse installed apps and open Android's native App Info screens. Zero usage data ever leaves the device.

### 5. Reviewer Note — `KILL_BACKGROUND_PROCESSES`
> `KILL_BACKGROUND_PROCESSES` is used solely for an explicit, manual, user-tapped maintenance action (**Memory Inspector → Trim background apps**). It never executes automatically in the background, never runs on a schedule or WorkManager job, and makes zero "RAM Booster" or "Speed Up Phone" claims. After a manual trim request, the UI displays the actual before-and-after available RAM snapshot delta from `ActivityManager.MemoryInfo` alongside an explicit explanation that Android manages active memory natively.

### 6. Store Listing Copy & Compatibility Notes
- **Avoid prohibited / misleading claims:** Never write "RAM Booster", "Speeds up your phone", "Extends battery life", "Antivirus", or "Cools CPU".
- **Use accurate framing:** "Offline Android Storage Manager & Privacy Cleaner", "Reversible Safe Trash", "SHA-256 Exact Duplicate Finder", "Manual Background Process Trimming with Measured Available RAM Deltas".
- **Android 7–10 note in Store Description:** *"Full-device All Files Access scanning is available on Android 11 and higher. On Android 7–10, Ai Cleaner operates cleanly in folder-scoped Storage Access Framework (SAF) and Photo Picker mode without requesting legacy storage permissions."*

### 7. Content Rating (IARC)
- Category: **Utility, Productivity, Communication, or Other**
- User-generated content / social / ads / in-app purchases / location sharing: **All No** (expected rating: **Everyone / PEGI 3**).

---

## Part 3 — AI Studio Workspace Notes & Optional Standalone Local Refactoring Guide

Two repository-level items remain in place specifically because this project is actively developed inside Google AI Studio:

1. **Compile-time `namespace = "com.example"` (and `com/example/` source tree):**
   - Required by the AI Studio Android build/preview workspace.
   - **Zero impact on Google Play or end users:** Google Play and Android identify the app strictly by `applicationId = "com.aicleaner.shan"` (already set in `app/build.gradle.kts`).
2. **Root `metadata.json` (`MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API`):**
   - Used exclusively by the AI Studio platform sidebar/runtime metadata.
   - **Zero impact on APK/AAB or Play Store Data Safety:** Android Gradle Plugin completely ignores `metadata.json` — it is never bundled into the APK or AAB, and the app declares zero network permissions (`INTERNET` and `ACCESS_NETWORK_STATE` stripped via `tools:node="remove"`).

### Optional Post-Export Standalone Refactoring Checklist (Outside AI Studio Only)
If you permanently export the repository and continue development purely in local Android Studio (no longer syncing back to AI Studio), you can remove both workspace items in a single standalone commit:

```bash
# 1. Remove AI Studio root metadata file (never used by Gradle/Android)
git rm metadata.json

# 2. Relocate source, test, and Room schema directories from com/example -> com/aicleaner/shan
mkdir -p app/src/main/java/com/aicleaner/shan app/src/test/java/com/aicleaner/shan
git mv app/src/main/java/com/example/* app/src/main/java/com/aicleaner/shan/
git mv app/src/test/java/com/example/* app/src/test/java/com/aicleaner/shan/
git mv app/schemas/com.example.data.database.CleanerDatabase \
       app/schemas/com.aicleaner.shan.data.database.CleanerDatabase
```

Then update package/namespace references across the local clone:
1. **`app/build.gradle.kts`:** Change `namespace = "com.example"` → `namespace = "com.aicleaner.shan"`.
2. **Kotlin sources & tests:** Replace `package com.example` → `package com.aicleaner.shan` and `import com.example.` → `import com.aicleaner.shan.` (plus any fully qualified `com.example.` references).
3. **`app/src/main/res/xml/shortcuts.xml`:** Update `android:targetClass="com.example.MainActivity"` → `android:targetClass="com.aicleaner.shan.MainActivity"`.
4. **`app/proguard-rules.pro`:** Update `com.example.` keep rules → `com.aicleaner.shan.`.
5. **Verify locally:** Run `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:bundleRelease`.

