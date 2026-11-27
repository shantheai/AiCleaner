# Universal Android Design Principles, 100-Point Audit Rubric & Multi-Project Profiles

This document defines the universal quality bar for every Android application informed by this intelligence library. These rules are **platform-native, product-agnostic, and reusable** across utilities, productivity tools, finance apps, scanners, portals, and diagnostics apps.

---

## 1. Universal Android Design Principles

### A. Visual Hierarchy & Focal Discipline
- **One Dominant Focal Point per Screen:** Every primary viewport must establish one unmistakable visual anchor (e.g., a live system health status ring, a primary task summary, or an active workflow canvas).
- **Clear Action Weighting:** Use Material 3 button emphasis tiers intentionally—one high-emphasis `Filled` primary CTA per screen, supported by `FilledTonal` secondary actions, `Outlined` alternatives, and `TextButton` low-emphasis links.
- **Scannable Secondary Metadata:** Timestamps, byte counts, units (`mA`, `MB`, `%/h`), and helper labels must stay visually subordinate through smaller type scale and `onSurfaceVariant` tone rather than competing with headlines.
- **No Competing Dashboards:** Avoid cramming 3+ equal-weight hero widgets, promotional banners, and alert badges above the fold.

### B. Material Design 3 & Native Android Conventions
- **Semantic Color Roles, Not Hardcoded Hex:** Build UIs on `MaterialTheme.colorScheme` (`primary`, `secondary`, `tertiary`, `surfaceContainerLowest` through `surfaceContainerHighest`, `onSurface`, `onSurfaceVariant`, `error`, `outlineVariant`). Support Dynamic Color (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) on Android 12+ unless a deliberate brand-locked palette is required by a specific Project Design Profile.
- **Edge-to-Edge by Default:** Always invoke `enableEdgeToEdge()`, draw behind translucent system bars, and consume `WindowInsets` (`Scaffold` padding, `statusBarsPadding()`, `navigationBarsPadding()`, `imePadding()`).
- **Predictive Back & Standard Navigation:** Respect Android's system back gesture at every sub-screen, modal sheet, and multi-step flow. Never hijack back gestures with surprise upsell interstitials.

### C. Spacing, Grid & Visual Proportions
- **4dp / 8dp Spatial Rhythm:** Base micro-spacing on `4.dp` increments (`4.dp`, `8.dp`, `12.dp`) and structural layout padding on `8.dp` increments (`16.dp` horizontal screen margin on compact phones, `24.dp` on medium/expanded screens, `12.dp`–`16.dp` card internal padding, `12.dp`–`16.dp` inter-card gap).
- **Optical Alignment:** Align icons, baselines, and numeric figures cleanly; use `fontFeatureSettings = "tnum"` (tabular lining numerals) on live telemetry, countdowns, file sizes, and currency columns so numbers never jitter as values update.
- **Breathing Room Over Density:** High-information screens (such as battery diagnostics or storage analyzers) must group related metrics inside distinct surface containers with clear section dividers instead of raw wall-to-wall text.

### D. Adaptive & Multi-Form-Factor Architecture
- **Window Size Class Responsiveness:** Design layouts using `WindowWidthSizeClass` (`Compact`, `Medium`, `Expanded`) and `BoxWithConstraints` rather than fixed screen dimensions.
- **Canonical Navigation Switching:**
  - `Compact` (< 600dp): `NavigationBar` (3–5 destinations max) in the natural bottom thumb zone.
  - `Medium` (600dp–840dp): `NavigationRail` on the leading edge.
  - `Expanded` (> 840dp): Permanent `NavigationRail` or `NavigationDrawer` paired with List-Detail or Supporting Pane two-column layouts, with readable single-column content constrained via `Modifier.widthIn(max = 600.dp)`–`840.dp`.

### E. Accessibility & Ergonomics
- **48dp × 48dp Minimum Touch Targets:** Every interactive control (including small info icons, close buttons, chips, and list checkboxes) must satisfy the 48dp touch-target minimum.
- **WCAG Contrast Compliance:** Maintain ≥ 4.5:1 contrast for normal body text and ≥ 3.0:1 for large display text, icons, chart strokes, and focus borders across both Light and Dark themes.
- **Font Scaling Resilience:** Use `sp` for all text and design cards to wrap or reflow gracefully up to 200% system font scale without clipping labels or breaking button layouts.
- **Meaningful Semantics:** Supply clear `contentDescription` on icons/visuals, merge compound card labels using `Modifier.semantics(mergeDescendants = true)`, and announce dynamic state changes (e.g., scan completion) cleanly for TalkBack.

### F. Trust, Honest UX & Commercial Ethics
- **Zero Manufactured Anxiety:** Never trigger red/amber warnings for normal OS states, unpurchased Pro features, or harmless app caches. Reserve `error` tones strictly for genuine failures, destructive actions, or verified security threats.
- **Transparent System Claims:** Align utility copy with real Android OS behavior (e.g., avoid misleading "RAM Boost" or "1-Tap CPU Cooler" claims on modern Android versions).
- **Respectful Monetization Boundaries:** Clearly badge paid features *before* the user invests effort, allow clean dismissal of upgrade prompts, and never disguise ads or paywall triggers as native system dismiss buttons or scan alerts.

---

