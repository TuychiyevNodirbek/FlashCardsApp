package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.data.quests.DailyQuests
import uz.nodirbek.flashcardsapp.data.quests.Quest
import uz.nodirbek.flashcardsapp.data.quests.QuestProgress
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/** «Задания на сегодня»: три цели с прогрессом и бонус XP за все три. */
@Composable
fun DailyQuestsCard(dailyQuests: DailyQuests, modifier: Modifier = Modifier) {
    val progress by dailyQuests.progress.collectAsState(initial = null)
    val p = progress ?: return
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Задания на сегодня", Modifier.weight(1f),
                fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                if (p.allDone) "🎉 +${QuestProgress.BONUS_XP} XP" else "Бонус +${QuestProgress.BONUS_XP} XP",
                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
        }
        p.quests.forEach { QuestRow(it) }
    }
}

@Composable
private fun QuestRow(q: Quest) {
    Spacer(Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (q.completed) "✅" else "⬜", fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                q.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (q.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { q.fraction },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "${minOf(q.done, q.goal)}/${q.goal}", fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
