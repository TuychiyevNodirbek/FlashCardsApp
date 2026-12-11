package uz.nodirbek.flashcardsapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.shared.data.local.PreferencesDataStore
import uz.nodirbek.flashcardsapp.shared.data.repository.CardRepository
import uz.nodirbek.flashcardsapp.shared.data.repository.StatsRepository
import uz.nodirbek.flashcardsapp.shared.data.repository.UnitRepository
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.shared.model.isNew
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase

data class UnitFlowUiState(
    val isLoading: Boolean = true,
    val cards: List<Card> = emptyList(),
    val task: LessonEngine.Task? = null,
    /** Растёт с каждым заданием — ключ для анимации и сброса состояния упражнения. */
    val taskNumber: Int = 0,
    val progress: Float = 0f,
    /** Урок продолжен с сохранённого места. */
    val resumed: Boolean = false,
    val audioEnabled: Boolean = true,
    val correctAnswers: Int = 0,
    val totalAnswers: Int = 0,
    val finished: Boolean = false,
) {
    val card: Card? get() = task?.let { t -> cards.firstOrNull { it.id == t.cardId } }
}

/** Итог последнего пройденного юнита для экрана результата (сложные слова). */
object LastUnitSummary {
    var hardWords: List<Pair<String, String>> = emptyList()
}

class UnitFlowViewModel(
    private val unitRepository: UnitRepository,
    private val cardRepository: CardRepository,
    private val statsRepository: StatsRepository,
    private val rateCardUseCase: RateCardUseCase,
    private val preferences: PreferencesDataStore,
    private val deckId: String,
    private val unitIndex: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(UnitFlowUiState())
    val uiState: StateFlow<UnitFlowUiState> = _uiState.asStateFlow()

    private var engine: LessonEngine? = null
    private val startedAt = Clock.System.now().toEpochMilliseconds()

    init {
        viewModelScope.launch {
            val unit = unitRepository.getUnits(deckId).first().getOrNull(unitIndex)
            if (unit == null) {
                _uiState.update { it.copy(isLoading = false, finished = true) }
                return@launch
            }
            val pairs = unit.cards.map { it.id to it.front }
            val saved = preferences.getUnitSession(deckId, unitIndex)?.let { LessonEngine.decode(it, pairs) }
            engine = saved ?: LessonEngine.start(
                cards = pairs,
                knownIds = unit.cards.filterNot { it.isNew() }.map { it.id }.toSet(),
            )
            Analytics.log(
                AnalyticsEvents.UNIT_STARTED,
                "unit" to unitIndex, "resumed" to (saved != null), "cards" to unit.cards.size
            )
            _uiState.update { it.copy(isLoading = false, cards = unit.cards, resumed = saved != null) }
            advance()
        }
    }

    fun onIntroSeen() {
        val e = engine ?: return
        val t = _uiState.value.task ?: return
        e.onIntroSeen(t.cardId)
        advance()
    }

    fun onAnswer(correct: Boolean) {
        val e = engine ?: return
        val t = _uiState.value.task ?: return
        e.onAnswer(t.cardId, t.level, correct)
        advance()
    }

    /** «Не могу слушать сейчас»: аудио до конца урока заменяется сборкой слова. */
    fun onCantListen() {
        val e = engine ?: return
        e.disableAudio()
        Analytics.log(AnalyticsEvents.UNIT_CANT_LISTEN, "unit" to unitIndex)
        // Текущее аудио-задание заменяется — берём следующее задание для того же слова заново.
        advance()
    }

    /** Выход до конца урока: прогресс уже сохранён после каждого ответа. */
    fun onExit() {
        val e = engine ?: return
        Analytics.log(
            AnalyticsEvents.UNIT_EXITED,
            "unit" to unitIndex, "answers" to e.answerCount,
            "progress_pct" to (e.progress * 100).toInt(), "seconds" to elapsedSeconds()
        )
    }

    private fun elapsedSeconds() = ((Clock.System.now().toEpochMilliseconds() - startedAt) / 1000).toInt()

    private fun advance() {
        val e = engine ?: return
        if (e.isFinished) {
            finish(e)
            return
        }
        val next = e.next()
        _uiState.update {
            it.copy(
                task = next,
                taskNumber = it.taskNumber + 1,
                progress = e.progress,
                audioEnabled = e.audioEnabled,
                correctAnswers = e.correctAnswers,
                totalAnswers = e.totalAnswers,
            )
        }
        val encoded = e.encode()
        val pct = (e.progress * 100).toInt().coerceIn(1, 99)
        viewModelScope.launch {
            preferences.setUnitSession(deckId, unitIndex, encoded)
            // Процент прохождения — для значка «продолжить» на пути курса.
            unitRepository.saveProgress(deckId, unitIndex, completedSteps = pct, completed = false, accuracy = 0f)
        }
    }

    private fun finish(e: LessonEngine) {
        val state = _uiState.value
        _uiState.update { it.copy(task = null, progress = 1f) }
        viewModelScope.launch {
            val correct = e.correctAnswers
            val total = e.totalAnswers
            val accuracy = if (total == 0) 1f else correct.toFloat() / total
            unitRepository.saveProgress(
                deckId = deckId, unitIndex = unitIndex,
                completedSteps = 100, completed = true, accuracy = accuracy
            )
            val today = RateCardUseCase.getTodayDate()
            if (total > 0) statsRepository.recordReview(date = today, reviews = total, correct = correct)
            // Первое планирование повторений для новых слов — по тому, как слово далось в уроке.
            state.cards.filter { it.isNew() }.forEach { card ->
                cardRepository.updateCard(rateCardUseCase(card, quality = e.qualityFor(card.id), todayDate = today))
            }
            preferences.clearUnitSession(deckId, unitIndex)
            LastUnitSummary.hardWords = e.hardCardIds.mapNotNull { id ->
                state.cards.firstOrNull { it.id == id }?.let { it.front to it.back }
            }
            Analytics.log(
                AnalyticsEvents.UNIT_LESSON_COMPLETE,
                "unit" to unitIndex, "answers" to e.answerCount, "tasks" to total, "correct" to correct,
                "hard_words" to e.hardCardIds.size, "seconds" to elapsedSeconds()
            )
            _uiState.update { it.copy(correctAnswers = correct, totalAnswers = total, finished = true) }
        }
    }
}
