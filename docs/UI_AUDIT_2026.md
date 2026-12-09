# Tetrad Slov — UI Foundation Audit (Dec 2026)

Scope: theme, color, typography, shape, spacing, elevation, components, icons, motion, accessibility.
Method: static scan of 69 UI files in `composeApp/src/*/kotlin/.../ui` + WCAG contrast math. No device run yet
(font-scale and 360dp checks are code-based estimates and need a device pass).
Paths below are relative to `composeApp/src/commonMain/kotlin/uz/nodirbek/flashcardsapp/`.

---

## 1. Executive summary

| Area | Score | One line |
|---|---|---|
| Color | 5/10 | Distinctive warm "Paper" brand palette, but 4 of 8 accent pairs fail WCAG, 440 direct `Fd*` uses bypass the theme. |
| Typography | 4/10 | Good pairing (Outfit + Inter), but 495 hardcoded `fontSize` vs 15 `typography.` refs — the type scale is effectively unused. |
| Shape | 4/10 | No `Shapes` in `MaterialTheme`; 14 different corner radii (2–24dp + 50%). |
| Spacing | 5/10 | Mostly 4/8 grid, but 10dp/14dp/6dp/5dp are very common (off-grid). |
| Accessibility | 3/10 | Dark-mode on-colors fail badly (1.46:1), only 11 `contentDescription`s in the whole UI, no haptics. |

- **Biggest risk for learners:** correct/incorrect feedback colors (green/red/orange) have low contrast, and in dark mode text on green buttons is ~unreadable.
- **Biggest maintainability risk:** design decisions live in screens, not tokens — any restyle means editing ~1,000 call sites.
- **Keep the brand.** The cream + terracotta "notebook" identity is a real differentiator against Duolingo green / Quizlet blue. Fix it, don't replace it.
- Edge-to-edge is already on (`androidMain/.../MainActivity.kt:16`). Predictive back is not declared.
- Recommended path: **tokens first** (1–2 days), then migrate screens one by one, StudyScreen first.

---

## 2. Inventory (facts from code)

### Theme
- `ui/theme/Theme.kt:16-32` light scheme, `:35-52` dark scheme. Only 16 roles set; `secondaryContainer`, `tertiaryContainer`, `surfaceContainer*`, `outlineVariant`, `inverse*`, `scrim` fall back to M3 baseline **purple** defaults → stray purple tints possible in M3 components (menus, chips, nav bar indicator).
- `Theme.kt:67` `dynamicColor = false` by default; Material You supported on Android 12+ (`androidMain/.../DynamicColorScheme.android.kt:10`). When enabled, hardcoded `Fd*` colors in screens will clash with the wallpaper palette.
- `Theme.kt:73-77` `MaterialTheme(colorScheme, typography)` — **no `shapes`** passed.
- `LocalIsDarkTheme` (`Theme.kt:14`) is used by screens to branch colors manually (e.g. `ui/screen/StudyScreen.kt:302,498,506,648,656,813`) — a symptom of missing color roles.

### Color (`ui/theme/Color.kt`)
- Light: bg `#FAF7F2`, surface `#FFFDF9`, surface2 `#F3EEE6`, text `#2B2620`, sub `#7A7064`, border `#E6DED2`, primary terracotta `#C2562E` (:7-16).
- Semantic accents borrowed from Duolingo-like saturated set: green `#23B26D`, red `#FF4B4B`, orange `#FF9600`, purple `#8F6CF6` (:18-31).
- Dark: bg `#1C1A17` (warm dark gray, not true black — good), primary `#F08A5D` (:34-40).
- Legacy aliases `Accent500`, `Neutral900`… (:43-49) — dead-weight naming.
- Hardcoded `Color(0x…)` outside theme: **59** (StudyScreen 16, StatsScreen 6, UnitResultScreen 5, HomeScreen 5, RecentlyDeletedScreen 5, FlashcardsScreen 4, BottomNavBar 4…). Examples: gold `#FFD700` banner `StudyScreen.kt:266`, iOS-gray `#1C1C1E`/`#3C3C3E` in `ui/navigation/BottomNavBar.kt:72,156,167`, blue-gray `#2A2A3D` in StudyScreen `:302` (off-palette, cold vs warm theme).
- Direct `Fd*` uses in screens: **440**; `colorScheme.` uses: 630.

