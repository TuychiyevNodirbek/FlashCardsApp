# UI Quick Wins: Change Report & Test Checklist

Date: 2026-12-07 · Branch: `feat/builtin-essential-level1` (uncommitted) · Based on [UI_AUDIT_2026.md](UI_AUDIT_2026.md)
Build: `./gradlew :app:compileDebugKotlin` ✅ passes. **Not yet tested on a device.**

Paths are relative to `composeApp/src/commonMain/kotlin/uz/nodirbek/flashcardsapp/ui/`.

---

## Summary

| # | Change | Files | Audit ref | Risk |
|---|---|---|---|---|
| 1 | Dark-mode text on colored buttons readable | `theme/Theme.kt` | #1 | Low |
| 2 | Light-mode theme colors meet WCAG AA | `theme/Color.kt`, `theme/Theme.kt` | #2 | Low–Med (visual shift) |
| 3 | Haptic feedback on card answers | `screen/StudyScreen.kt` | #13 | Low |
| 4 | Minimum text size 11sp | 5 screens + nav | #16 | Med (possible wrapping) |
| 5 | 48dp close button + label | `screen/AddWordBottomSheet.kt` | #5 | Low |
| 6 | Bottom nav uses theme colors | `navigation/BottomNavBar.kt` | #14 | Low |
| 7 | Predictive back gesture | `app/src/main/AndroidManifest.xml` | #17 | Low |

---

## 1. Dark-mode on-colors — `theme/Theme.kt:40,42,51`

| Role | Before | After | Contrast before → after |
|---|---|---|---|
| `onSecondary` (text on green) | `#EAE6DF` | `#0D2A1B` | 1.46 → **8.5** |
| `onTertiary` (text on purple) | `#EAE6DF` | `#1E1440` | 2.19 → **6.3** |
| `onError` (text on red) | `#EAE6DF` | `#3D0A0A` | 1.76 → **7.7** |

**Check:** Settings → Dark theme. Open any screen with M3 green/purple/error buttons, chips or snackbars (e.g. delete-confirmation dialog, error states). Text on them must now be dark and clearly readable.

## 2. Light-mode AA colors — `theme/Color.kt:11,33-39`, `theme/Theme.kt:17,20,22,31`

New constants, used only by the **light** M3 color scheme:

| Role | Before | After | White text before → after |
|---|---|---|---|
| `primary` | `FdPrimary #C2562E` | `FdPrimaryAA #B54C25` | 4.50 → **5.2** |
| `secondary` | `FdGreen #23B26D` | `FdGreenAA #177F4B` | 2.74 → **5.0** |
| `tertiary` | `FdPurple #8F6CF6` | `FdPurpleAA #6A4FCC` | 3.72 → **5.9** |
| `error` | `FdRed #FF4B4B` | `FdRedAA #D63A3A` | 3.30 → **4.6** |
| `FdTextSub` (secondary text) | `#7A7064` | `#6B6157` | 4.2 → **5.2** on surface2 |

**Check:** Light theme. Elements using `MaterialTheme.colorScheme.primary/secondary/error` look slightly deeper. Brand still reads as terracotta. Gray subtitles are a bit darker.
**Known limit:** screens that use `FdGreen`/`FdRed`/`FdPrimary` directly (e.g. study answer buttons) are **unchanged** — darkening those everywhere would hurt dark-mode text. Fixed later by token migration (audit #7).

## 3. Haptics — `screen/StudyScreen.kt:29-30, 345, 353, 1080, 1083, 1228-1240`

- New helper `rememberHapticRate()` wraps the rating callback: `HapticFeedbackType.Confirm` when answer correct, `Reject` when wrong.
- Applied to `SrsSessionContent` and `ForgottenPracticeSession` (params renamed `onRateCard` → `onRateCardRaw`; call sites at `:203`, `:233` updated). Covers swipe, "Не знал/Знал" buttons and all exercise types (multi-choice, write, scramble, listen).

**Check (real phone, vibration on):**
- [ ] Swipe card right → short "confirm" tick
- [ ] Swipe card left → distinct "reject" buzz
- [ ] Tap "Знал" / "Не знал" → same two patterns
- [ ] Answer a multi-choice / write exercise right and wrong
- [ ] "Practice forgotten" session after a unit → same feedback
- [ ] Rating still saves (SRS due count changes as before)

Note: on some devices / Android < 11 Confirm/Reject may fall back to a generic tick or nothing — that's OS behavior.

## 4. Minimum 11sp text (was 9–10sp)

| Location | Text |
|---|---|
| `navigation/BottomNavBar.kt:157` | tab labels (Главная, Статистика…) |
| `screen/DeckPathScreen.kt:366, 384` | unit node badges (white text on path circles) |
| `screen/DeckScreen.kt:483` | practice tab small label |
| `screen/FlashcardsScreen.kt:195, 227` | "ЛИЦО" / "ОБОРОТ" card side tags |
| `screen/ForgettingEdgeScreen.kt:152` | urgency label |
| `screen/StatsScreen.kt:369, 433, 481, 653, 664` | stat tile labels, bar chart weekday labels, "Меньше/Больше" legend |

**Check (most likely to break — test on a narrow 360dp phone, ru + uz):**
- [ ] DeckPathScreen: badges on unit circles don't overflow the circle
- [ ] StatsScreen bar chart: weekday labels (`maxLines = 1`) not clipped
- [ ] StatsScreen mini tiles: labels on one/two lines, tile heights equal
- [ ] FlashcardsScreen side tags fit

## 5. Touch target — `screen/AddWordBottomSheet.kt:165`

`Box(Modifier.size(20.dp).clickable…)` → `Modifier.minimumInteractiveComponentSize().clickable(onClickLabel = "Закрыть")` — tap area 20dp → 48dp, TalkBack announces "Закрыть".

**Check:** Add word sheet → trigger an import error (e.g. import a broken CSV) → the ✕ on the error row is easy to tap; row height may grow slightly.

## 6. Bottom nav — `navigation/BottomNavBar.kt:71-73, 153, 162`

- Blur tint: iOS gray `#1C1C1E`/white → `colorScheme.surface` (α 0.6 dark / 0.5 light).
- Unselected icon + label: white (dark) / `#3C3C3E` (light) → `colorScheme.onSurfaceVariant`.

**Check:**
- [ ] Light + dark: bar looks warm (cream / warm brown), not cold gray
- [ ] Unselected tabs readable over scrolled content; dark-mode unselected is now muted gray (intentional, M3 style)
- [ ] With Material You (dynamic color) enabled: colors follow wallpaper palette

## 7. Predictive back — `app/src/main/AndroidManifest.xml:16`

Added `android:enableOnBackInvokedCallback="true"`.

**Check (Android 13+, gesture navigation):**
- [ ] Back gesture from a sub-screen shows the system peek/preview animation (Android 14+)
- [ ] HomeScreen custom back handling (`HomeScreen.kt:99`) still works
- [ ] UnitFlowScreen back still opens the exit dialog (`UnitFlowScreen.kt:54`)
- [ ] Back from bottom sheets / dialogs closes them, doesn't leave the screen

---

## Regression smoke test (5 min)
- [ ] Cold start, onboarding, home loads (light + dark)
- [ ] Full study session to unit result screen
- [ ] Add word, import CSV
- [ ] Stats screen, all tabs
- [ ] Toggle theme and Material You in settings

## Rollback
All changes are uncommitted: `git restore <file>` per item, or `git restore app composeApp` for everything.
