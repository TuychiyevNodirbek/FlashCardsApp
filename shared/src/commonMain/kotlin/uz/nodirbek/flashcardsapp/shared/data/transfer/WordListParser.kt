package uz.nodirbek.flashcardsapp.shared.data.transfer

/**
 * Разбор «как попало» вставленного списка слов: пост из Telegram, заметка, таблица из Excel.
 * `1. abandon — tashlab ketmoq`, `vivid – yorqin`, `scarce\tкам`, `• acquire: egallamoq`, просто `adjacent`.
 *
 * Чистая функция без UI: результат показывается на экране «Проверьте», пользователь правит и подтверждает.
 */
enum class RowStatus { OK, NO_TRANSLATION, DUPLICATE }

data class ParsedRow(
    val front: String,
    val back: String?,
    val status: RowStatus
)

data class WordListParseResult(
    val rows: List<ParsedRow>,
    /** Найденный разделитель как его показывать пользователю (`—`, `Tab`, `:` …), null — разделителя нет. */
    val delimiter: String?,
    /** Похоже, что колонки перепутаны: слева кириллица, справа латиница. UI предлагает ⇄. */
    val looksSwapped: Boolean
) {
    val okCount: Int get() = rows.count { it.status == RowStatus.OK }
    val warnCount: Int get() = rows.size - okCount
}

/** Разделители по приоритету. Дефис — только с пробелами вокруг, иначе разрежется `well-known`. */
val WORD_LIST_DELIMITERS: List<String> = listOf("\t", "—", "–", " - ", ":", "=", ";", ",")

fun delimiterLabel(d: String): String = when (d) {
    "\t" -> "Tab"
    " - " -> "-"
    else -> d
}

fun parseWordList(
    text: String,
    existingFronts: Set<String> = emptySet(),
    forcedDelimiter: String? = null,
    swap: Boolean = false
): WordListParseResult {
    val lines = text.lines().map(::cleanLine).filter { line -> line.any { it.isLetter() } }
    if (lines.isEmpty()) return WordListParseResult(emptyList(), null, looksSwapped = false)

    val delimiter = forcedDelimiter ?: detectDelimiter(lines)

    val pairs = lines.mapNotNull { line ->
        val idx = delimiter?.let { line.indexOf(it) } ?: -1
        if (idx > 0) {
            val left = line.substring(0, idx).trim()
            val right = line.substring(idx + delimiter!!.length).trim()
            if (left.isEmpty()) null else left to right.ifEmpty { null }
        } else {
            // Строка без разделителя в списке, где он есть, с 4+ словами — скорее заголовок поста
            if (delimiter != null && line.trim().split(' ').size >= 4) null else line.trim() to null
        }
    }

    val looksSwapped = !swap && pairs.count { (f, b) -> b != null && f.hasCyrillic() && !b.hasCyrillic() } >
        pairs.count { it.second != null } / 2

    val seen = existingFronts.mapTo(HashSet()) { it.dedupKey() }
    val rows = pairs.map { (f0, b0) ->
        val (front, back) = if (swap && b0 != null) b0 to f0 else f0 to b0
        val key = front.dedupKey()
        val status = when {
            !seen.add(key) -> RowStatus.DUPLICATE
            back.isNullOrBlank() -> RowStatus.NO_TRANSLATION
            else -> RowStatus.OK
        }
        ParsedRow(front, back, status)
    }
    return WordListParseResult(rows, delimiter?.let(::delimiterLabel), looksSwapped)
}

/** Разделитель, который встречается хотя бы в половине строк; первый по приоритету. */
private fun detectDelimiter(lines: List<String>): String? {
    val threshold = (lines.size + 1) / 2
    return WORD_LIST_DELIMITERS.firstOrNull { d -> lines.count { it.indexOf(d) > 0 } >= threshold }
}

private val LEADING_MARKER = Regex("""^\s*(?:\d{1,3}\s*[.)]\s*|[•·▪►*\-]+\s*)""")
private val URL = Regex("""https?://\S+|www\.\S+""")
private val HASHTAG = Regex("""(?<!\w)#\w+""")
/** Эмодзи-цифры 1️⃣ 2️⃣: цифра + (FE0F) + U+20E3. */
private val KEYCAP = Regex("[0-9#*]️?⃣")

private fun cleanLine(raw: String): String {
    var s = URL.replace(raw, "")
    s = HASHTAG.replace(s, "")
    s = KEYCAP.replace(s, "")
    s = stripEmoji(s)
    s = LEADING_MARKER.replace(s, "")
    // Таб важен как разделитель — схлопываем только пробелы
    return s.replace(Regex(" {2,}"), " ").trim(' ', ' ')
}

private fun stripEmoji(s: String): String {
    val sb = StringBuilder(s.length)
    for (c in s) {
        val drop = c.isSurrogate() || c == '️' || c == '‍' ||
            c.category == CharCategory.OTHER_SYMBOL
        if (!drop) sb.append(c)
    }
    return sb.toString()
}

private fun String.hasCyrillic(): Boolean = any { it in 'Ѐ'..'ӿ' }

private fun String.dedupKey(): String = trim().lowercase()