### Typography (`ui/theme/Type.kt`)
- Outfit (display/title/label, Bold→Black) + Inter (body). Loaded as Google downloadable fonts (`androidMain/.../Type.android.kt`) — **no bundled fallback**: devices without up-to-date Play Services (common on budget/Huawei devices in the CIS) render Roboto at first launch.
- Inter only loaded in 3 weights; Outfit has no Cyrillic? → **Outfit supports Latin only** (Google Fonts lists Latin/Latin-ext). Russian text in titles falls back to system font → mixed fonts in one screen. *Needs a device check, high likelihood.*
- Line heights set only for body styles (`Type.kt:27-29`); titles/labels have none → inconsistent rhythm with Cyrillic ascenders.
- Screens: **495** `fontSize = N.sp` across **31 distinct sizes** (9–80sp), vs **15** `MaterialTheme.typography` refs. Most used: 13/14sp (79 each), 12sp (74), 15sp (65). 9–10sp labels (12 uses) are below readable minimum.

### Shape
- `RoundedCornerShape` sizes in use (count): 12dp 92, 14dp 80, 10dp 58, 8dp 38, 16dp 27, 20dp 14, 2dp 9, 50% 5, 24dp 5, 6dp 3, 3dp 3, 9/5/4dp 1 each → **14 radii**.

### Spacing
- Off-4dp-grid values are heavily used: 14dp ×161, 10dp ×144, 2dp ×72, 5dp ×65, 6dp ×62, 3dp ×24, plus 7/9/11/13/15/22/34/38/46/50/54/58dp.

### Elevation / borders
- 0 `shadow()`, 0 `tonalElevation`, **104 `border()`** — the app uses a flat "bordered paper" style; depth comes from a custom 3D press shadow (`shadowColor` in StudyScreen `:814`). Consistent with brand, fine.
- Border `#E6DED2` on bg = 1.25:1, dark 1.29:1 — decorative ok, but if borders are the *only* boundary of an input/card, WCAG 1.4.11 needs 3:1.

### Components
- Primary CTA height 52dp (×28), 48dp (×15) — ok, but two heights.
- Bottom nav: custom translucent bar with iOS-style colors (`BottomNavBar.kt:72-74`), not M3 `NavigationBar`.
- Only 33 `Icon(` calls; icon set `Icons.Default` (23) + `AutoMirrored.Filled` (6) — Filled style, no Rounded set. Many visuals are custom.
- `TextOverflow.Ellipsis` used only twice in the whole UI → long ru/uz strings will wrap/overflow unpredictably.

### Motion / haptics
- Tween durations: 200, 220, 250, 260, 300, 350, 400, 420, 700ms (9 values). No shared motion tokens; no spring usage visible in counts.
- **0 haptic feedback** usages — the single most "felt" quality gap vs Duolingo on card swipe/answer.

---

## 3. Accessibility & quality checks

### Contrast (WCAG 2.2 AA: text 4.5:1, large text/UI 3:1)

| Pair | Ratio | Result |
|---|---|---|
| Text / bg (light) | 14.03 | ✅ |
| TextSub / bg | 4.54 | ✅ barely |
| TextSub / surface2 | 4.20 | ❌ small text |
| White / primary `#C2562E` | 4.50 | ✅ at the edge |
| Primary text on bg | 4.21 | ❌ small text (links, accent labels) |
| White / green `#23B26D` | **2.74** | ❌ (correct-answer button) |
| Green text on bg | 2.57 | ❌ |
| White / red `#FF4B4B` | 3.30 | ❌ small text |
| White / orange `#FF9600` | **2.18** | ❌ |
| White / purple | 3.72 | ❌ small text |
| Dark: text / bg | 13.96 | ✅ |
| Dark: sub / surface | 5.75 | ✅ |
| Dark: onPrimary / primary | 7.03 | ✅ |
| Dark: onSecondary `#EAE6DF` / secondary `#4FD897` | **1.46** | ❌❌ (`Theme.kt:39-40`) |
| Dark: onTertiary / tertiary | 2.19 | ❌ (`Theme.kt:41-42`) |
| Dark: onError / error `#FF8F8F` | **1.76** | ❌ (`Theme.kt:50-51`) |
| Gold banner text `#7A5500` / `#FFD700` | 4.79 | ✅ |

