package uz.nodirbek.flashcardsapp.ui.screen

import uz.nodirbek.flashcardsapp.ui.theme.FdPrimary
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.analytics.AnalyticsUserProps
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDecks
import uz.nodirbek.flashcardsapp.data.builtin.TranslationLang
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/** Чем закончился онбординг — App решает, куда вести пользователя дальше. */
sealed interface OnboardingResult {
    /** Курс добавлен — открываем его, чтобы сразу начать первый юнит. */
    data class CourseAdded(val courseId: String) : OnboardingResult
    /** «Не знаю свой уровень» — ведём на короткий тест. */
    data object TakePlacement : OnboardingResult
    /** Пропустил — обычный главный экран с выбором курса. */
    data object Skipped : OnboardingResult
}

private enum class Goal(val id: String, val emoji: String, val label: String) {
    EXAM("exam", "🎓", "IELTS, CEFR или сертификат"),
    STUDY("study", "📚", "Школа или университет"),
    WORK("work", "💼", "Работа"),
    TRAVEL("travel", "✈️", "Путешествия и переезд"),
    SELF("self", "✨", "Для себя")
}

/** Варианты самооценки → индекс уровня Essential (BuiltInDecks.levels). */
private data class LevelChoice(val title: String, val hint: String, val levelIndex: Int)

private val LEVEL_CHOICES = listOf(
    LevelChoice("Начинаю с нуля", "A1 · самые частые слова", 0),
    LevelChoice("Знаю основы", "A2 · повседневная лексика", 1),
    LevelChoice("Читаю простые тексты", "B1 · средний уровень", 2),
    LevelChoice("Свободно читаю", "B2 · для экзаменов", 3)
)

private val Blue = FdPrimary  // brand ink indigo (constant: same in both themes)

/**
 * Короткий онбординг: приветствие → цель → уровень. Цель — до первой карточки меньше чем за минуту.
 * Тест уровня — по желанию («Не знаю свой уровень»).
 */
