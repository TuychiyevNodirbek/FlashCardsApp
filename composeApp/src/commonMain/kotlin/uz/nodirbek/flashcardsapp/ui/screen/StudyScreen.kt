package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import uz.nodirbek.flashcardsapp.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.shape.CircleShape
import uz.nodirbek.flashcardsapp.ui.designsystem.ButtonSize
import uz.nodirbek.flashcardsapp.ui.designsystem.ButtonVariant
import uz.nodirbek.flashcardsapp.ui.designsystem.TetradButton
import uz.nodirbek.flashcardsapp.ui.designsystem.TetradIconButton
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.shared.model.Achievement
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.tts.rememberTtsManager
import uz.nodirbek.flashcardsapp.ui.components.HtmlText
import uz.nodirbek.flashcardsapp.ui.components.rememberNotificationPermissionState
import uz.nodirbek.flashcardsapp.ui.components.rememberReminderScheduler
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardMultiChoice
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardWrite
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardScramble
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardListen

// ── Exercise type per card in SRS session ────────────────────────────────────

enum class ExerciseType { FLIP_CARD, MULTI_CHOICE, WRITE, SCRAMBLE, LISTEN }

private data class StudyItem(val card: Card, val exerciseType: ExerciseType)

private fun determineExerciseType(
    card: Card,
    allCards: List<Card>,
    history: List<ExerciseType>,
    forceExercise: Boolean = false
): ExerciseType {
    if (!forceExercise && card.reps <= 1) return ExerciseType.FLIP_CARD
    val candidates = buildList {
        if (allCards.size >= 4) add(ExerciseType.MULTI_CHOICE)
        add(ExerciseType.WRITE)
        val wordLen = card.front.filter { it != ' ' && it != '-' }.length
        if (wordLen >= 3) add(ExerciseType.SCRAMBLE)
        if (!forceExercise) add(ExerciseType.LISTEN)
    }
    if (candidates.isEmpty()) return if (forceExercise) ExerciseType.WRITE else ExerciseType.FLIP_CARD
    val last3 = history.takeLast(3)
    val filtered = if (last3.size >= 3 && last3.all { it == last3.first() }) {
        candidates.filter { it != last3.first() }.ifEmpty { candidates }
    } else candidates
    return filtered.random()
}

private fun buildStudyQueue(cards: List<Card>): List<StudyItem> {
    val history = mutableListOf<ExerciseType>()
    return cards.map { card ->
        val type = determineExerciseType(card, cards, history)
        history.add(type)
        StudyItem(card, type)
    }
}

private fun splitIntoUnits(total: Int): List<Int> {
    val target = when {
        total <= 20 -> 5
        total <= 50 -> 7
        else -> 10
    }
    val unitCount = maxOf(1, kotlin.math.ceil(total.toDouble() / target).toInt())
    val base = total / unitCount
    val remainder = total % unitCount
    return List(unitCount) { i -> if (i < remainder) base + 1 else base }
}

// ── Screen entry point ────────────────────────────────────────────────────────

private const val SESSION_SIZE = 20  // max cards per session (neuroscience optimum: 15-25)

