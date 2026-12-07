package uz.nodirbek.flashcardsapp.ui.screen.exercise

import uz.nodirbek.flashcardsapp.ui.theme.Spacing
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.background
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.tts.rememberTtsManager
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.components.ProgressAppBar
import uz.nodirbek.flashcardsapp.ui.theme.*

@Composable
fun AudioContent(
    cards: List<Card>,
    ttsLang: String = "en",
    ttsSpeed: Float = 1f,
    onBackClick: () -> Unit,
    onDone: (correct: Int, total: Int) -> Unit,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (cards.isEmpty()) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            Text("Нет карточек", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
        return
    }

    val tts = rememberTtsManager()
    DisposableEffect(Unit) { onDispose { tts.shutdown() } }

    val errorQueue = remember { ErrorQueue(cards) }
    var currentCard by remember { mutableStateOf(errorQueue.next()!!) }
    var selected by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var answeredCount by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    // Если true — на весь юнит вместо озвучки показывается слово текстом (упражнение на чтение)
    var audioDisabled by remember { mutableStateOf(false) }

    // Генерация 4 вариантов ответа для текущей карточки
    val options = remember(currentCard) {
        val distractors = cards.filter { it.id != currentCard.id }.map { it.back }.shuffled().take(3)
        (distractors + currentCard.back).shuffled()
    }

    // Автовоспроизведение при смене карточки
    LaunchedEffect(currentCard.id, audioDisabled) {
        if (!audioDisabled) tts.speak(currentCard.front, ttsLang, ttsSpeed)
    }

    fun advance() {
        val next = errorQueue.next()
        if (next == null) {
            onDone(correctCount, errorQueue.totalPrimary)
        } else {
            currentCard = next
            selected = null
            revealed = false
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) ProgressAppBar(
                title = "",
                progress = if (errorQueue.totalPrimary > 0) answeredCount.toFloat() / errorQueue.totalPrimary else 0f,
                onBackClick = onBackClick,
                currentIndex = answeredCount,
                total = errorQueue.totalPrimary
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                if (audioDisabled) "Прочитайте и выберите перевод" else "Прослушайте и выберите перевод",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(20.dp))

            if (audioDisabled) {
                // Слово текстом вместо озвучки
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        currentCard.front,
                        fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center
                    )
                }
            } else {
                // Кнопка воспроизведения
                TactileSurface(
                    onClick = { tts.speak(currentCard.front, ttsLang, ttsSpeed) },
                    modifier = Modifier.size(104.dp, 110.dp),
                    color = TetradTheme.colors.primary.base,
                    lipColor = TetradTheme.colors.primary.lip,
                    shape = MaterialTheme.shapes.extraLarge,
                    lip = 6.dp
                ) {
                    Icon(Icons.Default.PlayArrow, "Прослушать ещё раз", tint = TetradTheme.colors.primary.onBase, modifier = Modifier.size(56.dp))
                }
                Spacer(Modifier.height(Spacing.sm))
                TetradButton("Не могу слушать", { audioDisabled = true }, variant = ButtonVariant.Ghost, size = ButtonSize.Small)
            }

            Spacer(Modifier.height(28.dp))
            ExerciseHint("Выберите перевод")
            Spacer(Modifier.height(Spacing.sm))
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                options.forEach { option ->
                    val isSelected = selected == option
                    val isCorrect = option == currentCard.back
                    AnswerOption(
                        text = option,
                        state = when {
                            !revealed -> if (isSelected) AnswerState.Selected else AnswerState.Idle
                            isCorrect -> AnswerState.Correct
                            isSelected -> AnswerState.Wrong
                            else -> AnswerState.Dimmed
                        },
                        onClick = {
                            selected = option
                            revealed = true
                            val isRight = option == currentCard.back
                            if (errorQueue.isFirstAttempt(currentCard.id)) {
                                answeredCount++
                                if (isRight) correctCount++
                                if (!isRight) errorQueue.addError(currentCard)
                            }
                        },
                        enabled = !revealed
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            if (revealed) {
                val ok = selected == currentCard.back
                FeedbackBanner(ok, if (ok) "Отлично!" else "Правильно: ${currentCard.back}")
                Spacer(Modifier.height(Spacing.sm))
                TetradButton(
                    "Далее", { advance() }, Modifier.fillMaxWidth(),
                    variant = if (ok) ButtonVariant.Success else ButtonVariant.Danger,
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
