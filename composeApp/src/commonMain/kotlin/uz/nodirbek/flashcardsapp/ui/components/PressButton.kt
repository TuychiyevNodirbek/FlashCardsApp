package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.nodirbek.flashcardsapp.ui.designsystem.TactileSurface
import uz.nodirbek.flashcardsapp.ui.designsystem.needsOutline

/**
 * Legacy 3D button kept for existing screens; now rendered by the design-system
 * [TactileSurface] (real bottom lip + spring press instead of an all-round border).
 * New code: use [uz.nodirbek.flashcardsapp.ui.designsystem.TetradButton].
 */
@Composable
fun PressButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color,
    shadowColor: Color,
    shape: Shape = RoundedCornerShape(16.dp),
    shadowDp: Dp = 4.dp,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    // Pale/white faces would vanish on paper: give them an outline in the lip colour.
    val outline = color.needsOutline()
    val lip = if (outline) shadowColor.copy(alpha = 1f) else shadowColor
    TactileSurface(
        onClick = onClick,
        modifier = modifier,
        color = color,
        lipColor = lip,
        shape = shape,
        lip = shadowDp,
        border = if (outline) BorderStroke(1.5.dp, lip) else null,
        enabled = enabled,
        onLongClick = onLongClick,
        content = content,
    )
}