### Other
- **Color-only signals:** ✅ *Correction:* swipe overlays already show ✓/✕ glyphs + "ПОМНЮ/ЗАБЫЛ" labels (`StudyScreen.kt:723-768`) and rate buttons have ✕ + text. Finding #3 is not an issue.
- **Touch targets:** e.g. dismiss button `Box(Modifier.size(20.dp).clickable…)` in `ui/screen/AddWordBottomSheet.kt:165` — 20dp < 48dp. Expect more; do a `minimumInteractiveComponentSize()` sweep.
- **TalkBack:** 11 `contentDescription`s total for 69 UI files; custom clickable `Box`es lack `role`/labels → screen-reader users can't use study flow.
- **Font scaling:** fixed `height(...)` on text containers + 495 hardcoded sp → expect clipping at 130%+, almost certain at 200%. Needs device check.
- **ru/uz strings:** almost no `maxLines`/ellipsis; Uzbek Latin words (e.g. "Takrorlash", "O'rganilgan so'zlar") and Russian ("Повторить сейчас") are ~30–60% longer than English — buttons at 52dp with fixed widths will wrap.

---

## 4. Trend benchmark (what to adopt, what to skip)

| Trend (source) | Fit for Tetrad Slov | Verdict |
|---|---|---|
| **M3 Expressive** — bolder type, larger shape scale, spring motion (Google, I/O 2025) | Learning apps benefit from emphasis + playful motion | ✅ Adopt shapes + springs, keep palette |
| **Large rounded shapes** (M3 shape scale 4/8/12/16/28/full; Duolingo ~16dp cards, pill buttons) | Fits "friendly notebook" | ✅ Consolidate to 5 radii |
| **Tactile 3D buttons** (Duolingo signature bottom-edge "lip") | Already partly done (press shadow) | ✅ Keep, make it a component |
| **Haptics on answers / streaks** (Duolingo, iOS HIG "Playing haptics") | High reward, low cost | ✅ Quick win |
| **Dynamic color / Material You** (Android 12+) | Conflicts with a brand-led palette; Duolingo/Quizlet don't use it | ⚠️ Keep as opt-in only after tokens fixed |
| **Warm dark gray vs true black** (M3 recommends `#121212`-ish tones; OLED fans want black) | Current warm `#1C1A17` matches paper brand | ✅ Keep; optional "AMOLED" toggle later |
| **Edge-to-edge** (mandatory targetSdk 35) | Already on | ✅ Done |
| **Predictive back** (Android 14+/16 default) | Free polish | ✅ Add `enableOnBackInvokedCallback` + Compose `PredictiveBackHandler` |
| **Adaptive layouts / foldables** (M3 adaptive, WindowSizeClass) | Small share of target users on mid-range phones | ⏳ Later (tablet = 2-pane deck list) |
| **Liquid Glass / heavy blur** (iOS 26) | Costly on mid-range Android, hurts contrast | ❌ Skip (current translucent nav is enough) |
| **Mascot + celebratory illustrations** (Duolingo, Busuu) | Strong for retention, but big art cost | ⏳ Open question |
| **Card-first study UI with large term type** (Anki, Quizlet: 28–40sp term) | Core screen | ✅ Use displaySmall/headline tokens |

---

## 5. Findings table

