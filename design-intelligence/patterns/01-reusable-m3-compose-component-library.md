# Reusable Material 3 & Jetpack Compose Component & Interaction Pattern Library

This library synthesizes validated Android UI/UX patterns extracted from Batch 1 research (**AVG AntiVirus**, **AccuBattery**, **CCleaner**, and **MiraClean**) into clean, non-proprietary Material Design 3 blueprints with Jetpack Compose API guidance.

> **Important:** These are reusable design and architectural specifications—not copy-paste clones of any researched app.

---

## Pattern 1: Calm Hero Status & Single-Action Banner
**Inspired By (What Works):** AVG's immediate top-of-screen status anchor + thumb-friendly primary CTA; CCleaner's prominent Quick Clean action.  
**Anti-Pattern Corrected:** Eliminates AVG's faux-urgency amber/red "issues found" alarms for non-threats and CCleaner's post-scan upsell interruptions.

### Anatomy
1. **Semantic Status Badge / Ring:** Visual health or capacity indicator driven by real, verifiable state (`Healthy`, `Attention Suggested`, `Action Required`).
2. **Primary Headline + One-Line Summary:** Plain-language takeaway (e.g., *"1.4 GB reclaimable media"* or *"All local checks passed"*).
3. **Single High-Emphasis Primary CTA:** Full-width or centered pill-shaped primary button (`heightIn(min = 48.dp)`).
4. **Subordinate Metadata Row:** Last-updated timestamp or scope label in `labelMedium` / `onSurfaceVariant`.

### States
- **Idle / Ready:** Neutral tonal surface (`surfaceContainerLow`), calm status accent, clear CTA label.
- **Active Progress:** Determinate `LinearProgressIndicator` or `CircularProgressIndicator` with truthful stage label and a visible `Cancel` affordance.
- **Completed / Clean:** Positive confirmation card with exact delta achieved (e.g., *"Freed 820 MB"*)—never an automatic jump into a paywall.
- **Error / Permission Needed:** Inline calm banner explaining *why* a permission is needed with a clear action button.

### Jetpack Compose & M3 API Guidance
- Container: `ElevatedCard` or `Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(24.dp))`.
- Primary CTA: `Button(shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp))`.
- Progress & Status Motion: `animateFloatAsState` for smooth progress sweep; `AnimatedContent` for switching between Idle, Scanning, and Summary without layout jumps.
- Accessibility: Apply `Modifier.semantics(mergeDescendants = true)` on the status summary block and `liveRegion = LiveRegionMode.Polite` on scan completion announcements.

---

## Pattern 2: Scientific Telemetry Metric Card & Threshold Slider
**Inspired By (What Works):** AccuBattery's clear separation of primary numeric readouts (`mA`, `%`, `mAh`, `°C`) from units/labels, paired with its interactive Charge Alarm slider previewing real-world wear reduction.  
**Anti-Pattern Corrected:** Avoids cramped multi-metric text walls and clarifies cold-start states when historical calibration data is not yet accumulated.

### Anatomy
1. **Card Header:** Category icon (`20.dp`–`24.dp`) + concise `titleMedium` title + optional info tooltip button (`48.dp` touch target).
2. **Hero Metric Pair:** Large `displaySmall` or `headlineLarge` tabular numeral (`fontFeatureSettings = "tnum"`) with an inline or baseline-aligned `labelLarge` unit.
3. **2×2 or 3-Column Sub-Metric Strip:** Equally spaced secondary metrics separated by vertical `VerticalDivider` or subtle tonal pills (e.g., Screen On vs. Screen Off vs. Deep Sleep).
4. **Interactive Threshold Control (Optional):** Material 3 `Slider` with live consequence readout directly above the track so users immediately understand *why* adjusting the threshold matters.

### States
- **Calibrating / Insufficient Data:** Explicit progress bar explaining data needed (e.g., *"2 of 3 full sessions needed for accurate baseline"*) instead of blank charts or erratic numbers.
- **Live Updating:** Tabular figures prevent horizontal jumping during 1-second sensor updates.
- **Dark & AMOLED Ready:** Crisp contrast on `surfaceContainer` (standard dark) or `#000000` canvas with `#121212` card elevation strokes (opt-in AMOLED profile).

### Jetpack Compose & M3 API Guidance
- Layout: `Card` containing `Column(verticalArrangement = Arrangement.spacedBy(12.dp))` with `16.dp` internal padding.
- Typography: Use `TextStyle.copy(fontFeatureSettings = "tnum")` on all live-updating metrics.
- Charts: Use native Compose charting (`Vico` or `Canvas` reading `DrawScope.size`) with minimal horizontal gridlines, clear axis labels, and `contentDescription` summary text for TalkBack users.
- Interactive Threshold: `Slider` paired with `HapticFeedbackType.TextHandleMove` (subtle snap feedback at key detents like 80%).

---

