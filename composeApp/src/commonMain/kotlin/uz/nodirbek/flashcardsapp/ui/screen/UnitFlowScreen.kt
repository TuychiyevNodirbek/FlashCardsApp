package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import uz.nodirbek.flashcardsapp.shared.data.local.PreferencesDataStore
import uz.nodirbek.flashcardsapp.shared.data.repository.CardRepository
import uz.nodirbek.flashcardsapp.shared.data.repository.StatsRepository
import uz.nodirbek.flashcardsapp.shared.data.repository.UnitRepository
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase
import uz.nodirbek.flashcardsapp.tts.rememberTtsManager
import uz.nodirbek.flashcardsapp.ui.components.BackHandler
import uz.nodirbek.flashcardsapp.ui.components.HtmlText
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardListen
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardMultiChoice
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardScramble
import uz.nodirbek.flashcardsapp.ui.screen.exercise.SingleCardWrite
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.LessonEngine.Level
import uz.nodirbek.flashcardsapp.ui.viewmodel.UnitFlowViewModel

/**
 * Урок юнита: короткий, с чередованием слов и лестницей сложности (см. LessonEngine).
 * Прогресс сохраняется после каждого ответа — после выхода урок продолжается с того же места.
 */
@Composable
fun UnitFlowScreen(
    deckId: String,
    unitIndex: Int,
    unitRepository: UnitRepository,
    cardRepository: CardRepository,
    statsRepository: StatsRepository,
    rateCardUseCase: RateCardUseCase,
    preferencesDataStore: PreferencesDataStore,
    ttsLang: String = "en",
    ttsSpeed: Float = 1f,
    onBack: () -> Unit,
    onFinished: (correct: Int, total: Int) -> Unit
) {
    val vm: UnitFlowViewModel = viewModel(key = "unit_flow_${deckId}_$unitIndex") {
        UnitFlowViewModel(unitRepository, cardRepository, statsRepository, rateCardUseCase, preferencesDataStore, deckId, unitIndex)
    }
    val uiState by vm.uiState.collectAsState()
    val haptics = LocalHapticFeedback.current
    val tts = rememberTtsManager()
    val speak: (String) -> Unit = { text -> tts.speak(text, ttsLang, ttsSpeed) }

    var showExitDialog by remember { mutableStateOf(false) }
    fun exit() { vm.onExit(); onBack() }

    BackHandler { showExitDialog = true }

    LaunchedEffect(uiState.finished) {
        if (uiState.finished) onFinished(uiState.correctAnswers, uiState.totalAnswers)
    }

    var showResumed by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.resumed) {
        if (uiState.resumed) { showResumed = true; delay(2500); showResumed = false }
    }

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val progress by animateFloatAsState(uiState.progress, animationSpec = tween(400), label = "unit_progress")

    val onResult: (Boolean) -> Unit = { correct ->
        haptics.performHapticFeedback(if (correct) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
        vm.onAnswer(correct)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.statusBarsPadding()) {
                    Row(
                        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.Default.Close, "Выйти из урока", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)),
                            color = FdGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            drawStopIndicator = {}
                        )
                        Spacer(Modifier.width(16.dp))
                    }
                    AnimatedVisibility(showResumed, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            "Продолжаем с того места, где вы остановились",
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            textAlign = TextAlign.Center, fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            // Задание фиксируется в targetState, чтобы уходящий экран не подменялся новым заданием.
            targetState = uiState.task?.let { Triple(uiState.taskNumber, it, uiState.cards.firstOrNull { c -> c.id == it.cardId }) },
            contentKey = { it?.first },
            modifier = Modifier.fillMaxSize().padding(padding),
            transitionSpec = {
                (slideInHorizontally(tween(260)) { it / 3 } + fadeIn(tween(260)))
                    .togetherWith(slideOutHorizontally(tween(260)) { -it / 3 } + fadeOut(tween(180)))
            },
            label = "lesson_task"
        ) { target ->
            val (number, task, card) = target ?: return@AnimatedContent
            if (card == null) return@AnimatedContent
            Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                key(number) {
                    when (task.level) {
                        Level.INTRO -> IntroCard(card = card, onSpeak = speak, onContinue = vm::onIntroSeen)
                        Level.CHOICE -> SingleCardMultiChoice(
                            card = card, allCards = uiState.cards,
                            modifier = Modifier.weight(1f), onResult = onResult
                        )
                        Level.LISTEN -> SingleCardListen(
                            card = card, allCards = uiState.cards,
                            modifier = Modifier.weight(1f),
                            onSpeak = speak, onResult = onResult,
                            onCantListen = vm::onCantListen
                        )
                        Level.SCRAMBLE -> SingleCardScramble(card = card, modifier = Modifier.weight(1f), onResult = onResult)
                        Level.WRITE -> SingleCardWrite(card = card, modifier = Modifier.weight(1f), onResult = onResult)
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showExitDialog = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Сделать перерыв?",
                    fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Прогресс сохранён — в следующий раз продолжите с этого места.",
                    fontFamily = OutfitFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                PressButton(
                    onClick = { showExitDialog = false },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    color = MaterialTheme.colorScheme.primary, shadowColor = FdPrimaryDark,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Продолжить урок", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onPrimary)
                }
                PressButton(
                    onClick = { showExitDialog = false; exit() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shadowColor = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Выйти", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

/** Знакомство с новым словом: слово, перевод, произношение. */
@Composable
private fun ColumnScope.IntroCard(card: Card, onSpeak: (String) -> Unit, onContinue: () -> Unit) {
    LaunchedEffect(card.id) { onSpeak(card.front) }
    Text(
        "Новое слово",
        fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp,
        color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp)
    )
    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HtmlText(
                card.front, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            HtmlText(card.back, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            FilledTonalIconButton(onClick = { onSpeak(card.front) }, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Произнести")
            }
        }
    }
    PressButton(
        onClick = onContinue,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).navigationBarsPadding(),
        color = MaterialTheme.colorScheme.primary, shadowColor = FdPrimaryDark,
        shape = RoundedCornerShape(14.dp)
    ) {
        Text("Запомнил", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onPrimary)
    }
    Spacer(Modifier.height(8.dp))
}