| # | Area | Current | Problem | Reference | Recommendation | Sev | Eff |
|---|---|---|---|---|---|---|---|
| 1 | Color/a11y | `Theme.kt:39-40,41-42,50-51` | Dark on-colors 1.46–2.19:1 | WCAG 1.4.3 | `onSecondary/onTertiary/onError = #1C1A17` (dark text) | Critical | S |
| 2 | Color/a11y | green/orange/red buttons with white text | 2.2–3.3:1 | WCAG 1.4.3 | Darken fills: green `#177F4B` (5.0:1), red `#D63A3A`, orange → use dark text `#2B2620` on orange | Critical | S |
| 3 | a11y | swipe feedback `StudyScreen.kt:723-768` | ~~Color-only meaning~~ already has ✓/✕ + labels | WCAG 1.4.1 | None needed | — | — |
| 4 | a11y | 11 contentDescriptions, clickable Boxes | TalkBack unusable | Android a11y, WCAG 4.1.2 | Labels + `Modifier.semantics{role=Button}` on all custom clickables | High | M |
| 5 | a11y | `AddWordBottomSheet.kt:165` 20dp target | < 48dp | M3, WCAG 2.5.8 | `minimumInteractiveComponentSize()`; sweep | High | S |
| 6 | Theme | `Theme.kt:16-52` 16 roles only | M3 defaults leak purple into containers | M3 color roles | Define full scheme incl. `surfaceContainer*`, `*Container`, `outlineVariant` | High | S |
| 7 | Color | 59 `Color(0x…)` + 440 `Fd*` in screens, `isDarkTheme` branching | Theme bypassed, dynamic color breaks | M3 theming | Add `ExtendedColors` (success/warning/streak/gold) via CompositionLocal; migrate | High | L |
| 8 | Type | 495 hardcoded sp, 31 sizes | No hierarchy, breaks scaling | M3 type scale | Map to 13 tokens; lint rule to ban `fontSize =` in screens | High | L |
| 9 | Type | Outfit (Latin only) for titles | Russian titles fall back to system font | Google Fonts glyph coverage | Swap to **Nunito** or **Manrope** (Cyrillic, rounded/friendly) or **Onest**; bundle `.ttf` | High | M |
| 10 | Type | Downloadable fonts only | Roboto fallback without GMS | Android docs | Bundle fonts in `composeResources/font` (also unblocks iOS) | Med | S |
| 11 | Shape | 14 radii, no `Shapes` | Inconsistent | M3 shape scale | 5-step scale (below) in `MaterialTheme(shapes=)` | Med | M |
| 12 | Spacing | 10/14/5/6dp very common | Off-grid rhythm | M3 4dp grid | `Spacing` tokens: 4,8,12,16,20,24,32,48 | Med | M |
| 13 | Motion | 9 durations, 0 haptics | Feels flat on answers | M3 motion, HIG haptics | Motion tokens + `HapticFeedbackType` on flip/answer/level-up | Med | S |
| 14 | Nav | iOS colors `BottomNavBar.kt:72-74,156,167` | Off-brand cold grays | brand consistency | Use `surface` @ 0.9 + `outlineVariant` | Med | S |
| 15 | Text | 2 ellipsis uses | ru/uz overflow | i18n best practice | `maxLines` + ellipsis on cards/buttons; test pseudo-locale (`en-XA`) | Med | M |
| 16 | Type | 9–10sp labels (12 uses) | Unreadable | M3 min labelSmall 11sp | Min 11sp, prefer 12sp | Low | S |
| 17 | Back | no predictive back | Missing system polish | Android 14+ | Manifest flag + handlers | Low | S |
| 18 | Color | legacy aliases `Color.kt:43-49` | Naming noise | — | Remove after migration | Low | S |

---

## 6. Proposed design tokens (Kotlin spec)

