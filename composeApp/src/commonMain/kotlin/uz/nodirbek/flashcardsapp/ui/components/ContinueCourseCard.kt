package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.shared.data.repository.NextUnit
import uz.nodirbek.flashcardsapp.shared.data.repository.UnitRepository
import uz.nodirbek.flashcardsapp.ui.state.DeckWithStats
import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/**
 * «Продолжить» на главном: одним нажатием открывает текущий юнит курса.
 * Курс — последний, в котором запускали юнит; если такого нет — первая колода со словами.
 * Ничего не показывает, если курс пройден целиком или колод нет.
 */
@Composable
fun ContinueCourseCard(
    courses: List<DeckWithStats>,
    lastCourseId: String?,
    unitRepository: UnitRepository,
    onOpenUnit: (deckId: String, unitIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val course = courses.firstOrNull { it.deck.id == lastCourseId }
        ?: courses.firstOrNull { it.totalCards > 0 || it.children.any { c -> c.totalCards > 0 } }
        ?: return
    val started = course.deck.id == lastCourseId

    // Ключи: курс и число слов — пересчитываем, когда пользователь возвращается
    // на главный после юнита или меняет колоду.
    val totalCards = course.totalCards + course.children.sumOf { it.totalCards }
    val next by produceState<NextUnit?>(initialValue = null, course.deck.id, totalCards, lastCourseId) {
        value = unitRepository.currentUnit(course.deck.id)
    }
    val target = next ?: return

    val where = buildString {
        if (target.sectionName != null) append("${target.sectionName} · ")
        append("Юнит ${target.unitIndex + 1}")
    }
    val shape = MaterialTheme.shapes.large
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary)
            .border(0.dp, Color.Transparent, shape)
            .clickable { onOpenUnit(target.deckId, target.unitIndex) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (started) "Продолжить" else "Начать курс",
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${course.deck.name} · $where",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .size(44.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.onPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Открыть юнит", tint = TetradTheme.colors.primary.lip)
        }
    }
}