@Composable
fun StudyScreen(
    viewModel: HomeViewModel,
    deckId: String = "default",
    onBackClick: () -> Unit,
    onSessionDone: (count: Int, accuracy: Float, xp: Int) -> Unit = { _, _, _ -> }
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val uiState by viewModel.uiState.collectAsState()
    val ttsManager = rememberTtsManager()
    val notificationPermission = rememberNotificationPermissionState()
    val reminderScheduler = rememberReminderScheduler()
    val reminderScope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { ttsManager.shutdown() } }

    // Overlay state
    var showDoubleXp by remember { mutableStateOf(false) }
    var currentAchievement by remember { mutableStateOf<Achievement?>(null) }

    LaunchedEffect(Unit) {
        launch {
            viewModel.doubleXpEvent.collect {
                showDoubleXp = true
                delay(1600)
                showDoubleXp = false
            }
        }
        launch {
            viewModel.achievementEvent.collect { achievement ->
                currentAchievement = achievement
                delay(3000)
                currentAchievement = null
            }
        }
    }

    // sessionStart drives session restarts when user taps "Continue"
    var sessionStart by remember { mutableIntStateOf(0) }
    // null = main session, non-null = forgotten words practice phase
    var forgottenForPractice by remember { mutableStateOf<List<Card>?>(null) }

    // Snapshot the due list ONCE per session. Keying on uiState.cards rebuilt the queue after
    // every rating (the rated card leaves the due list), which shifted indices and skipped cards.
    var dueSnapshot by remember(deckId, sessionStart) { mutableStateOf<List<Card>?>(null) }
    LaunchedEffect(deckId, sessionStart, uiState.isLoading) {
        if (!uiState.isLoading && dueSnapshot == null) dueSnapshot = viewModel.getDueCardsForDeck(deckId)
    }
    val allDueCards = dueSnapshot.orEmpty()
    val sessionCards = remember(dueSnapshot) { allDueCards.take(SESSION_SIZE) }
    val remainingAfterSession = (allDueCards.size - SESSION_SIZE).coerceAtLeast(0)

    // ── Аналитика сессии: start / abandoned (complete логирует ViewModel) ──
    var sessionActive by remember { mutableStateOf(false) }
    var answeredInSession by remember { mutableIntStateOf(0) }
    var sessionStartedAtMs by remember { mutableStateOf(0L) }
    val hasCards = sessionCards.isNotEmpty()
    LaunchedEffect(sessionStart, hasCards) {
        if (hasCards && !sessionActive) {
            sessionActive = true
            answeredInSession = 0
            sessionStartedAtMs = Clock.System.now().toEpochMilliseconds()
            Analytics.log(
                AnalyticsEvents.SESSION_START,
                "mode" to "review",
                "due_count" to allDueCards.size,
                "session_size" to sessionCards.size
            )
        }
    }
    val active by rememberUpdatedState(sessionActive)
    val answered by rememberUpdatedState(answeredInSession)
    val startedAt by rememberUpdatedState(sessionStartedAtMs)
    DisposableEffect(Unit) {
        onDispose {
            if (active) {
                Analytics.log(
                    AnalyticsEvents.SESSION_ABANDONED,
                    "mode" to "review",
                    "cards_answered" to answered,
                    "elapsed_sec" to ((Clock.System.now().toEpochMilliseconds() - startedAt) / 1000).toInt()
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (forgottenForPractice != null) {
            ForgottenPracticeSession(
                forgottenCards = forgottenForPractice!!,
                allDeckCards = uiState.cards.filter { it.deckId == deckId },
                streak = uiState.streak,
                isDarkTheme = isDarkTheme,
                onRateCardRaw = { cardId, q -> viewModel.rateCard(cardId, q) },
                onDone = onBackClick
            )
        } else if (dueSnapshot == null) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (sessionCards.isEmpty()) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎉", fontSize = 48.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Нечего повторять!", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(Spacing.xs))
                    Text("Все карточки изучены на сегодня", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(Spacing.xl))
                    TetradButton("Назад", onBackClick, Modifier.width(200.dp), size = ButtonSize.Medium)
                }
            }
        } else {
            val studyQueue = remember(sessionCards) {
                mutableStateListOf(*buildStudyQueue(sessionCards).toTypedArray())
            }
            // key(sessionStart): "Continue" must reset index/score, otherwise the new round
            // started at the old index and jumped straight to the done screen.
            key(sessionStart) {
            SrsSessionContent(
                studyQueue = studyQueue,
                streak = uiState.streak,
                remainingDue = remainingAfterSession,
                onRateCardRaw = { cardId, quality ->
                    answeredInSession++
                    viewModel.rateCard(cardId, quality)
                },
                onBack = onBackClick,
                onDone = { count, accuracy, xp ->
                    sessionActive = false
                    viewModel.onSessionCompleted(count, accuracy)
                    // Разрешение на уведомления просим после первой успешной сессии, а не на старте.
                    reminderScope.launch {
                        val hour = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
                        viewModel.enableReminderAfterFirstSession(hour)?.let { time ->
                            reminderScheduler.scheduleReminder(time)
                            if (!notificationPermission.granted) notificationPermission.request()
                        }
                    }
                    onSessionDone(count, accuracy, xp)
                },
                onContinue = { sessionStart++ },
                onPracticeForgotten = { forgotten -> forgottenForPractice = forgotten },
                isDarkTheme = isDarkTheme,
                onSpeak = { text -> ttsManager.speak(text, uiState.ttsLang, uiState.ttsSpeed) }
            )
            }
        }

        // ── Double XP overlay ─────────────────────────────────────────────
        AnimatedVisibility(
            visible = showDoubleXp,
            enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 2 },
            exit = fadeOut(tween(400)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(TetradTheme.colors.xp.base)
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚡", fontSize = 36.sp)
                    Text(
                        "×2 XP!",
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        color = TetradTheme.colors.xp.onBase
                    )
                    Text(
                        "Удача! Двойные очки",
                        fontFamily = OutfitFamily,
                        fontSize = 12.sp,
                        color = TetradTheme.colors.xp.onBase.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // ── Achievement unlock banner ─────────────────────────────────────
        AnimatedVisibility(
            visible = currentAchievement != null,
            enter = slideInVertically(tween(350)) { it } + fadeIn(tween(350)),
            exit = slideOutVertically(tween(350)) { it } + fadeOut(tween(350)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
        ) {
            currentAchievement?.let { ach ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.large)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(ach.emoji, fontSize = 32.sp)
                        Column {
                            Text(
                                "Достижение разблокировано!",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                ach.title,
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                ach.description,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Session content ───────────────────────────────────────────────────────────

@Composable
private fun SrsSessionContent(
    studyQueue: androidx.compose.runtime.snapshots.SnapshotStateList<StudyItem>,
    streak: Int,
    remainingDue: Int = 0,
    onRateCardRaw: (String, Int) -> Unit,
    onBack: () -> Unit,
    onDone: (Int, Float, Int) -> Unit,
    onContinue: () -> Unit = {},
    onPracticeForgotten: ((List<Card>) -> Unit)? = null,
    isDarkTheme: Boolean = LocalIsDarkTheme.current,
    onSpeak: (String) -> Unit = {}
) {
    val onRateCard = rememberHapticRate(onRateCardRaw)
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    val forgottenCards = remember { mutableStateListOf<Card>() }
    val allCards = remember(studyQueue.size) { studyQueue.map { it.card } }

    // ── Unit splitting ────────────────────────────────────────────────────────
    val unitSizes = remember(studyQueue.size) { splitIntoUnits(studyQueue.size) }
    val unitStartIndices = remember(unitSizes) {
        var acc = 0; unitSizes.map { size -> acc.also { acc += size } }
    }
    val totalUnits = unitSizes.size
    val currentUnit = remember(currentIndex) {
        unitStartIndices.indexOfLast { it <= currentIndex }.coerceAtLeast(0)
    }
    val unitStart = unitStartIndices.getOrElse(currentUnit) { 0 }
    val unitSize = unitSizes.getOrElse(currentUnit) { studyQueue.size }
    val indexInUnit = currentIndex - unitStart

    var showUnitDone by remember { mutableStateOf(false) }
    var completedUnit by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentUnit) {
        if (currentUnit > 0 && currentIndex < studyQueue.size) {
            completedUnit = currentUnit - 1
            showUnitDone = true
            delay(1800)
            showUnitDone = false
        }
    }

    val rotation = remember { Animatable(0f) }
    LaunchedEffect(isFlipped) { rotation.animateTo(if (isFlipped) 180f else 0f, tween(durationMillis = 380)) }

    val offsetX = remember { Animatable(0f) }
    var screenWidth by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()

    if (currentIndex >= studyQueue.size) {
        val total = studyQueue.size
        val accuracy = if (total > 0) correctCount.toFloat() / total else 0f
        // Mirrors HomeViewModel.rateCard: +10 correct, +4 wrong (double-XP bonus shown separately)
        val xp = correctCount * 10 + (total - correctCount) * 4
        // Fire once — calling it during composition re-logged analytics / re-scheduled reminders on every recomposition
        LaunchedEffect(Unit) { onDone(total, accuracy, xp) }
        ReviewDoneInline(
            reviewed = total,
            accuracy = accuracy,
            xp = xp,
            streak = streak,
            remainingDue = remainingDue,
            forgottenCards = forgottenCards.toList(),
            onBack = onBack,
            onContinue = onContinue,
            onPracticeForgotten = if (forgottenCards.isNotEmpty()) onPracticeForgotten else null,
            isDarkTheme = isDarkTheme
        )
        return
    }

    val studyItem = studyQueue[currentIndex]
    val card = studyItem.card
    val isFlipCard = studyItem.exerciseType == ExerciseType.FLIP_CARD

    // Callback when an exercise (non-flip) reports result
    val onExerciseResult: (Boolean) -> Unit = { isCorrect ->
        onRateCard(card.id, if (isCorrect) 2 else 0)
        if (isCorrect) correctCount++ else forgottenCards.add(card)
        currentIndex++
    }

    // Replace current LISTEN task with a non-audio fallback (Duolingo "can't listen" feature)
    val onCantListen = {
        val fallback = if (allCards.size >= 4) ExerciseType.MULTI_CHOICE else ExerciseType.WRITE
        studyQueue[currentIndex] = studyQueue[currentIndex].copy(exerciseType = fallback)
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // ── Top bar ──────────────────────────────────────────────────────
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .height(54.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Close, "Завершить повторение", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
                    ) {
                        repeat(unitSize) { idx ->
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            idx < indexInUnit -> MaterialTheme.colorScheme.primary
                                            idx == indexInUnit -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    )
                            )
                        }
                    }
                    if (totalUnits > 1) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "${currentUnit + 1}/$totalUnits",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(TetradTheme.colors.accent.container)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            "🔥 $streak",
                            style = MaterialTheme.typography.labelLarge,
                            color = TetradTheme.colors.accent.onContainer
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            }
        }

        // ── Content area ─────────────────────────────────────────────────
        if (isFlipCard) {
            // ── Flip card ─────────────────────────────────────────────────
            // UX: 1) recall → tap to flip (swipe is locked on the front so nobody rates without looking)
            //     2) on the answer side: swipe or buttons. The card itself shows a labelled stamp + coloured
            //        rim, the matching button grows, a haptic tick fires when the threshold is crossed.
            val haptic = LocalHapticFeedback.current
            var isRating by remember(card.id) { mutableStateOf(false) }
            val threshold = if (screenWidth > 0f) screenWidth * 0.3f else Float.MAX_VALUE
            val progress = (offsetX.value / threshold).coerceIn(-1f, 1f)
            val knowP = progress.coerceAtLeast(0f)
            val forgotP = (-progress).coerceAtLeast(0f)
            val dragAmount = kotlin.math.abs(progress)
            val successColor = TetradTheme.colors.success.base
            val dangerColor = TetradTheme.colors.danger.base

            val zone = when { progress >= 1f -> 1; progress <= -1f -> -1; else -> 0 }
            LaunchedEffect(zone) { if (zone != 0) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }

            // Single rating path for swipe AND buttons; isRating blocks double taps / double swipes.
            val rate: (Boolean) -> Unit = { known ->
                if (!isRating) {
                    isRating = true
                    val captured = card
                    scope.launch {
                        val target = (if (known) 1.6f else -1.6f) * screenWidth.coerceAtLeast(1f)
                        offsetX.animateTo(target, tween(230))
                        if (known) correctCount++ else forgottenCards.add(captured)
                        onRateCard(captured.id, if (known) 2 else 0)
                        rotation.snapTo(0f)   // next card appears front-side, without a reverse flip
                        isFlipped = false
                        currentIndex++
                        offsetX.snapTo(0f)
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .onSizeChanged { screenWidth = it.width.toFloat() }
            ) {
                // Stack behind: cards move forward as the top card leaves
                for (peek in 2 downTo 1) {
                    val peekIndex = currentIndex + peek
                    if (peekIndex < studyQueue.size) {
                        val depth = peek - dragAmount
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val s = 1f - depth * 0.05f
                                    scaleX = s; scaleY = s
                                    translationY = depth * 14.dp.toPx()
                                }
                                .clip(MaterialTheme.shapes.extraLarge)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraLarge)
                        )
                    }
                }

                // Top card: drag layer (translate + tilt) → flip layer (rotationY)
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = offsetX.value
                            rotationZ = offsetX.value / screenWidth.coerceAtLeast(1f) * 12f
                            transformOrigin = TransformOrigin(0.5f, 1.3f)  // swings like a card held at the bottom
                        }
                        .pointerInput(card.id, isFlipped) {
                            if (!isFlipped) return@pointerInput
                            val tracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = { tracker.resetTracking() },
                                onHorizontalDrag = { change, dx ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    scope.launch { offsetX.snapTo(offsetX.value + dx) }
                                },
                                onDragEnd = {
                                    val v = tracker.calculateVelocity().x
                                    when {
                                        offsetX.value > threshold || (v > 2000f && offsetX.value > 0f) -> rate(true)
                                        offsetX.value < -threshold || (v < -2000f && offsetX.value < 0f) -> rate(false)
                                        else -> scope.launch { offsetX.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 420f)) }
                                    }
                                },
                                onDragCancel = { scope.launch { offsetX.animateTo(0f, spring()) } }
                            )
                        }
                        .clickable(enabled = !isRating, onClickLabel = if (isFlipped) "Показать слово" else "Показать ответ") {
                            isFlipped = !isFlipped
                        }
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationY = rotation.value
                                cameraDistance = 12f * density
                            }
                    ) {
                        if (rotation.value <= 90f) {
                            // Front face
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraLarge),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    HtmlText(
                                        card.front,
                                        fontFamily = OutfitFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 32.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(Spacing.md))
                                    TetradIconButton(
                                        icon = Icons.Default.PlayArrow,
                                        contentDescription = "Озвучить",
                                        onClick = { onSpeak(card.front) },
                                        variant = ButtonVariant.Primary
                                    )
                                }
                                Text(
                                    "Вспомни перевод и нажми на карточку",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                                )
                            }
                        } else {
                            // Back face (counter-rotated so text isn't mirrored)
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                                    .clip(MaterialTheme.shapes.extraLarge)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                    Text(
                                        card.front,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(Spacing.sm))
                                    HtmlText(
                                        card.back,
                                        fontFamily = OutfitFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 30.sp,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Text(
                                    "← не знаю  ·  свайп  ·  знаю →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
                                )
                            }
                        }
                    }

                    // Coloured rim grows with the drag
                    if (dragAmount > 0.01f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .border(
                                    width = (2f + 3f * dragAmount).dp,
                                    color = (if (progress > 0f) successColor else dangerColor).copy(alpha = dragAmount),
                                    shape = MaterialTheme.shapes.extraLarge
                                )
                        )
                    }
                    SwipeStamp(
                        text = "ЗНАЮ", icon = Icons.Default.Check, color = successColor, progress = knowP, tilt = -10f,
                        modifier = Modifier.align(Alignment.TopStart).padding(20.dp)
                    )
                    SwipeStamp(
                        text = "НЕ ЗНАЮ", icon = Icons.Default.Close, color = dangerColor, progress = forgotP, tilt = 10f,
                        modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
                    )
                }
            }

            // ── Bottom: reveal → rate. The button matching the swipe direction grows. ──
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    "${currentIndex + 1} из ${studyQueue.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = Spacing.sm)
                )
                if (!isFlipped) {
                    TetradButton(
                        text = "Показать ответ",
                        onClick = { isFlipped = true },
                        modifier = Modifier.fillMaxWidth(),
                        variant = ButtonVariant.Secondary
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        TetradButton(
                            text = "Не знаю",
                            onClick = { rate(false) },
                            modifier = Modifier.weight(1f).graphicsLayer {
                                val s = 1f + 0.07f * forgotP; scaleX = s; scaleY = s
                                alpha = 1f - 0.5f * knowP
                            },
                            variant = ButtonVariant.Danger,
                            leadingIcon = Icons.Default.Close,
                            enabled = !isRating
                        )
                        TetradButton(
                            text = "Знаю",
                            onClick = { rate(true) },
                            modifier = Modifier.weight(1f).graphicsLayer {
                                val s = 1f + 0.07f * knowP; scaleX = s; scaleY = s
                                alpha = 1f - 0.5f * forgotP
                            },
                            variant = ButtonVariant.Success,
                            leadingIcon = Icons.Default.Check,
                            enabled = !isRating
                        )
                    }
                }
            }
        } else {
            // ── Exercise (advanced level) ─────────────────────────────────
            key(card.id, studyItem.exerciseType) {
                when (studyItem.exerciseType) {
                    ExerciseType.MULTI_CHOICE -> SingleCardMultiChoice(
                        card = card,
                        allCards = allCards,
                        modifier = Modifier.weight(1f),
                        onResult = onExerciseResult
                    )
                    ExerciseType.WRITE -> SingleCardWrite(
                        card = card,
                        modifier = Modifier.weight(1f),
                        onResult = onExerciseResult
                    )
                    ExerciseType.SCRAMBLE -> SingleCardScramble(
                        card = card,
                        modifier = Modifier.weight(1f),
                        onResult = onExerciseResult
                    )
                    ExerciseType.LISTEN -> SingleCardListen(
                        card = card,
                        allCards = allCards,
                        modifier = Modifier.weight(1f),
                        onSpeak = onSpeak,
                        onResult = onExerciseResult,
                        onCantListen = onCantListen
                    )
                    ExerciseType.FLIP_CARD -> {}
                }
            }
        }
    }

    // ── Unit completion overlay ───────────────────────────────────────────
    AnimatedVisibility(
        visible = showUnitDone,
        enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 3 },
        exit = fadeOut(tween(350)),
        modifier = Modifier.align(Alignment.Center)
    ) {
        Box(
            Modifier
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 40.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎯", fontSize = 44.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Юнит ${completedUnit + 1} завершён!",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    unitSizes.getOrElse(completedUnit) { 0 }.let { n -> "$n ${pluralRu(n, "карточка", "карточки", "карточек")}" },
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                    fontFamily = OutfitFamily
                )
            }
        }
    }

    } // end outer Box
}

