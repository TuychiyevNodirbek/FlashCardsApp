# UX/UI Audit: the "Repeat cards" (SRS review) flow

**Scope:** Home → "Повторить" → `StudyScreen` (flip cards and exercises) → round done → practising forgotten words.
**Method:** a review of the code and interactions in `StudyScreen.kt`, `HomeViewModel.rateCard / getDueCardsForDeck` and `NavGraph`.
**Status:** fixes are on branch `feat/design-system-ink-paper` (not committed). **Not yet compiled or tested on a device.**

---

## 1. Summary for the Product Owner

The review flow looks polished, but it had **two critical logic bugs** that broke its main promise of "review what's due today":

| # | Severity | Problem | User impact | Status |
|---|---|---|---|---|
| P1 | 🔴 Critical | The card queue was rebuilt after **every** answer. The rated card left the due list, the list shifted, and the index moved forward anyway. | **About half the cards in a session were silently skipped.** The progress bar lied. Exercise types reshuffled mid-session. | ✅ Fixed |
| P2 | 🔴 Critical | "Продолжить (N)" kept the old card index | The next round jumped straight back to the "done" screen, so the user could never review the remaining cards | ✅ Fixed |
| P3 | 🟠 High | The session-done callback ran during composition, on every recomposition | `SESSION_COMPLETE` analytics was inflated. The reminder and permission request were re-triggered. Achievements were checked repeatedly. | ✅ Fixed |
| P4 | 🟠 High | XP on the results screen = `cards × 10`, but the app actually awards +10 per correct and +4 per wrong answer | The XP shown didn't match the profile, which erodes trust | ✅ Fixed |
| P5 | 🟡 Medium | "Нечего повторять!" flashed while data was still loading | A false "nothing due" message, and the user might leave | ✅ Fixed (spinner) |
| P6 | 🟡 Medium | Practising forgotten words rates the card in FSRS **again** (a wrong answer counts as another lapse on the same day) | Hard cards are over-penalised, and stats and XP get inflated | ⏳ Needs a decision |
| P7 | 🟡 Medium | The "🧠 Brain needs rest, come back in 15 min" tip sits next to a primary "Continue" CTA | Mixed message: product intent vs. CTA hierarchy | ⏳ Needs a decision |
| P8 | ⚪ Low | No confirmation when leaving with ✕ mid-session | Progress is kept (answers are saved per card), so the risk is low | Backlog |

**Recommended KPI checks after release:** completion rate (`SESSION_COMPLETE / SESSION_START`), cards per session (it should roughly double, because of P1), and D1 retention. Note that `SESSION_COMPLETE` was overcounted before the fix (P3), so compare the funnel only from this release on.

**Decisions needed from the PO:**
1. P6: should practising forgotten words be **practice only** (no FSRS rating, maybe small XP), or count as a rating? *Recommendation: practice only.*
2. P7: after round 1, should "Finish" be the primary CTA and "Continue" secondary? *Recommendation: yes, if the 15-minute rest is the intended behaviour.*

---

## 2. Findings for the UX/UI Designer

### Flip card
| Issue | Before | After |
|---|---|---|
| Tap to flip | The hint said "tap", but a **double-tap** was required. A single tap did nothing, and a flipped card couldn't be flipped back by tapping. | A single tap flips the card both ways. TalkBack reads "Показать ответ / Показать слово". |
| Swipe | Swipe was disabled after flipping, which is exactly when the user knows the answer | Swipe works in both states |
| Hint copy | "← свайп или нажмите →" (direction meaning unclear) | "Нажми, чтобы перевернуть · свайп → помню, ← забыл" |
| Duplicate progress | The "3 / 20" chip on the card duplicates the segmented bar | ⏳ Suggest removing the chip, or keeping one source of truth |
| Streak 🔥 in the session top bar | Distraction in focus mode | ⏳ Suggest hiding it during the session and showing it on the results screen only |

### Practising forgotten words
- The progress bar used **danger red** for progress, which reads as "you are failing". ✅ Changed to success green.
- ⏳ The segment count is based on the original list size while wrong answers re-queue. Consider a "N left" counter.

### Results screen
- ✅ Russian plurals: "1 карточка / 2 карточки / 5 карточек", "1 слово", "21 день", plus the unit overlay.
- ✅ The XP value now matches what was actually awarded.
- ⏳ Visual hierarchy: four stat boxes plus the forgotten-words block plus two CTAs is heavy. Suggest one hero metric (accuracy) and secondary stats in a row.

### Accessibility
- ✅ The ✕ buttons now have content descriptions ("Завершить повторение / отработку").
- ⏳ Text is hard-coded at 11sp in several places (hints, labels, chips). Move it to the type scale (`labelSmall`, at least 12sp) so it scales with system font size.
- ⏳ Swipe feedback is colour-only (green/red). The ✓/✕ glyphs help, but check contrast in dark mode at low swipe opacity.
- ⏳ Rate buttons can be double-tapped in the same frame, which rates twice. Add a debounce or input lock while the card transitions.

---

## 3. How to try it (QA script)

1. Set up a deck with **≥ 25 due cards**, then open Home → Повторить.
2. **P1:** answer every card while counting them. Expect **exactly 20** cards in round 1, each shown once, with no exercise-type changes mid-card.
3. **P2:** on "Раунд завершён!", tap **Продолжить (N)**. Expect a new round that starts at card 1 of N, not an instant done screen.
4. **P4:** note the XP in your profile before and after. The difference should equal "+XP" on the results screen (±10 per double-XP popup).
5. **Flip:** a single tap flips and unflips. Swiping right on the answer side counts as "помню".
6. **P5:** cold-start the app and open the review immediately. You should see a spinner, never "Нечего повторять!" when cards are due.
7. **Plurals:** finish with 1, 2 and 5 forgotten words and check the button text.
8. **Analytics (debug):** `session_complete` is logged **once** per round.

---

## 4. Changed code
`composeApp/src/commonMain/kotlin/uz/nodirbek/flashcardsapp/ui/screen/StudyScreen.kt`
- The due list is snapshotted once per session (`dueSnapshot`, keyed on `deckId, sessionStart`), with a loading state.
- `key(sessionStart)` around `SrsSessionContent` resets the index and score on "Continue".
- `onDone` runs inside `LaunchedEffect(Unit)`.
- XP is computed as `correct×10 + wrong×4`.
- Single-tap flip, swipe in both states, new hint copy, content descriptions, the `pluralRu` helper, and green progress in forgotten-word practice.
