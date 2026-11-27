# Batch 01 Cross-App Design Research Synthesis

**Apps Studied:**
1. **AVG AntiVirus & Security** (`com.antivirus`) — *Deep-Dive* — **59 / 100**
2. **AccuBattery** (`com.digibites.accubattery`) — *Deep-Dive* — **81 / 100**
3. **CCleaner – Phone Cleaner** (`com.piriform.ccleaner`) — *Deep-Dive* — **68 / 100**
4. **MiraClean - File Manager** (`com.learned.guard.jildo`) — *Listing Analysis + Visual Gaps Flagged* — **UNSCORED (Visual Evidence Pending)**

---

## 1. Cross-App Comparison Matrix

| Dimension | AVG AntiVirus | AccuBattery | CCleaner | MiraClean |
| :--- | :--- | :--- | :--- | :--- |
| **Primary Domain** | Mobile Security & Privacy | Hardware / Battery Diagnostics | Storage Cleaner & Media Triage | All-in-One Cleaner & File Manager |
| **Hero Visual Anchor** | Status indicator + "Run Smart Scan" CTA `[REPORTED]` | Live battery % ring + interactive Charge Alarm slider `[REPORTED]` | Used/Free storage ring + "Quick Clean" CTA `[REPORTED]` | Storage/RAM % meter + "Clean Now" CTA `[REPORTED]` |
| **Top-Level IA** | Protection / Privacy / Performance (drawer or bottom bar) `[REPORTED]` | 4 temporal tabs: Charging / Discharging / Health / History `[REPORTED]` | 4 pillars: Cleaner / App Manager / Photos / System Info `[REPORTED]` | `UNKNOWN` (5+ advertised domains) |
| **Visual Language** | High-contrast dark/light security cards + bold alert tones `[REPORTED]` | Calm scientific Material cards, clean charts, AMOLED Black `[REPORTED]` | Friendly rounded Material cards, rings, photo grids `[REPORTED]` | `UNKNOWN` |
| **Primary UX Strength** | Instant 1-second hero focal hierarchy `[REPORTED]` | Best-in-class data clarity, 4-tab IA & educational slider `[REPORTED]` | Actionable photo/media triage & categorized storage analyzer `[REPORTED]` | Combined file categories + pre-delete checklist `[REPORTED]` |
| **Primary UX Weakness** | Faux-urgency warnings, disguised upsells, push spam `[REPORTED]` | Dense notification ticker, cold-start empty charts, paywalled dark mode `[REPORTED]` | Mid-flow interstitial ads, "deeper clean" upsells, RAM-boost myth `[REPORTED]` | Kitchen-sink sprawl risk `[INFERRED]`; visuals `UNKNOWN` |
| **Audit Score** | **59 / 100** | **81 / 100** | **68 / 100** | **Unscored (`UNKNOWN`)** |

---

## 2. Universal Conventions vs. Product-Specific Decisions

### A. Shared Android Utility Conventions (Adopt Universally)
1. **Hero Metric + Single Primary Action Above the Fold:** All four apps anchor the entry screen with a single high-contrast status visual (ring, gauge, or shield) directly above or beside one dominant primary CTA. Users immediately understand both *current state* and *next action* without reading instructions.
2. **Modular Rounded Material Cards:** Across security, storage, and hardware telemetry, grouping distinct metrics inside rounded surface containers with consistent padding prevents cognitive overload far better than flat full-bleed lists.
3. **3-to-4 Pillar Top-Level Partitioning:** The highest-scoring architectures in Batch 1 (**AccuBattery** and **CCleaner**) separate complex tools cleanly into **4 distinct pillars** rather than dumping every feature onto one endless scrolling home screen.
4. **Preview-First Destructive Review:** Storage/media utilities earn trust when users can inspect categorized thumbnails or explicit checkmarked byte breakdowns before confirming deletion.
5. **Semantic Color Discipline + Dark Mode Expectation:** Users strongly rely on green/blue/amber/red status signals and expect crisp Dark/AMOLED readability—especially in utilities checked frequently or at night.

### B. Product-Specific Design Decisions (Keep Isolated per Project Profile)
- **Scientific Instrument Aesthetic (AccuBattery):** Tabular electrical metrics (`mA`, `mV`, `mAh`, `°C`), area-fill degradation charts, and true-black AMOLED canvases fit hardware diagnostics—do not force dense electrical telemetry styling onto consumer finance or education apps.
- **Visual Media Triage Grids (CCleaner):** Side-by-side blurry/similar photo comparison grids belong to gallery/storage utilities, not general dashboards.
- **Security Shield Framing (AVG):** Authoritative shield emblems fit dedicated security tools, but must never be borrowed to create artificial urgency in ordinary utilities.