```kotlin
// ── Color: brand-preserving, contrast-checked ──────────────────────────────
private val LightColors = lightColorScheme(
    primary = Color(0xFFB54C25),            // slightly deeper terracotta: white 5.2:1, on bg 4.9:1
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBEDE6), onPrimaryContainer = Color(0xFF5A2210),
    secondary = Color(0xFF177F4B),          // success green: white 5.0:1
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F8F0), onSecondaryContainer = Color(0xFF0D4A2B),
    tertiary = Color(0xFF6A4FCC), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE7FE), onTertiaryContainer = Color(0xFF2E1F6B),
    error = Color(0xFFD63A3A), onError = Color.White,
    errorContainer = Color(0xFFFFF0F0), onErrorContainer = Color(0xFF7A1414),
    background = Color(0xFFFAF7F2), onBackground = Color(0xFF2B2620),
    surface = Color(0xFFFFFDF9), onSurface = Color(0xFF2B2620),
    surfaceVariant = Color(0xFFF3EEE6), onSurfaceVariant = Color(0xFF6B6157), // 5.0:1 on surface2
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFDF9),
    surfaceContainer = Color(0xFFF7F3EC), surfaceContainerHigh = Color(0xFFF3EEE6),
    surfaceContainerHighest = Color(0xFFEDE6DB),
    outline = Color(0xFF8F8478),            // ≥3:1 for inputs
    outlineVariant = Color(0xFFE6DED2),     // decorative dividers
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFF08A5D), onPrimary = Color(0xFF1C1A17),
    primaryContainer = Color(0xFF4A2A1C), onPrimaryContainer = Color(0xFFFFDBCC),
    secondary = Color(0xFF4FD897), onSecondary = Color(0xFF0D2A1B),   // was 1.46:1
    secondaryContainer = Color(0xFF1A3D2A), onSecondaryContainer = Color(0xFFB8F2D2),
    tertiary = Color(0xFFA78BFA), onTertiary = Color(0xFF1E1440),     // was 2.19:1
    error = Color(0xFFFF8F8F), onError = Color(0xFF3D0A0A),           // was 1.76:1
    errorContainer = Color(0xFF5A1A1A), onErrorContainer = Color(0xFFFFDADA),
    background = Color(0xFF1C1A17), onBackground = Color(0xFFEAE6DF),
    surface = Color(0xFF262320), onSurface = Color(0xFFEAE6DF),
    surfaceVariant = Color(0xFF2F2B27), onSurfaceVariant = Color(0xFFA39C92),
    surfaceContainerLow = Color(0xFF221F1C), surfaceContainer = Color(0xFF262320),
    surfaceContainerHigh = Color(0xFF2F2B27), surfaceContainerHighest = Color(0xFF3A352F),
    outline = Color(0xFF7A7166), outlineVariant = Color(0xFF3A352F),
)

// Extra semantic roles not in M3
@Immutable data class ExtendedColors(
    val warning: Color, val onWarning: Color, val warningContainer: Color,
    val streak: Color,  val gold: Color, val onGold: Color,
)
val LightExtended = ExtendedColors(
    warning = Color(0xFFFF9600), onWarning = Color(0xFF2B2620), warningContainer = Color(0xFFFFF4E5),
    streak = Color(0xFFFF9600), gold = Color(0xFFFFD700), onGold = Color(0xFF7A5500))
val DarkExtended = ExtendedColors(
    warning = Color(0xFFFFB347), onWarning = Color(0xFF2B1A00), warningContainer = Color(0xFF3D2A1A),
    streak = Color(0xFFFFB347), gold = Color(0xFFD4AF37), onGold = Color(0xFF1C1A17))
val LocalExtendedColors = staticCompositionLocalOf { LightExtended }

// ── Typography: Cyrillic-safe display face, body Inter (Cyrillic ok) ────────
// Display = Nunito (or Manrope/Onest) bundled; Body = Inter bundled
val Typography = Typography(
    displayLarge  = TextStyle(Display, FontWeight.ExtraBold, 48.sp, lineHeight = 56.sp),
    displayMedium = TextStyle(Display, FontWeight.ExtraBold, 40.sp, lineHeight = 48.sp), // study term
    displaySmall  = TextStyle(Display, FontWeight.Bold,      32.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(Display, FontWeight.Bold,      28.sp, lineHeight = 36.sp),
    headlineMedium= TextStyle(Display, FontWeight.Bold,      24.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(Display, FontWeight.Bold,      20.sp, lineHeight = 28.sp),
    titleLarge    = TextStyle(Display, FontWeight.Bold,      18.sp, lineHeight = 24.sp),
    titleMedium   = TextStyle(Display, FontWeight.SemiBold,  16.sp, lineHeight = 22.sp),
    titleSmall    = TextStyle(Display, FontWeight.SemiBold,  14.sp, lineHeight = 20.sp),
    bodyLarge     = TextStyle(Body,    FontWeight.Normal,    16.sp, lineHeight = 24.sp),
    bodyMedium    = TextStyle(Body,    FontWeight.Normal,    14.sp, lineHeight = 20.sp),
    bodySmall     = TextStyle(Body,    FontWeight.Normal,    12.sp, lineHeight = 16.sp),
    labelLarge    = TextStyle(Display, FontWeight.Bold,      15.sp, lineHeight = 20.sp), // buttons
    labelMedium   = TextStyle(Display, FontWeight.SemiBold,  12.sp, lineHeight = 16.sp),
    labelSmall    = TextStyle(Display, FontWeight.SemiBold,  11.sp, lineHeight = 16.sp),
)

// ── Shape: 5 radii (replaces 14) ────────────────────────────────────────────
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // progress bars, tags
    small      = RoundedCornerShape(8.dp),   // chips, small inputs
    medium     = RoundedCornerShape(12.dp),  // list rows, inputs
    large      = RoundedCornerShape(16.dp),  // cards, buttons
    extraLarge = RoundedCornerShape(28.dp),  // bottom sheets, study card, dialogs
)  // + CircleShape / 50% for pills & avatars
// Migration: 2,3→4 · 5,6,9,10→8 · 14→12 or 16 · 20,24→16 or 28

// ── Spacing (4dp grid) ──────────────────────────────────────────────────────
object Spacing { val xxs=4.dp; val xs=8.dp; val sm=12.dp; val md=16.dp
                 val lg=20.dp; val xl=24.dp; val xxl=32.dp; val xxxl=48.dp
                 val screen=20.dp }   // horizontal screen padding

// ── Elevation / depth: keep flat-paper style ───────────────────────────────
object Depth { val border = 1.dp; val pressLip = 4.dp /* 3D button */; val sheetTonal = 1.dp }

// ── Sizes ───────────────────────────────────────────────────────────────────
object Sizes { val buttonHeight = 52.dp; val buttonHeightSmall = 40.dp
               val minTouch = 48.dp; val iconSm = 20.dp; val icon = 24.dp }

// ── Motion ──────────────────────────────────────────────────────────────────
object Motion { const val short = 150; const val medium = 250; const val long = 400
                val emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
                val bouncy = spring<Float>(dampingRatio = 0.6f, stiffness = 400f) } // card flip, success
```

