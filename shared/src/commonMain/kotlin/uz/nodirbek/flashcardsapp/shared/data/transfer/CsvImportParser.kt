package uz.nodirbek.flashcardsapp.shared.data.transfer

/**
 * Разбор текста «слово [разделитель] перевод» для импорта: файлы CSV/TSV/TXT и вставленный текст.
 * Чистая логика без UI — определяет разделитель и письменность сторон, объясняет пропущенные строки
 * и находит дубли.
 */
object CsvImportParser {

    const val MAX_LINES = 5000

    enum class Delimiter(val label: String) {
        AUTO("Авто"), TAB("Tab"), SEMICOLON(";"), COMMA(","), DASH("—");
    }

    enum class Script { LATIN, CYRILLIC, OTHER }

    enum class SkipReason { NO_SEPARATOR, EMPTY_SIDE }

    data class Row(val lineNumber: Int, val front: String, val back: String)

    data class SkippedLine(val lineNumber: Int, val raw: String, val reason: SkipReason)

    data class Result(
        val rows: List<Row>,
        val skipped: List<SkippedLine>,
        /** Разделитель, которым реально разобран текст (никогда не AUTO). */
        val delimiter: Delimiter,
        val frontScript: Script?,
        val backScript: Script?,
        /** Слишком много строк — ничего не разобрано. */
        val tooLarge: Boolean = false,
    ) {
        /** Похоже, что стороны перепутаны: слева кириллица, справа латиница (курс EN → RU/UZ). */
        val looksSwapped: Boolean
            get() = frontScript == Script.CYRILLIC && backScript == Script.LATIN
    }

    private val dashRegex = Regex("""\s+[-–—]\s+""")

    fun parse(text: String, delimiter: Delimiter = Delimiter.AUTO): Result {
        val lines = text.removePrefix("﻿").lines()
            .mapIndexed { i, l -> i + 1 to l.trim() }
            .filter { it.second.isNotEmpty() }

        val used = if (delimiter == Delimiter.AUTO) detectDelimiter(lines.map { it.second }) else delimiter

        if (lines.size > MAX_LINES) {
            return Result(emptyList(), emptyList(), used, null, null, tooLarge = true)
        }

        val rows = mutableListOf<Row>()
        val skipped = mutableListOf<SkippedLine>()
        for ((number, line) in lines) {
            val parts = split(line, used)
            if (parts.size < 2) {
                skipped += SkippedLine(number, line, SkipReason.NO_SEPARATOR)
                continue
            }
            val front = parts[0].trim()
            val back = parts.drop(1).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
            if (front.isEmpty() || back.isEmpty()) {
                skipped += SkippedLine(number, line, SkipReason.EMPTY_SIDE)
            } else {
                rows += Row(number, front, back)
            }
        }

        return Result(
            rows = rows,
            skipped = skipped,
            delimiter = used,
            frontScript = dominantScript(rows.map { it.front }),
            backScript = dominantScript(rows.map { it.back }),
        )
    }

    /** Разделитель, встречающийся в наибольшем числе строк; при равенстве — Tab > ; > — > ,. */
    fun detectDelimiter(lines: List<String>): Delimiter {
        val sample = lines.take(50)
        val candidates = listOf(Delimiter.TAB, Delimiter.SEMICOLON, Delimiter.DASH, Delimiter.COMMA)
        val best = candidates.maxByOrNull { d -> sample.count { split(it, d).size >= 2 } }
        val bestCount = best?.let { d -> sample.count { split(it, d).size >= 2 } } ?: 0
        return if (best == null || bestCount == 0) Delimiter.COMMA else best
    }

    fun split(line: String, delimiter: Delimiter): List<String> = when (delimiter) {
        Delimiter.TAB -> splitQuoted(line, '\t')
        Delimiter.SEMICOLON -> splitQuoted(line, ';')
        Delimiter.COMMA, Delimiter.AUTO -> splitQuoted(line, ',')
        Delimiter.DASH -> dashRegex.find(line)?.let {
            listOf(line.substring(0, it.range.first), line.substring(it.range.last + 1))
        } ?: listOf(line)
    }

    /** CSV-разбор с поддержкой полей в кавычках ("a, b") и экранирования "". */
    private fun splitQuoted(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' && inQuotes -> inQuotes = false
                c == '"' && sb.isBlank() -> { sb.clear(); inQuotes = true }
                c == sep && !inQuotes -> { out += sb.toString(); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out += sb.toString()
        return out
    }

    fun scriptOf(text: String): Script? {
        var latin = 0
        var cyr = 0
        var other = 0
        for (ch in text) {
            if (!ch.isLetter()) continue
            when (ch) {
                in 'a'..'z', in 'A'..'Z' -> latin++
                in 'Ѐ'..'ӿ' -> cyr++
                else -> if (ch.code < 0x250) latin++ else other++
            }
        }
        val max = maxOf(latin, cyr, other)
        return when {
            max == 0 -> null
            max == latin -> Script.LATIN
            max == cyr -> Script.CYRILLIC
            else -> Script.OTHER
        }
    }

    private fun dominantScript(values: List<String>): Script? =
        values.mapNotNull(::scriptOf).groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    fun normalize(front: String): String = front.trim().lowercase().replace(Regex("\\s+"), " ")

    /**
     * Номера строк-дублей: слово уже есть в колоде ([existingFronts]) или повторяется выше в этом же тексте.
     */
    fun findDuplicates(rows: List<Row>, existingFronts: Collection<String>): Set<Int> {
        val seen = existingFronts.map(::normalize).toMutableSet()
        val dupes = mutableSetOf<Int>()
        for (row in rows) {
            if (!seen.add(normalize(row.front))) dupes += row.lineNumber
        }
        return dupes
    }
}
