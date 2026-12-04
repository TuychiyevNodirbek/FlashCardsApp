package uz.nodirbek.flashcardsapp.data.builtin

import androidx.compose.ui.text.intl.Locale
import org.jetbrains.compose.resources.ExperimentalResourceApi
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.composeapp.generated.resources.Res
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckCard
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckDeck
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckFile
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckSubRow

/** Язык перевода на обороте карточки встроенной колоды. */
enum class TranslationLang(val code: String, val label: String, val partLabel: String) {
    RU("ru", "Русский", "Часть"),
    UZ("uz", "O'zbekcha", "Qism");

    companion object {
        /** По языку системы: узбекский → UZ, всё остальное → RU. */
        fun fromSystem(): TranslationLang =
            if (Locale.current.language.lowercase() == "uz") UZ else RU
    }
}

/** Полка библиотеки, на которой стоит встроенная колода. */
enum class Shelf(val title: String, val subtitle: String) {
    LEVELS("Курсы по уровням", "Большие курсы от A1 до C1 с переводом на русский или узбекский"),
    EXAM("Для экзаменов", "Лексика, которая чаще всего встречается на экзаменах"),
    TOPIC("По темам", "Короткие наборы: начните с того, что нужно сейчас"),
    GRAMMAR("Грамматика", "Слова, которые учат списком")
}

/**
 * Встроенная колода, лежащая в ресурсах приложения (работает офлайн).
 * Файл — TSV с заголовком `en	ru	uz`; оборот карточки берётся из колонки выбранного языка.
 */
data class BuiltInDeck(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val level: String,
    /** Понятное название уровня для новичков, например «Начинающий». */
    val levelName: String,
    val resourcePath: String,
    val wordCount: Int,
    val colorHex: String,
    val shelf: Shelf = Shelf.LEVELS
)

object BuiltInDecks {
    /** Сколько слов в одной теме (подстроке) курса; юниты внутри режутся автоматически. */
    private const val PART_SIZE = 50

    val all = listOf(
        BuiltInDeck(
            id = "essential_level1",
            emoji = "📗",
            title = "Essential Words · Level 1",
            description = "Самые частые слова для начинающих. Перевод на русский или узбекский.",
            level = "A1",
            levelName = "Начинающий",
            resourcePath = "files/decks/essential_level1.tsv",
            wordCount = 600,
            colorHex = "#58CC02"
        ),
        BuiltInDeck(
            id = "essential_level2",
            emoji = "📘",
            title = "Essential Words · Level 2",
            description = "Повседневная лексика — быт, работа, путешествия. Перевод на русский или узбекский.",
            level = "A2",
            levelName = "Элементарный",
            resourcePath = "files/decks/essential_level2.tsv",
            wordCount = 657,
            colorHex = "#1CB0F6"
        ),
        BuiltInDeck(
            id = "essential_level3",
            emoji = "📙",
            title = "Essential Words · Level 3",
            description = "Расширяем словарь — эмоции, общество, абстрактные понятия. Перевод на русский или узбекский.",
            level = "A2+",
            levelName = "Ниже среднего",
            resourcePath = "files/decks/essential_level3.tsv",
            wordCount = 645,
            colorHex = "#CE82FF"
        ),
        BuiltInDeck(
            id = "essential_level4",
            emoji = "📕",
            title = "Essential Words · Level 4",
            description = "Лексика среднего уровня для чтения и экзаменов. Перевод на русский или узбекский.",
            level = "B1",
            levelName = "Средний",
            resourcePath = "files/decks/essential_level4.tsv",
            wordCount = 554,
            colorHex = "#FF9600"
        ),
        BuiltInDeck(
            id = "essential_level5",
            emoji = "📓",
            title = "Essential Words · Level 5",
            description = "Продвинутая лексика — от B1 к B2. Перевод на русский или узбекский.",
            level = "B1+",
            levelName = "Выше среднего",
            resourcePath = "files/decks/essential_level5.tsv",
            wordCount = 566,
            colorHex = "#FF4B4B"
        ),
        BuiltInDeck(
            id = "essential_level6",
            emoji = "📔",
            title = "Essential Words · Level 6",
            description = "Академическая и формальная лексика для B2: тексты, экзамены, работа.",
            level = "B2",
            levelName = "Продвинутый",
            resourcePath = "files/decks/essential_level6.tsv",
            wordCount = 488,
            colorHex = "#2B70C9"
        ),
        BuiltInDeck(
            id = "essential_level7",
            emoji = "📒",
            title = "Essential Words · Level 7",
            description = "Книжная и выразительная лексика для C1: литература, публицистика, точная речь.",
            level = "C1",
            levelName = "Профессиональный",
            resourcePath = "files/decks/essential_level7.tsv",
            wordCount = 491,
            colorHex = "#7B3FE4"
        ),
        BuiltInDeck(
            id = "exam_ielts",
            emoji = "🎓",
            title = "IELTS: академическая лексика",
            description = "Слова для Writing и Reading: описание графиков, аргументы, связки.",
            level = "B2",
            levelName = "IELTS: академическая лексика",
            resourcePath = "files/decks/exam_ielts.tsv",
            wordCount = 45,
            colorHex = "#2B70C9",
            shelf = Shelf.EXAM
        ),
        BuiltInDeck(
            id = "topic_travel",
            emoji = "✈️",
            title = "Путешествия",
            description = "Аэропорт, гостиница, вокзал — всё для поездки.",
            level = "A2",
            levelName = "Путешествия",
            resourcePath = "files/decks/topic_travel.tsv",
            wordCount = 45,
            colorHex = "#1CB0F6",
            shelf = Shelf.TOPIC
        ),
        BuiltInDeck(
            id = "topic_food",
            emoji = "🍽️",
            title = "Еда и кафе",
            description = "Продукты, блюда, вкусы и заказ в кафе.",
            level = "A1",
            levelName = "Еда и кафе",
            resourcePath = "files/decks/topic_food.tsv",
            wordCount = 47,
            colorHex = "#58CC02",
            shelf = Shelf.TOPIC
        ),
        BuiltInDeck(
            id = "topic_it",
            emoji = "💻",
            title = "IT и технологии",
            description = "Компьютер, интернет и слова из работы разработчика.",
            level = "A2",
            levelName = "IT и технологии",
            resourcePath = "files/decks/topic_it.tsv",
            wordCount = 45,
            colorHex = "#7B3FE4",
            shelf = Shelf.TOPIC
        ),
        BuiltInDeck(
            id = "topic_business",
            emoji = "💼",
            title = "Бизнес и работа",
            description = "Офис, собеседование, продажи и переговоры.",
            level = "B1",
            levelName = "Бизнес и работа",
            resourcePath = "files/decks/topic_business.tsv",
            wordCount = 45,
            colorHex = "#FF9600",
            shelf = Shelf.TOPIC
        ),
        BuiltInDeck(
            id = "grammar_phrasal",
            emoji = "🧩",
            title = "Фразовые глаголы",
            description = "45 самых нужных фразовых глаголов: give up, find out, look after…",
            level = "B1",
            levelName = "Фразовые глаголы",
            resourcePath = "files/decks/grammar_phrasal.tsv",
            wordCount = 45,
            colorHex = "#CE82FF",
            shelf = Shelf.GRAMMAR
        ),
        BuiltInDeck(
            id = "grammar_irregular",
            emoji = "🔁",
            title = "Неправильные глаголы",
            description = "Три формы самых частых неправильных глаголов: go – went – gone.",
            level = "A2",
            levelName = "Неправильные глаголы",
            resourcePath = "files/decks/grammar_irregular.tsv",
            wordCount = 54,
            colorHex = "#FF4B4B",
            shelf = Shelf.GRAMMAR
        )
    )

