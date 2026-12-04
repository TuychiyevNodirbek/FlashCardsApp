package uz.nodirbek.flashcardsapp.util

/**
 * Нормализация для поиска: регистр + все варианты узбекского апострофа
 * (oʻ, o‘, o’, o`, oʼ) приводятся к ASCII `'`. Так `so'z` находит `soʻz` и наоборот.
 */
fun String.searchNormalized(): String {
    val sb = StringBuilder(length)
    for (c in this) {
        sb.append(
            when (c) {
                '\u02BB', '\u02BC', '\u2018', '\u2019', '`', '\u00B4' -> '\''
                else -> c.lowercaseChar()
            }
        )
    }
    return sb.toString()
}

/** `contains` без учёта регистра и варианта апострофа. */
fun String.searchContains(query: String): Boolean = searchNormalized().contains(query.searchNormalized())