### C. Commercial Anti-Patterns to Prohibit Across Every Project
1. **Faux-Urgency Diagnostics (AVG):** Reporting "Issues Found" when zero real problems exist—merely to pitch Pro upgrades or VPN cross-sells.
2. **Mid-Flow Monetization Traps (AVG & CCleaner):** Inserting full-screen interstitial ads or hard upgrade walls *between* a user's scan and their cleanup action.
3. **Disguised Dismiss/Navigation Controls (AVG):** Styling upsell triggers to look like native close or continue buttons.
4. **Outdated Android OS Myths (CCleaner):** Promoting aggressive background-app killing ("RAM Boost") that conflicts with modern Android memory management.
5. **Paywalling Standard System Dark Theme (AccuBattery):** Treating baseline Material 3 Dark Mode as a paid luxury rather than an accessibility and platform standard.

---

## 3. Best Reference Applications by Design Category (Updated After Batch 01)

| Design Category | Current Benchmark | What to Learn From It | What NOT to Copy |
| :--- | :--- | :--- | :--- |
| **Technical Diagnostics & Hardware Telemetry** | **AccuBattery (81/100)** | 4-tab temporal IA, bold numeric hierarchy + unit pairing, interactive Charge Alarm slider teaching real impact, clean vector curves, AMOLED Black contrast | Dense collapsed persistent notifications; gating standard Dark Theme behind Pro; sparse unguided first-run charts |
| **Storage Cleaners & Media Triage** | **CCleaner (68/100)** | Hero storage ring + Quick Clean ergonomics, categorized Storage Analyzer, smart photo-quality filters (*Similar*, *Blurry*, *Old*) with visual review and compression | Interstitial ads between Scan and Clean; exaggerated "deeper clean" upsells; legacy RAM-boost claims |
| **Mobile Security Status Hierarchy** | **AVG AntiVirus (59/100)** *(Structural reference only)* | Immediate top-of-screen status indicator + thumb-reachable primary Scan CTA + modular feature card chunking | Faux-urgency warnings, blurred malware-vs-upsell states, disguised buttons, alarmist push spam |
| **File Managers** | *Pending Batch 02+* | MiraClean requires raw UI screenshots before evaluation; research a benchmark Material 3 file manager (e.g., Files by Google or Solid Explorer) in a future batch | Kitchen-sink antivirus + speed test + cleaner bundling |

---

## 4. Recommendations to Improve Our Universal Android Design System

1. **Add a Mandatory "Honest Status State Machine" Rule:** Every diagnostic or utility screen in future apps must strictly distinguish three states—`Healthy / Verified`, `Actionable Optimization (Neutral Info)`, and `Verified Error / Risk (Error Token)`—forbidding `error` or `warning` colors on optional suggestions or promotions.
2. **Standardize Tabular Numerals (`tnum`) in Typography Specs:** Bake `fontFeatureSettings = "tnum"` into our universal numeric styles (`displaySmall`, `headlineMedium`, `titleLarge` data variants) so live telemetry, timers, byte totals, and financial figures never jitter horizontally.
3. **Adopt "Guided Cold-Start Calibration" as a Universal Empty-State Pattern:** Whenever an app requires historical sessions (battery health, streak tracking, budget trends, habit charts), replace blank charts with a clear step progress card (`Session 1 of 3 collected`) explaining *when* insights unlock.
4. **Enforce Glanceable Notification Budgets:** Cap collapsed ongoing notifications to at most **2 primary data points** and require clean Material expansion styles for secondary telemetry so large system fonts never break legibility.
5. **Guarantee Free System Light/Dark M3 Theming Universally:** Standard Light and Dark M3 themes must always be free accessibility defaults; only optional expressive skins (such as AMOLED Pitch-Black or opt-in Liquid Glass in a compatible project profile) should sit in theme pickers.

---

## 5. Missing Material Needed to Promote Batch 01 Entries to `OBSERVED`

Because Batch 1 relied on public web documentation, official support guides, and independent UX teardowns without raw raster image inspection, uploading screenshots will unlock pixel-accurate typography, spacing, contrast, and motion audits:

1. **Highest Priority — MiraClean (`com.learned.guard.jildo`):** Upload 6–8 screenshots (Home Dashboard, Junk Results Checklist, File Categories Grid, Folder View, Antivirus Scan, Toolbox/Speed Test, Permission Dialog, Settings) to complete its currently withheld 100-point audit.
2. **High Priority — AVG, AccuBattery & CCleaner Pixel Verification:** Upload Play Store listing screenshots or device captures (Light + Dark mode, Settings screens, and one active modal/bottom sheet per app) if you want exact `dp` spacing grids, measured contrast ratios, and `OBSERVED` upgrades across all three deep-dive reports.
3. **Optional Motion Verification:** Short 5–10 second screen recordings of scan transitions, tab switching, or slider dragging if you want exact motion easing and micro-interaction timing documented.