    /** Только курсы по уровням A1–C1 (для теста на уровень и стартового экрана). */
    val levels: List<BuiltInDeck> get() = all.filter { it.shelf == Shelf.LEVELS }

    /** Несколько слов курса для предпросмотра: пары «английский → перевод». */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun preview(deck: BuiltInDeck, lang: TranslationLang, count: Int = 12): List<Pair<String, String>> {
        val text = Res.readBytes(deck.resourcePath).decodeToString()
        return buildDeck(deck, text, lang).subRows.first().cards.take(count).map { it.front to it.back }
    }

    /** Все слова курса парами «английский → перевод» (для теста на уровень). */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun words(deck: BuiltInDeck, lang: TranslationLang): List<Pair<String, String>> {
        val text = Res.readBytes(deck.resourcePath).decodeToString()
        return buildDeck(deck, text, lang).subRows.flatMap { it.cards }.map { it.front to it.back }
    }

    /** Строки TSV без заголовка: [английский, русский, узбекский] — для поиска по словам. */
    @OptIn(ExperimentalResourceApi::class)
    suspend fun rows(deck: BuiltInDeck): List<List<String>> =
        Res.readBytes(deck.resourcePath).decodeToString()
            .lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }
            .drop(1).map { line -> line.split('\t').map { it.trim() } }.toList()

    /** Сколько частей получится в курсе. */
    fun partCount(deck: BuiltInDeck): Int = (deck.wordCount + PART_SIZE - 1) / PART_SIZE

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(deck: BuiltInDeck, lang: TranslationLang): FdeckFile {
        val text = Res.readBytes(deck.resourcePath).decodeToString()
        return FdeckFile(deck = buildDeck(deck, text, lang))
    }

    /**
     * Добавляет встроенную колоду в базу как новый курс.
     * @param entryPoint откуда пользователь добавил курс (для аналитики): browse, empty_state…
     * @return id созданного курса.
     */
    suspend fun import(
        repository: DeckTransferRepository,
        deck: BuiltInDeck,
        lang: TranslationLang,
        entryPoint: String
    ): String {
        val courseId = repository.importDeck(load(deck, lang))
        Analytics.log(
            AnalyticsEvents.DECK_IMPORTED,
            "source" to "builtin_${deck.id}_${lang.code}",
            "entry_point" to entryPoint,
            "cards" to deck.wordCount
        )
        return courseId
    }

    internal fun buildDeck(deck: BuiltInDeck, tsv: String, lang: TranslationLang): FdeckDeck {
        val lines = tsv.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        val header = lines.first().split('\t')
        val col = header.indexOf(lang.code)
        require(col > 0) { "Колонка '${lang.code}' не найдена в ${deck.resourcePath}" }

        val cards = lines.drop(1).mapNotNull { line ->
            val cells = line.split('\t')
            val front = cells.getOrNull(0)?.trim().orEmpty()
            val back = cells.getOrNull(col)?.trim().orEmpty()
            if (front.isEmpty() || back.isEmpty()) null else FdeckCard(front = front, back = back)
        }

        val parts = cards.chunked(PART_SIZE).mapIndexed { i, chunk ->
            FdeckSubRow(
                name = "${lang.partLabel} ${i + 1}",
                colorHex = deck.colorHex,
                sortOrder = i,
                cards = chunk
            )
        }
        return FdeckDeck(
            name = "${deck.title} (EN–${lang.code.uppercase()})",
            colorHex = deck.colorHex,
            subRows = parts
        )
    }
}