## Pattern 3: Categorized Storage / Media Triage Breakdown
**Inspired By (What Works):** CCleaner's visual category ring + dedicated Storage Analyzer & Media Overview filters (Large Files, Similar Photos, Blurry Media, Downloads) with visual thumbnail review before deletion.  
**Anti-Pattern Corrected:** Prevents destructive one-tap bulk deletes without user review and eliminates misleading "RAM Boost" cards.

### Anatomy
1. **Segmented Proportion Bar or Donut Ring:** Color-coded capacity breakdown with an explicit legend (`Category`, `Size`, `Percentage`) so color is never the sole carrier of meaning.
2. **Filter & Sort Chip Strip:** Horizontal scrollable `FilterChip` row (`Largest`, `Oldest`, `Duplicates`, `Blurry`).
3. **Preview-First Triage List / Grid:** Visual thumbnails (via `Coil`), filename/folder subtitle, exact byte size badge, and explicit checkbox (`48.dp` target).
4. **Sticky Bottom Review Bar:** Shows selected item count + total reclaimable bytes + safe primary action (`Review & Delete` / `Compress Selected`).

### States
- **Zero Reclaimable Items (Empty State):** Celebratory, calm confirmation (*"No duplicate or oversized items found"*) rather than fabricating minor cache alerts.
- **Selection Active:** Bottom bar smoothly reveals via `AnimatedVisibility` with `navigationBarsPadding()` so it never collides with system gesture bars.
- **Safe Confirmation:** Destructive actions route through a clear `ModalBottomSheet` or `AlertDialog` stating item count, total size, and whether items move to Android Trash or are permanently deleted.

### Jetpack Compose & M3 API Guidance
- Scroll Container: `LazyColumn` or `LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 128.dp))` for automatic phone/tablet scaling.
- Sticky Action Footer: `Scaffold(bottomBar = { ... })` with `Surface(tonalElevation = 3.dp)` and `Modifier.navigationBarsPadding()`.
- Filter Row: `LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp))` with Material 3 `FilterChip`.
- Thumbnails: `AsyncImage` (`Coil`) with `ContentScale.Crop`, rounded corners (`12.dp`), and smooth placeholder/error fallbacks.

---

## Pattern 4: Adaptive 4-Pillar Navigation Architecture
**Inspired By (What Works):** AccuBattery's clean 4-tab mental model (`Charging`, `Discharging`, `Health`, `History`) and CCleaner's 4-pillar separation (`Cleaner`, `App Manager`, `Photos`, `System Info`).  
**Anti-Pattern Corrected:** Avoids AVG's overcrowded single-screen feature sprawl and deep drawer menus that hide primary tools.

### Rules
- Keep top-level destinations between **3 and 5** clear, mutually exclusive task pillars.
- Never place ads, cross-app promotional links, or "Upgrade to Pro" as a fake primary navigation tab.
- Preserve per-tab scroll position and state when switching destinations.

### Jetpack Compose & M3 API Guidance
- Use `NavigationSuiteScaffold` (`androidx.compose.material3.adaptive`) or explicit `WindowWidthSizeClass` switching:
  - `Compact` → `NavigationBar` with `NavigationBarItem` (filled icon when selected, outlined icon when unselected, concise 1-word label).
  - `Medium` / `Expanded` → `NavigationRail` on the start edge, paired with `Row` two-pane detail layouts on wide tablets.
- Routing: Type-safe `@Serializable` routes with Navigation Compose (`launchSingleTop = true`, `restoreState = true`, `saveState = true`).

---

## Pattern 5: Trust-First Permission, Notification & Monetization Guardrails
**Inspired By (Lessons Learned Across Batch 1):** Directly addresses the top UX failures documented across AVG, CCleaner, and AccuBattery's notification shade.

### 1. Pre-Permission Rationale Pattern
- Before launching Android system permission dialogs or Settings intents (e.g., Usage Access or Photo Picker), show a concise in-app rationale sheet explaining:
  1. **What** capability unlocks,
  2. **Why** it is needed,
  3. **What stays local** on the device.
- Prefer zero-permission Android APIs (such as `ActivityResultContracts.PickVisualMedia`) wherever possible.

### 2. Glanceable Persistent Notification Discipline
- When live monitoring requires a foreground notification (like AccuBattery's charging monitor), limit the collapsed view to **2 primary metrics max** (e.g., `42% • +1,850 mA • 42m left`), moving temperature, voltage, and session breakdowns into the expanded notification style (`BigTextStyle` or clean custom expanded layout) so small screens and large system fonts remain legible.

### 3. Honest Pro / Upgrade Boundary Pattern
- Mark Pro-only features upfront with a subtle tonal `Pro` badge (`AssistChip` or small pill) so users never hit surprise hard-wall traps mid-task.
- Upgrade sheets must feature a high-contrast, unmistakable close (`X`) button (`48.dp` target) and transparent billing terms—never "ghost" dismiss controls or deceptive red warning banners.
