package uz.nodirbek.flashcardsapp.util

/** Узбекская буква-апостроф ʻ (U+02BB) в oʻ / gʻ. */
const val UZ_OKINA: Char = 'ʻ'

private val APOSTROPHE_VARIANTS = setOf('\'', '‘', '’', '`', '´', 'ʼ')

/**
 * Заменяет «неправильные» апострофы после o / g (O / G) на ʻ: `o'qish` → `oʻqish`, `G'ayrat` → `Gʻayrat`.
 * Длина строки не меняется (символ на символ), поэтому курсор в текстовом поле остаётся на месте.
 * Остальные апострофы (`ma'no`, `don't`) не трогаем.
 */
fun String.normalizeUzOkina(): String {
    if (isEmpty()) return this
    var changed = false
    val chars = toCharArray()
    for (i in 1 until chars.size) {
        if (chars[i] in APOSTROPHE_VARIANTS) {
            val prev = chars[i - 1]
            if (prev == 'o' || prev == 'O' || prev == 'g' || prev == 'G') {
                chars[i] = UZ_OKINA
                changed = true
            }
        }
    }
    return if (changed) chars.concatToString() else this
}
