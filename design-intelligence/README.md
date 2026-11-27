# Universal Android Design Intelligence Library

A reusable, evidence-driven Android UX, UI, and Material Design 3 knowledge base built from systematic research of real-world Google Play Store applications. This library serves multiple independent Android projects without forcing a single visual skin or copying proprietary identities.

---

## 1. Governance & Evidence Standards

Every research document in this library adheres strictly to four evidence tags so design decisions are never built on fabricated assumptions:

| Tag | Meaning |
| :--- | :--- |
| **`OBSERVED`** | Directly verified from visual inspection of provided screenshots, screen recordings, or live rendered UI. |
| **`REPORTED`** | Documented by the developer's official Google Play Store listing, official product documentation, or reputable independent UX reviews. |
| **`INFERRED`** | Architectural or UX conclusion logically derived from `OBSERVED` or `REPORTED` evidence and established Android/Material conventions. |
| **`UNKNOWN`** | Inaccessible in the current research pass (e.g., exact pixel measurements, animation durations, uncaptured sub-screens, or unreleased UI). Never fabricated. |

### Multi-Project Isolation Rule
- **Universal Standards** define structural quality: hierarchy, Material 3 tokens, 4dp/8dp spacing discipline, 48dp touch targets, edge-to-edge WindowInsets, adaptive layouts, honest UX, and accessibility.
- **Project Design Profiles** define product-specific visual identity (brand color palette, typography pairing, surface material such as flat tonal M3, AMOLED Black, or optional Liquid Glass). No project-specific aesthetic is ever imposed globally across unrelated apps.

---

## 2. Library Directory

### Universal Core Standards
- [01 — Universal Android Design Principles, 100-Point Audit Rubric & Multi-Project Profiles](./universal/01-universal-android-design-principles.md)

### Reusable Pattern & Compose Library
- [01 — Reusable Material 3 & Jetpack Compose Component & Interaction Pattern Library](./patterns/01-reusable-m3-compose-component-library.md)

### Batch Synthesis Reports
- [Batch 01 — Utility, Security & Hardware Diagnostics Cross-App Synthesis](./batches/batch-01-research-synthesis.md)

### Individual Application Research Reports (Batch 01)
1. [AVG AntiVirus & Security (`com.antivirus`)](./apps/batch-01/01-avg-antivirus-security.md) — *Deep-Dive*
2. [AccuBattery (`com.digibites.accubattery`)](./apps/batch-01/02-accubattery.md) — *Deep-Dive*
3. [CCleaner – Phone Cleaner (`com.piriform.ccleaner`)](./apps/batch-01/03-ccleaner-phone-cleaner.md) — *Deep-Dive*
4. [MiraClean - File Manager (`com.learned.guard.jildo`)](./apps/batch-01/04-miraclean-file-manager.md) — *Listing Analysis + Visual Gap Flags*

---

## 3. Category Coverage Registry

| Design Category | Researched Apps | Current Benchmark Reference | Status |
| :--- | :--- | :--- | :--- |
| **Technical Diagnostics & Telemetry** | AccuBattery | **AccuBattery** (Data clarity, scientific cards, AMOLED discipline) | Active (Batch 01) |
| **Storage Cleaners & Media Triage** | CCleaner, MiraClean | **CCleaner** (Card-based storage breakdown & media review IA) | Active (Batch 01) |
| **Mobile Security & Antivirus** | AVG AntiVirus | **AVG AntiVirus** *(Reference for hero status hierarchy only; avoid monetization anti-patterns)* | Active (Batch 01) |
| **File Managers & Archives** | MiraClean *(partial — screenshots needed)* | Pending stronger reference in Batch 02+ | Needs Evidence |
| **Productivity & Document Scanning (OCR)** | — | Pending future batch | Planned |
| **Finance & AutoPay / Subscriptions** | — | Pending future batch | Planned |
| **Education & Exam Portals** | — | Pending future batch | Planned |
| **Media & Gallery Editors** | — | Pending future batch | Planned |
| **System Settings & Control Centers** | — | Pending future batch | Planned |

---

## 4. How to Expand This Library (Future Batches)
1. Supply new Google Play Store links, official websites, or uploaded screenshots/recordings for Batch 02+.
2. Each new app receives its own standalone 17-section report under `apps/batch-XX/`—never merged into an existing app report.
3. If screenshots are supplied for a previously `UNKNOWN`-flagged app (such as **MiraClean**), upgrade the relevant sections from `UNKNOWN` / `REPORTED` to `OBSERVED` and log the revision date inside that app's report.
4. Update the Category Coverage Registry and Reusable Pattern Library with newly validated cross-app conventions.
