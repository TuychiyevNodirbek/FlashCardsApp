package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

/**
 * Paints the screen background as a notebook page: the theme background
 * colour plus a faint square grid. Colours come from MaterialTheme, so it
 * follows light/dark and Material You automatically.
 */
@Composable
fun Modifier.notebookBackground(): Modifier {
    val bg = MaterialTheme.colorScheme.background
    val line = MaterialTheme.colorScheme.outline.copy(
        alpha = if (LocalIsDarkTheme.current) 0.35f else 0.45f
    )
    return this.drawBehind {
        drawRect(bg)
        val step = 22.dp.toPx()
        val stroke = 1.dp.toPx()
        var x = step
        while (x < size.width) {
            drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
            y += step
        }
    }
}
