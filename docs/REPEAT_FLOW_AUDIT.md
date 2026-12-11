# Аудит фичи «Повторение» (SRS Review) — 2026-12-11

Проверен путь: точки входа (Home → `SrsReview(all)`, DeckPath → `ReviewNode`, Deck) →
`HomeViewModel.getDueCardsForDeck` → `StudyScreen` (снимок очереди, сессия 20 карт) →
`rateCard` → `FsrsAlgorithm.rate`, а также связь с юнит-уроками (`UnitFlowViewModel`).
Только статический разбор кода, на устройстве не проверялось.

## 🔴 Критично

### 1. В повторение попадают непройденные слова (подтверждено)
`HomeViewModel.kt:453-463` — очередь строится по `dueDate <= today`, а затем к ней
**добавляются новые карточки** (`due.filter { it.isNew() }.take(dailyNewLimit)`).
Все способы создания карт (AddWordBottomSheet, импорт CSV/.fdeck/Anki/OpenTDB, PasteList,
сброс прогресса) ставят `dueDate = today` и `lastReviewed = null`, т.е. любое добавленное,
но ещё не изученное в юните слово сразу «due».

Итог: слово, которое пользователь ни разу не видел в уроке, показывается в «Повторении»
как будто его уже учили.

### 2. Новые слова вытесняют настоящие повторения
`return newCards + reviewCards`, затем `StudyScreen.kt:170` берёт `take(SESSION_SIZE = 20)`.
`dailyNewLimit` по умолчанию = 20 (`PreferencesDataStore.kt:55`). Если в колодах ≥ 20
непройденных слов, **вся сессия повторения состоит из новых слов**, а реально просроченные
карточки не показываются вообще (и копятся дальше).

### 3. Счётчик на кнопке ≠ содержимое сессии
Бейджи считают только настоящие повторения: `isDueReview` (`lastReviewed != null`) —
`HomeViewModel.kt:77, 155`, `HomeUiState.todayReviewCount`, `ReviewNode` «Повторение · N слов».
А сессия (`getDueCardsForDeck`) и `getTotalDueCount` (`HomeViewModel.kt:479-484`, «осталось
после сессии») включают новые. Пример: бейдж «3 слова», в сессии 20 карт, «осталось 40».
Также `uiState.dueCards` (`HomeViewModel.kt:75`) включает новые.

## 🟠 Важно

### 4. «Забыл» обнуляет `reps`, а юниты считают `reps == 0` новым словом
`FsrsAlgorithm.kt:68` при grade=1 ставит `reps = 0`. В юнитах «новизна» определяется по `reps`:
- `UnitFlowViewModel.kt:70` — `knownIds = reps > 0` → забытое в повторении слово в уроке
  снова подаётся как незнакомое (с обучающей карточкой);
- `UnitFlowViewModel.kt:156` — по завершении юнита такие карты **повторно оцениваются**
  (второй rate за день, перезаписывает результат повторения).
По модели же `isNew()` = `lastReviewed == null`. Критерий «новое» в коде расходится в двух местах.

### 5. Режим «Все колоды»: пустые дистракторы в практике забытых слов
`StudyScreen.kt:211` — `allDeckCards = uiState.cards.filter { it.deckId == deckId }`.
При `deckId == "all"` (кнопка на Home) список пуст → упражнения с вариантами ответа
не получают дистракторов; для подколод тоже не учитываются потомки.

## 🟡 Мелкое
- `CardDao.getDueCards / getDueCardsByDeck` и `DeckDao.getDueCardCountForDeck` тоже не
  фильтруют `lastReviewed IS NULL` — сейчас, похоже, не используются в UI, но это ловушка.
- `getTotalDueCount` не фильтрует по `knownDeckIds` (в отличие от `getDueCardsForDeck`) —
  карточки из удалённых/осиротевших колод могут попадать в «осталось».

## Рекомендуемое исправление
1. В `getDueCardsForDeck` оставить только `isDueReview(today)` — новые слова изучаются
   исключительно через юниты. Если нужен «микс», добавлять новые **после** повторений
   и в пределах лимита сессии.
2. `getTotalDueCount` и `uiState.dueCards` перевести на `isDueReview` — счётчики совпадут.
3. В юнитах заменить `reps == 0 / reps > 0` на `lastReviewed == null` (`isNew()`).
4. В `ForgottenPracticeSession` передавать карты по `getCardsForDeck(deckId)`.
5. Добавить тест на `getDueCardsForDeck`: новая карта (dueDate=today, lastReviewed=null)
   не должна попадать в очередь.