@Composable
fun OnboardingScreen(
    deckTransferRepository: DeckTransferRepository,
    onGoalSelected: (String) -> Unit = {},
    onFinish: (OnboardingResult) -> Unit
) {
    var step by remember { mutableStateOf(0) }
    var goal by remember { mutableStateOf<Goal?>(null) }
    var lang by remember { mutableStateOf(TranslationLang.fromSystem()) }
    var isAdding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(step) {
        Analytics.log(AnalyticsEvents.ONBOARDING_STEP, "step_index" to step, "action" to "view")
    }

    fun skip() {
        Analytics.log(AnalyticsEvents.ONBOARDING_STEP, "step_index" to step, "action" to "skip")
        onFinish(OnboardingResult.Skipped)
    }

    fun startCourse(choice: LevelChoice) {
        if (isAdding) return
        scope.launch {
            isAdding = true
            error = null
            try {
                val deck = BuiltInDecks.levels[choice.levelIndex]
                val courseId = BuiltInDecks.import(deckTransferRepository, deck, lang, entryPoint = "onboarding")
                Analytics.log(
                    AnalyticsEvents.COURSE_SELECTED,
                    "course_id" to deck.id, "level" to deck.level, "source" to "onboarding"
                )
                onFinish(OnboardingResult.CourseAdded(courseId))
            } catch (e: Exception) {
                error = "Не удалось добавить курс. Попробуйте ещё раз."
            } finally {
                isAdding = false
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Blue)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Верх: прогресс + «Пропустить»
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    Box(
                        Modifier.height(6.dp).weight(1f).clip(CircleShape)
                            .background(if (i <= step) Color.White else Color.White.copy(alpha = 0.3f))
                    )
                }
            }
            Spacer(Modifier.width(16.dp))
            Text(
                "Пропустить",
                fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    enabled = !isAdding
                ) { skip() }
            )
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "onboarding"
        ) { current ->
            when (current) {
                0 -> WelcomeStep(onNext = { step = 1 })
                1 -> GoalStep(
                    selected = goal,
                    onSelect = { g ->
                        goal = g
                        Analytics.log(AnalyticsEvents.ONBOARDING_STEP, "step_index" to 1, "action" to "goal_${g.id}")
                        Analytics.setUserProperty(AnalyticsUserProps.LEARNING_GOAL, g.id)
                        onGoalSelected(g.id)
                        step = 2
                    }
                )
                else -> LevelStep(
                    lang = lang,
                    onLangChange = { lang = it },
                    isAdding = isAdding,
                    error = error,
                    onChoose = { startCourse(it) },
                    onDontKnow = {
                        Analytics.log(AnalyticsEvents.ONBOARDING_STEP, "step_index" to 2, "action" to "placement")
                        onFinish(OnboardingResult.TakePlacement)
                    }
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🃏", fontSize = 80.sp)
        Spacer(Modifier.height(28.dp))
        Text(
            "Английские слова\nза 10 минут в день",
            fontFamily = OutfitFamily, fontWeight = FontWeight.Black, fontSize = 28.sp,
            color = Color.White, textAlign = TextAlign.Center, lineHeight = 34.sp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Перевод на русский или узбекский. Умное повторение напомнит слово как раз перед тем, как вы его забудете.",
            fontFamily = OutfitFamily, fontSize = 16.sp, color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center, lineHeight = 24.sp
        )
        Spacer(Modifier.height(40.dp))
        WhiteButton("Начать", onClick = onNext)
    }
}

@Composable
private fun GoalStep(selected: Goal?, onSelect: (Goal) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        StepTitle("Зачем вам английский?", "Подберём слова под вашу цель")
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Goal.entries.forEach { g ->
                OptionRow(
                    emoji = g.emoji, title = g.label, hint = null,
                    selected = selected == g, enabled = true, onClick = { onSelect(g) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LevelStep(
    lang: TranslationLang,
    onLangChange: (TranslationLang) -> Unit,
    isAdding: Boolean,
    error: String?,
    onChoose: (LevelChoice) -> Unit,
    onDontKnow: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        StepTitle("Какой у вас уровень?", "Курс будет готов за секунду — уровень можно сменить позже")
        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslationLang.entries.forEach { option ->
                val sel = option == lang
                Box(
                    Modifier.clip(MaterialTheme.shapes.small)
                        .background(if (sel) Color.White else Color.White.copy(alpha = 0.15f))
                        .clickable(enabled = !isAdding) { onLangChange(option) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                ) {
                    Text(
                        "Перевод: ${option.label}",
                        fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        color = if (sel) Blue else Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LEVEL_CHOICES.forEach { c ->
                OptionRow(
                    emoji = null, title = c.title, hint = c.hint,
                    selected = false, enabled = !isAdding, onClick = { onChoose(c) }
                )
            }
            OptionRow(
                emoji = "🧭", title = "Не знаю свой уровень", hint = "Короткий тест · ~2 минуты",
                selected = false, enabled = !isAdding, onClick = onDontKnow
            )
        }

        if (isAdding) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
        }
        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Color(0xFFFFD6D6), fontSize = 13.sp, fontFamily = OutfitFamily)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StepTitle(title: String, subtitle: String) {
    Text(
        title, fontFamily = OutfitFamily, fontWeight = FontWeight.Black, fontSize = 26.sp,
        color = Color.White, lineHeight = 32.sp
    )
    Spacer(Modifier.height(8.dp))
    Text(
        subtitle, fontFamily = OutfitFamily, fontSize = 15.sp,
        color = Color.White.copy(alpha = 0.8f), lineHeight = 21.sp
    )
}

@Composable
private fun OptionRow(
    emoji: String?, title: String, hint: String?,
    selected: Boolean, enabled: Boolean, onClick: () -> Unit
) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
            .border(1.5.dp, Color.White.copy(alpha = if (selected) 1f else 0.25f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (emoji != null) {
            Text(emoji, fontSize = 22.sp)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = if (selected) Blue else Color.White
            )
            if (hint != null) {
                Text(
                    hint, fontFamily = OutfitFamily, fontSize = 13.sp,
                    color = if (selected) Blue.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.7f)
                )
            }
        }
        Text("›", fontSize = 22.sp, color = if (selected) Blue else Color.White.copy(alpha = 0.7f))
    }
}

@Composable
private fun WhiteButton(text: String, onClick: () -> Unit) {
    PressButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        color = Color.White,
        shadowColor = Color.White.copy(alpha = 0.35f),
        shape = MaterialTheme.shapes.large
    ) {
        Text(text, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Blue)
    }
}
