package uz.nodirbek.flashcardsapp.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily
import uz.nodirbek.flashcardsapp.ui.theme.Spacing
import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme

/** Visual state of an answer option / input in an exercise. */
enum class AnswerState { Idle, Selected, Correct, Wrong, Dimmed }

private data class AnswerStyle(val face: Color, val lip: Color, val border: Color, val content: Color)

@Composable
private fun answerStyle(state: AnswerState): AnswerStyle {
    val c = TetradTheme.colors
    val cs = MaterialTheme.colorScheme
    return when (state) {
        AnswerState.Idle -> AnswerStyle(c.neutral.base, c.neutral.lip, c.neutral.lip, cs.onSurface)
        AnswerState.Selected -> AnswerStyle(c.primary.container, c.primary.base, c.primary.base, c.primary.onContainer)
        AnswerState.Correct -> AnswerStyle(c.success.container, c.success.base, c.success.base, c.success.onContainer)
        AnswerState.Wrong -> AnswerStyle(c.danger.container, c.danger.base, c.danger.base, c.danger.onContainer)
        AnswerState.Dimmed -> AnswerStyle(c.neutral.base, c.neutral.lip, c.neutral.lip, cs.onSurface.copy(alpha = 0.4f))
    }
}

/** Tactile answer option: 3D tile that turns green ✓ / red ✗ after reveal. */
@Composable
fun AnswerOption(
    text: String,
    state: AnswerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val st = answerStyle(state)
    TactileSurface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
        color = st.face,
        lipColor = st.lip,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(2.dp, st.border),
        enabled = enabled,
        haptic = false,
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = st.content,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            when (state) {
                AnswerState.Correct -> Icon(Icons.Default.Check, "Верно", tint = st.border, modifier = Modifier.size(22.dp))
                AnswerState.Wrong -> Icon(Icons.Default.Close, "Неверно", tint = st.border, modifier = Modifier.size(22.dp))
                else -> {}
            }
        }
    }
}

/** Card showing the word/prompt of an exercise. */
@Composable
fun PromptCard(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 28.sp,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.extraLarge)
            .padding(horizontal = Spacing.lg, vertical = Spacing.xl),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

/** Small uppercase instruction above an exercise. */
@Composable
fun ExerciseHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/** Feedback banner after checking an answer. */
@Composable
fun FeedbackBanner(correct: Boolean, text: String, modifier: Modifier = Modifier) {
    val tone = if (correct) TetradTheme.colors.success else TetradTheme.colors.danger
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(tone.container)
            .border(2.dp, tone.base, MaterialTheme.shapes.large)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(if (correct) Icons.Default.Check else Icons.Default.Close, null, tint = tone.base, modifier = Modifier.size(22.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = tone.onContainer)
    }
}
