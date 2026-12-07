package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/**
 * Компактная подсказка: иконка, текст, ссылка-действие и крестик.
 * Тихая по виду — не спорит с главной карточкой. [onDismiss] = null — без крестика.
 */
@Composable
fun TipCard(
    id: String,
    emoji: String,
    title: String,
    text: String,
    actionLabel: String,
    accent: Color,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    val action = {
        Analytics.log(AnalyticsEvents.TIP_CLICKED, "tip" to id)
        onAction()
    }
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = action)
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = if (onDismiss != null) 2.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1
            )
            Text(
                text, fontSize = 12.sp, lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
            )
            Text(
                "$actionLabel →", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                fontSize = 13.sp, color = accent, modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (onDismiss != null) {
            IconButton(onClick = {
                Analytics.log(AnalyticsEvents.TIP_DISMISSED, "tip" to id)
                onDismiss()
            }) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Скрыть подсказку",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
