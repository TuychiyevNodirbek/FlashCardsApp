package uz.nodirbek.flashcardsapp.data.builtin

import androidx.compose.ui.text.intl.Locale
import org.jetbrains.compose.resources.ExperimentalResourceApi
import uz.nodirbek.flashcardsapp.composeapp.generated.resources.Res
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

/**
 * Встроенная колода, лежащая в ресурсах приложения (работает офлайн).
 * Файл — TSV с заголовком `en	ru	uz`; оборот карточки берётся из колонки выбранного языка.
 */
data class BuiltInDeck(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val resourcePath: String,
    val wordCount: Int,
    val colorHex: String
)

object BuiltInDecks {
    /** Сколько слов в одной теме (подстроке) курса; юниты внутри режутся автоматически. */
    private const val PART_SIZE = 50

    val all = listOf(
        BuiltInDeck(
            id = "essential_level1",
            emoji = "📗",
            title = "Essential Words · Level 1",
            description = "600 самых частых английских слов для начинающих (A1). Перевод на русский или узбекский.",
            resourcePath = "files/decks/essential_level1.tsv",
            wordCount = 600,
            colorHex = "#58CC02"
        )
    )

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(deck: BuiltInDeck, lang: TranslationLang): FdeckFile {
        val text = Res.readBytes(deck.resourcePath).decodeToString()
        return FdeckFile(deck = buildDeck(deck, text, lang))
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
