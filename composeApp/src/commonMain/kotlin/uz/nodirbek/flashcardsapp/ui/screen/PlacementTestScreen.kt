package uz.nodirbek.flashcardsapp.ui.screen

import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.analytics.AnalyticsUserProps
import kotlinx.datetime.Clock
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDecks
import uz.nodirbek.flashcardsapp.data.builtin.PlacementQuestion
import uz.nodirbek.flashcardsapp.data.builtin.PlacementTest
import uz.nodirbek.flashcardsapp.data.builtin.TranslationLang
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.ui.components.UnifiedAppBar
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

private fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()

private sealed interface Stage {
    data object Intro : Stage
    data object Loading : Stage
    data object Questions : Stage
    data class Result(val levelIndex: Int) : Stage
}

/**
 * Тест на уровень: ~2 минуты, слова от A1 до C1, 4 варианта перевода.
 * В конце — рекомендованный курс и кнопка, которая сразу его добавляет.
 */
@Composable
fun PlacementTestScreen(
    deckTransferRepository: DeckTransferRepository,
    entryPoint: String,
    onBack: () -> Unit,
    onCourseAdded: (courseId: String) -> Unit,
    onChooseOtherLevel: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf<Stage>(Stage.Intro) }
    var lang by remember { mutableStateOf(TranslationLang.fromSystem()) }
    var questions by remember { mutableStateOf<List<PlacementQuestion>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    val correctByLevel = remember { IntArray(BuiltInDecks.levels.size) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var startedAtMs by remember { mutableStateOf(0L) }

    fun finish() {
        val level = PlacementTest.recommend(correctByLevel)
        val levelName = BuiltInDecks.levels[level].level
        Analytics.log(
            AnalyticsEvents.PLACEMENT_COMPLETE,
            "level" to levelName,
            "answered" to index + 1,
            "correct" to correctByLevel.sum(),
            "duration_sec" to ((nowMs() - startedAtMs) / 1000).toInt(),
            "entry_point" to entryPoint
        )
        Analytics.setUserProperty(AnalyticsUserProps.CEFR_LEVEL, levelName)
        Analytics.setUserProperty(AnalyticsUserProps.TRANSLATION_LANG, lang.name)
        stage = Stage.Result(level)
    }

    // Ушёл с экрана посреди вопросов → placement_abandoned
    val currentStage by rememberUpdatedState(stage)
    val currentIndex by rememberUpdatedState(index)
    DisposableEffect(Unit) {
        onDispose {
            if (currentStage == Stage.Questions) {
                Analytics.log(
                    AnalyticsEvents.PLACEMENT_ABANDONED,
                    "question_index" to currentIndex,
                    "elapsed_sec" to ((nowMs() - startedAtMs) / 1000).toInt(),
                    "entry_point" to entryPoint
                )
            }
        }
    }

    fun answer(option: Int?) {
        if (picked != null) return
        val q = questions[index]
        picked = option ?: -1
        if (option == q.correct) correctByLevel[q.levelIndex]++
        scope.launch {
            delay(if (option == q.correct) 450 else 900)
            val levelDone = index + 1 == questions.size || questions[index + 1].levelIndex != q.levelIndex
            if (index + 1 == questions.size || (levelDone && PlacementTest.shouldStop(correctByLevel, q.levelIndex))) {
                finish()
            } else {
                index++
                picked = null
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { UnifiedAppBar(title = "Тест на уровень", showBackButton = true, onBackClick = onBack, showDivider = true) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = stage) {
                Stage.Intro -> IntroContent(
                    lang = lang,
                    onLang = { lang = it },
                    onStart = {
                        stage = Stage.Loading
                        Analytics.log(AnalyticsEvents.PLACEMENT_STARTED, "entry_point" to entryPoint)
                        scope.launch {
                            questions = PlacementTest.build(lang)
                            index = 0; picked = null; correctByLevel.fill(0)
                            startedAtMs = nowMs()
                            stage = Stage.Questions
                        }
                    }
                )
                Stage.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                Stage.Questions -> QuestionContent(
                    question = questions[index],
                    number = index + 1,
                    total = questions.size,
                    picked = picked,
                    onPick = { answer(it) },
                    onDontKnow = { answer(null) }
                )
                is Stage.Result -> ResultContent(
                    levelIndex = s.levelIndex,
                    lang = lang,
                    deckTransferRepository = deckTransferRepository,
                    entryPoint = entryPoint,
                    onCourseAdded = onCourseAdded,
                    onChooseOtherLevel = onChooseOtherLevel
                )
            }
        }
    }
}

@Composable
private fun IntroContent(lang: TranslationLang, onLang: (TranslationLang) -> Unit, onStart: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text("🎯", fontSize = 56.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "Узнайте свой уровень", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Около 2 минут. Выберите перевод слова — слова становятся сложнее от A1 до C1. Не знаете — смело жмите «Не знаю».",
            fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Text("Язык перевода / Tarjima tili", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslationLang.entries.forEach {
                FilterChip(selected = lang == it, onClick = { onLang(it) }, label = { Text("EN → ${it.label}") })
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.medium) {
            Text("Начать тест", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun QuestionContent(
    question: PlacementQuestion,
    number: Int,
    total: Int,
    picked: Int?,
    onPick: (Int) -> Unit,
    onDontKnow: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        LinearProgressIndicator(
            progress = { (number - 1).toFloat() / total },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(MaterialTheme.shapes.extraSmall),
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Вопрос $number из $total · ${BuiltInDecks.levels[question.levelIndex].level}",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.weight(0.6f))
        Text(
            question.word, Modifier.fillMaxWidth(), fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.weight(0.6f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEachIndexed { i, option ->
                val shape = MaterialTheme.shapes.medium
                val (bg, border) = when {
                    picked == null -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.outlineVariant
                    i == question.correct -> TetradTheme.colors.success.container to TetradTheme.colors.success.base
                    i == picked -> TetradTheme.colors.danger.container to TetradTheme.colors.danger.base
                    else -> MaterialTheme.colorScheme.surface to MaterialTheme.colorScheme.outlineVariant
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(bg)
                        .border(2.dp, border, shape)
                        .clickable(enabled = picked == null) { onPick(i) }
                        .padding(horizontal = 16.dp, vertical = 15.dp)
                ) {
                    Text(
                        option, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        color = if (picked != null && (i == question.correct || i == picked)) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onDontKnow, enabled = picked == null, modifier = Modifier.fillMaxWidth()) {
            Text("Не знаю", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun ResultContent(
    levelIndex: Int,
    lang: TranslationLang,
    deckTransferRepository: DeckTransferRepository,
    entryPoint: String,
    onCourseAdded: (String) -> Unit,
    onChooseOtherLevel: () -> Unit
) {
    val deck = BuiltInDecks.levels[levelIndex]
    val scope = rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Вам подходит", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.size(96.dp).clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(deck.level, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, color = MaterialTheme.colorScheme.onPrimary)
        }
        Spacer(Modifier.height(12.dp))
        Text(deck.levelName, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(
            "${deck.description}\n${deck.wordCount} слов · EN → ${lang.label}",
            fontSize = 14.sp, lineHeight = 20.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                scope.launch {
                    adding = true; error = null
                    try {
                        onCourseAdded(BuiltInDecks.import(deckTransferRepository, deck, lang, entryPoint = "placement_$entryPoint"))
                    } catch (e: Exception) {
                        error = "Не удалось добавить курс. Попробуйте ещё раз."
                    } finally {
                        adding = false
                    }
                }
            },
            enabled = !adding,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            if (adding) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text("Начать курс ${deck.level}", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onChooseOtherLevel, enabled = !adding) { Text("Выбрать другой уровень") }
    }
}