## 2. 100-Point Professional Design Quality Audit Rubric

Use this standardized 10-dimension rubric (10 points per dimension = 100 points total) to evaluate any researched Play Store application or internal Android build. **Never inflate scores.** When screens are inaccessible (`UNKNOWN`), cap or note audit confidence explicitly and deduct for documented friction rather than guessing perfection.

| # | Audit Dimension | Weight | 9–10 (Benchmark) | 6–8 (Competent / Mixed) | 0–5 (Deficient / Anti-Pattern) |
| :-: | :--- | :-: | :--- | :--- | :--- |
| 1 | **Visual Hierarchy & Scannability** | 10 | Instant focal point, clear primary/secondary separation, effortless 3-second scan | Clear hero element, but secondary banners or bloat compete for attention | Cluttered screen, equal-weight boxes, unclear starting action |
| 2 | **Layout & Spatial Discipline** | 10 | Consistent 4dp/8dp grid, balanced whitespace, clean card grouping | Mostly structured, occasional cramped modules or inconsistent padding | Tight walls of text, uneven margins, misaligned elements |
| 3 | **Navigation & Information Architecture** | 10 | Shallow, predictable 3–5 pillar IA; native back behavior; ergonomic thumb reach | Logical structure with minor overlap or deep hidden tools | Maze-like menus, cross-sell detours, broken back expectations |
| 4 | **Typography & Readability** | 10 | Distinct M3 type scale, strong numeric emphasis, crisp unit formatting | Legible overall but inconsistent weights or dense notification/label copy | Poor contrast, truncated labels, noisy type styles |
| 5 | **Color System & Surface Theming** | 10 | Cohesive semantic palette, purposeful dark/AMOLED mode, WCAG-compliant contrast | Recognizable palette, but harsh alerts or paywalled dark theme | Clashing colors, misleading red/amber alarms, muddy dark contrast |
| 6 | **Component Craft & Consistency** | 10 | Native M3 components, predictable card/control grammar, clear states | Clean core cards, mixed legacy/modern widgets across sub-screens | Disjointed controls, ad cards mimicking UI controls |
| 7 | **Motion, Feedback & System States** | 10 | Meaningful progress/loading, helpful empty/onboarding states, calm transitions | Functional progress indicators, weak empty states or cold-start confusion | Abrupt jumps, fake scan animations, unhelpful generic errors |
| 8 | **Accessibility & Ergonomic Reach** | 10 | ≥48dp targets, strong contrast, scalable text, TalkBack-friendly hierarchy | Core actions reachable, small secondary icons or tight notification density | Tiny tap zones, low-contrast text, inaccessible custom charts |
| 9 | **Trust, Transparency & Ethical UX** | 10 | Honest telemetry, truthful OS claims, non-deceptive permissions and pricing | Generally safe utility, occasional upsell friction or exaggerated claims | Faux-urgency warnings, disguised upsells, fear-mongering alerts, spam pushes |
| 10 | **Commercial Polish & Platform Fit** | 10 | Feels genuinely native to modern Android; balanced monetization; adaptive ready | Mature feature set weighed down by ad fatigue or legacy Android habits | Feels dated, ad-choked, redundant with stock OS without clear value |

### Score Interpretation Bands
- **90–100:** Industry Benchmark — study closely for reusable excellence.
- **75–89:** Strong Commercial Execution — adopt strengths selectively; resolve noted friction.
- **60–74:** Mixed Utility — clear architectural value undermined by monetization, clutter, or dated ergonomics.
- **Below 60:** High Friction / Unverified — do not emulate holistically; extract isolated lessons or anti-patterns only.

---

## 3. Multi-Project Design Profile Separation

All apps share **Section 1 (Universal Android Design Principles)**, while each independent project defines its own **Project Design Profile** to preserve distinct brand personality and domain fit:

| Project Example | Primary Domain | Recommended Surface Language | Color Strategy | Visual Density |
| :--- | :--- | :--- | :--- | :--- |
| **AI Cleaner** | Storage & Device Utility | Clean M3 tonal surfaces + *optional opt-in* Liquid Glass theme in Settings | Calm teal/cyan trust palette + semantic emerald/amber/rose status | Medium (hero ring + scannable action cards) |
| **OCR Scanner** | Document Capture & Productivity | High-contrast neutral paper-inspired M3 surfaces (zero decorative clutter) | Monochrome slate + crisp cobalt action accent | Focused canvas + spacious text review |
| **AutoPay** | Personal Finance & Recurring Bills | Crisp, high-trust M3 elevated cards with strict tabular numerals | Deep trustworthy indigo/forest green + muted semantic alerts | Calm, high-whitespace financial clarity |
| **Archive Manager** | Power File & Compression Utility | Compact M3 list-detail surfaces with clear MIME-type iconography | Neutral graphite/stone + crisp categorical badges | Structured compact density for file trees |
| **SSB Portal** | Education, Training & Assessment | Structured M3 reading & study surfaces optimized for long sessions | Academic navy/warm neutral + high-contrast progress accents | Reading-optimized typographic hierarchy |

> **Governance Rule:** Never copy a surface style (such as Liquid Glass, AMOLED pitch-black, or security-shield chrome) from one Project Design Profile into another unless that project's users and domain explicitly benefit from it.