---

## 7. Roadmap

**Quick wins (≤1 day)**
1. Fix dark on-colors (#1) and darken success/error fills (#2).
2. ✓/✗ icon + label on swipe overlays (#3).
3. Haptics on flip, correct, wrong, level complete (#13).
4. Min 11sp text, 48dp touch-target sweep on custom clickables (#5, #16).
5. Bottom nav: replace iOS grays with theme roles (#14).
6. Predictive back flag (#17).

**Medium (1–2 weeks)**
7. Full color scheme + `ExtendedColors` + `AppShapes` + `Spacing` + `Motion` tokens (#6, #11, #12).
8. Bundle fonts; switch display face to a Cyrillic-capable one (#9, #10).
9. Migrate StudyScreen → HomeScreen → Stats → rest; remove `isDarkTheme` branches and `Color(0x…)` (#7).
10. contentDescriptions + semantics roles (#4); ellipsis/maxLines + pseudo-locale test (#15).

**Bigger**
11. Replace hardcoded sp with typography tokens everywhere; add a Detekt/grep CI check banning `fontSize =`/`Color(0x` in `ui/screen` (#8).
12. Shared component library: `TsPrimaryButton` (3D lip), `TsCard`, `TsChip`, `TsProgress`.
13. Mascot/illustration pass for empty states & celebrations; tablet 2-pane layout.

---

## 8. Keep (already good)
- Warm "Paper" identity (cream + terracotta, notebook background) — unique in the category.
- Warm dark gray dark mode instead of pure black; dark text/sub contrast is excellent (13.96 / 5.75).
- Outfit + Inter pairing idea (expressive headings, neutral body) — just needs Cyrillic.
- Flat bordered surfaces + 3D press lip: tactile, cheap to render on mid-range phones.
- Edge-to-edge already enabled; dynamic color offered as opt-in.
- Tween durations mostly 250–400ms — in the right range, just needs consolidation.

## 9. Open questions
1. Is terracotta the final brand color, or open to adjustment (I propose `#B54C25` for contrast)?
2. Display font: Nunito (rounded, Duolingo-adjacent), Manrope (modern/neutral), or Onest (designed with Cyrillic first)?
3. Mascot / illustrations — budget and timeline?
4. Offer an "AMOLED black" option, or keep warm dark only?
5. Should dynamic color stay at all, given the brand-led palette?
6. Priority: accessibility fixes first (my recommendation) or visual refresh first?

*Needs device verification: Outfit Cyrillic fallback, 130%/200% font scale, 360dp width with ru/uz strings.*

---

## Status (2026-12-07): quick wins applied
- #1 Dark on-colors fixed (`Theme.kt`). #2 light scheme `primary/secondary/tertiary/error` use new AA fills (`FdPrimaryAA`, `FdGreenAA`, `FdRedAA`, `FdPurpleAA`); `FdTextSub` → `#6B6157`. **Direct `Fd*` uses in screens still have the old low-contrast fills** — fixed only by the token migration (#7), because darkening them globally would hurt dark-mode text.
- #13 Haptics: Confirm/Reject on every card rating in study + forgotten-practice sessions.
- #16 All 9/10sp text → 11sp. #5 the 20dp close target in AddWordBottomSheet → 48dp + click label.
- #14 Bottom nav uses theme `surface`/`onSurfaceVariant` instead of iOS grays.
- #17 `android:enableOnBackInvokedCallback="true"`.