@Composable
private fun ReviewDoneInline(
    reviewed: Int, accuracy: Float, xp: Int, streak: Int,
    remainingDue: Int = 0,
    forgottenCards: List<Card> = emptyList(),
    onBack: () -> Unit,
    onContinue: () -> Unit = {},
    onPracticeForgotten: ((List<Card>) -> Unit)? = null,
    isDarkTheme: Boolean = LocalIsDarkTheme.current
) {
    val onP = MaterialTheme.colorScheme.onPrimary
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        contentPadding = PaddingValues(vertical = 28.dp)
    ) {
        item {
            Text(if (remainingDue > 0) "✅" else "🎉", fontSize = 52.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                if (remainingDue > 0) "Раунд завершён!" else "Сессия завершена!",
                fontFamily = OutfitFamily, fontWeight = FontWeight.Black, fontSize = 26.sp, color = onP
            )
            if (remainingDue > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Осталось ещё $remainingDue ${pluralRu(remainingDue, "карточка", "карточки", "карточек")}",
                    fontSize = 13.sp, color = onP.copy(alpha = 0.75f), fontFamily = OutfitFamily
                )
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DoneStatBox("$reviewed", pluralRu(reviewed, "Карточка", "Карточки", "Карточек"), Modifier.weight(1f))
                DoneStatBox("${(accuracy * 100).toInt()}%", "Точность", Modifier.weight(1f))
                DoneStatBox("+$xp", "XP", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            DoneStatBox("$streak ${pluralRu(streak, "день", "дня", "дней")}", "Серия 🔥", Modifier.fillMaxWidth())
        }

        // ── Forgotten words section ───────────────────────────────────────
        if (forgottenCards.isNotEmpty()) {
            item {
                Spacer(Modifier.height(20.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(onP.copy(alpha = 0.12f))
                        .border(2.dp, onP.copy(alpha = 0.3f), MaterialTheme.shapes.large)
                        .padding(14.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("😓", fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "Забытых слов: ${forgottenCards.size}",
                                    fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp, color = onP
                                )
                                Text(
                                    "Отработай их с упражнениями — так запомнишь",
                                    fontSize = 11.sp, color = onP.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        // Show up to 5 forgotten words as chips
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            forgottenCards.take(5).forEach { card ->
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(onP.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(card.front, fontSize = 11.sp, color = onP, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (forgottenCards.size > 5) {
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(onP.copy(alpha = 0.15f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("+${forgottenCards.size - 5}", fontSize = 11.sp, color = onP)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                TetradButton(
                    text = "💪 Отработать ${forgottenCards.size} ${pluralRu(forgottenCards.size, "слово", "слова", "слов")}",
                    onClick = { onPracticeForgotten?.invoke(forgottenCards) },
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Inverse
                )
            }
        }

        // ── Continue / Done buttons ───────────────────────────────────────
        item {
            Spacer(Modifier.height(16.dp))
            if (remainingDue > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(onP.copy(alpha = 0.12f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "🧠 Мозгу нужен отдых — лучше вернись через 15 мин",
                        fontSize = 12.sp, color = onP.copy(alpha = 0.85f),
                        fontFamily = OutfitFamily, textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(12.dp))
                TetradButton(
                    text = "Продолжить ($remainingDue)",
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Inverse
                )
                Spacer(Modifier.height(Spacing.sm))
                TetradButton(
                    text = "Закончить",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.InverseOutline,
                    size = ButtonSize.Medium
                )
            } else {
                TetradButton(
                    text = "Готово",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    variant = ButtonVariant.Inverse
                )
            }
        }
    }
}

// ── Forgotten Words Practice Session ─────────────────────────────────────────

@Composable
private fun ForgottenPracticeSession(
    forgottenCards: List<Card>,
    allDeckCards: List<Card>,
    streak: Int,
    isDarkTheme: Boolean,
    onRateCardRaw: (String, Int) -> Unit,
    onDone: () -> Unit
) {
    val onRateCard = rememberHapticRate(onRateCardRaw)
    val exerciseHistory = remember { mutableStateListOf<ExerciseType>() }
    val practiceQueue = remember {
        val queue = mutableStateListOf<StudyItem>()
        forgottenCards.forEach { card ->
            val type = determineExerciseType(card, allDeckCards, exerciseHistory, forceExercise = true)
            exerciseHistory.add(type)
            queue.add(StudyItem(card, type))
        }
        queue
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }

    if (currentIndex >= practiceQueue.size) {
        // Practice done
        val onP = MaterialTheme.colorScheme.onPrimary
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("💪", fontSize = 52.sp)
            Spacer(Modifier.height(16.dp))
            Text("Отработка завершена!", fontFamily = OutfitFamily, fontWeight = FontWeight.Black, fontSize = 24.sp, color = onP)
            Spacer(Modifier.height(8.dp))
            Text(
                "$correctCount из ${practiceQueue.size} верно",
                fontSize = 14.sp, color = onP.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(Spacing.xxl))
            TetradButton("Готово", onDone, Modifier.width(220.dp), variant = ButtonVariant.Inverse)
        }
        return
    }

    val studyItem = practiceQueue[currentIndex]
    val card = studyItem.card

    val onResult: (Boolean) -> Unit = { isCorrect ->
        onRateCard(card.id, if (isCorrect) 2 else 0)
        if (isCorrect) {
            correctCount++
            currentIndex++
        } else {
            // Re-queue within practice — must get it right
            val hist = practiceQueue.map { it.exerciseType }
            val newType = determineExerciseType(card, allDeckCards, hist, forceExercise = true)
            practiceQueue.removeAt(currentIndex)
            practiceQueue.add(StudyItem(card, newType))
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(54.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDone) {
                        Icon(Icons.Default.Close, "Завершить отработку", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        "💪 Отработка ошибок",
                        fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(TetradTheme.colors.accent.container)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("🔥 $streak", style = MaterialTheme.typography.labelLarge,
                            color = TetradTheme.colors.accent.onContainer)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                // Progress bar
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)
                ) {
                    val originalSize = forgottenCards.size
                    repeat(originalSize) { idx ->
                        Box(
                            Modifier.weight(1f).height(10.dp).clip(CircleShape)
                                .background(
                                    when {
                                        // progress = success, not danger: red read as "you're failing"
                                        idx < correctCount -> TetradTheme.colors.success.base
                                        idx == correctCount -> TetradTheme.colors.success.base.copy(alpha = 0.35f)
                                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
            }
        }

        // Exercise
        key(card.id, studyItem.exerciseType) {
            when (studyItem.exerciseType) {
                ExerciseType.MULTI_CHOICE -> SingleCardMultiChoice(
                    card = card, allCards = allDeckCards, modifier = Modifier.weight(1f), onResult = onResult
                )
                ExerciseType.WRITE -> SingleCardWrite(
                    card = card, modifier = Modifier.weight(1f), onResult = onResult
                )
                ExerciseType.SCRAMBLE -> SingleCardScramble(
                    card = card, modifier = Modifier.weight(1f), onResult = onResult
                )
                ExerciseType.FLIP_CARD -> {}
                ExerciseType.LISTEN -> {}  // never generated in forceExercise mode
            }
        }
    }
}

@Composable
private fun DoneStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    val onP = MaterialTheme.colorScheme.onPrimary
    Box(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(onP.copy(alpha = 0.15f))
            .border(1.5.dp, onP.copy(alpha = 0.3f), MaterialTheme.shapes.medium)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = onP)
            Text(label, fontSize = 11.sp, color = onP.copy(alpha = 0.75f))
        }
    }
}


/** Wraps a rate callback with haptic feedback: confirm on correct (q > 0), reject on wrong. */
@Composable
private fun rememberHapticRate(rate: (String, Int) -> Unit): (String, Int) -> Unit {
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(rate)
    return remember(haptic) {
        { id, q ->
            haptic.performHapticFeedback(if (q > 0) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
            current(id, q)
        }
    }
}

/** Russian plural forms: 1 карточка / 2 карточки / 5 карточек. */
private fun pluralRu(n: Int, one: String, few: String, many: String): String {
    val mod100 = n % 100
    if (mod100 in 11..14) return many
    return when (n % 10) { 1 -> one; 2, 3, 4 -> few; else -> many }
}

/** Labelled stamp on the card while swiping: says what the gesture means, not just its colour. */
@Composable
private fun SwipeStamp(
    text: String,
    icon: ImageVector,
    color: Color,
    progress: Float,
    tilt: Float,
    modifier: Modifier = Modifier
) {
    if (progress <= 0.02f) return
    Row(
        modifier
            .graphicsLayer {
                alpha = progress
                val s = 0.85f + 0.15f * progress
                scaleX = s; scaleY = s
                rotationZ = tilt
            }
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(3.dp, color, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, fontFamily = OutfitFamily, fontWeight = FontWeight.Black, fontSize = 18.sp, color = color)
    }
}
