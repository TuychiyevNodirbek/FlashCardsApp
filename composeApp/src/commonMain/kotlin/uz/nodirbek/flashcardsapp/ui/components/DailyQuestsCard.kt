package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.data.quests.DailyQuests
import uz.nodirbek.flashcardsapp.data.quests.Quest
import uz.nodirbek.flashcardsapp.data.quests.QuestProgress
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/**
 * «Задания на сегодня» одной строкой: ✅⬜⬜ и счёт 1/3.
 * По нажатию раскрывается список заданий с прогрессом.
 */
@Composable
fun DailyQuestsCard(dailyQuests: DailyQuests, modifier: Modifier = Modifier) {
    val progress by dailyQuests.progress.collectAsState(initial = null)
    val p = progress ?: return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val doneCount = p.quests.count { it.completed }
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable { expanded = !expanded }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Задания", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Text(p.quests.joinToString("") { if (it.completed) "✅" else "⬜" }, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            Text("$doneCount/${p.quests.size}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                if (p.allDone) "🎉 +${QuestProgress.BONUS_XP} XP" else "+${QuestProgress.BONUS_XP} XP",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
            Icon(
                Icons.Default.KeyboardArrowDown, contentDescription = if (expanded) "Свернуть" else "Подробнее",
                modifier = Modifier.size(20.dp).rotate(if (expanded) 180f else 0f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(expanded) {
            Column { p.quests.forEach { QuestRow(it) } }
        }
    }
}

@Composable
private fun QuestRow(q: Quest) {
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (q.completed) "✅" else "⬜", fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(q.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { q.fraction },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(MaterialTheme.shapes.extraSmall),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {}
            )
        }
        Spacer(Modifier.width(10.dp))
        Text("${minOf(q.done, q.goal)}/${q.goal}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
