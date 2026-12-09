package uz.nodirbek.flashcardsapp.ui.designsystem

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily
import uz.nodirbek.flashcardsapp.ui.theme.Sizes
import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme
import uz.nodirbek.flashcardsapp.ui.theme.ToneColors

/**
 * Tactile 3D surface: a coloured "face" sitting on a darker "lip".
 * On press the face sinks onto the lip with a spring. The lip is drawn as a
 * separate layer below the face (not a border), so edges stay clean.
 *
 * Size the whole thing (face + lip) through [modifier]; the face takes the
 * full size minus [lip] at the bottom.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TactileSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color,
    lipColor: Color,
    shape: Shape = MaterialTheme.shapes.large,
    lip: Dp = Sizes.lip,
    border: BorderStroke? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    haptic: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateDpAsState(
        targetValue = if (pressed && enabled) lip else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "tactileSink",
    )
    val hapticFeedback = LocalHapticFeedback.current

    Box(modifier, propagateMinConstraints = true) {
        if (lip > 0.dp) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(top = lip)
                    .clip(shape)
                    .background(lipColor)
            )
        }
        Box(
            Modifier
                .padding(bottom = lip)
                .offset(y = sink)
                .clip(shape)
                .background(color)
                .then(if (border != null) Modifier.border(border, shape) else Modifier)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onLongClick = onLongClick,
                    onClick = {
                        if (haptic) hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onClick()
                    },
                ),
            contentAlignment = contentAlignment,
        ) { content() }
    }
}

/**
 * [Inverse] / [InverseOutline] are for buttons placed on a primary-coloured
 * background (result screens): light face with primary text, or outlined.
 */
enum class ButtonVariant { Primary, Accent, Secondary, Success, Danger, Xp, Tonal, Ghost, Inverse, InverseOutline }

enum class ButtonSize(val height: Dp, val fontSize: Int, val hPadding: Dp, val icon: Dp) {
    Large(Sizes.buttonLarge, 17, 24.dp, 22.dp),
    Medium(Sizes.buttonMedium, 15, 20.dp, 20.dp),
    Small(Sizes.buttonSmall, 14, 16.dp, 18.dp),
}

@Composable
private fun toneFor(variant: ButtonVariant): ToneColors {
    val c = TetradTheme.colors
    return when (variant) {
        ButtonVariant.Primary -> c.primary
        ButtonVariant.Accent -> c.accent
        ButtonVariant.Success -> c.success
        ButtonVariant.Danger -> c.danger
        ButtonVariant.Xp -> c.xp
        ButtonVariant.Secondary -> c.neutral
        ButtonVariant.Tonal -> c.primary.let { it.copy(base = it.container, onBase = it.onContainer) }
        ButtonVariant.Ghost -> c.primary.copy(base = Color.Transparent, onBase = MaterialTheme.colorScheme.primary)
        ButtonVariant.Inverse -> c.primary.copy(base = MaterialTheme.colorScheme.onPrimary, onBase = MaterialTheme.colorScheme.primary)
        ButtonVariant.InverseOutline -> c.primary.copy(
            base = Color.Transparent,
            onBase = MaterialTheme.colorScheme.onPrimary,
            lip = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f),
        )
    }
}

/**
 * Brand button of the Tetrad design system. Replaces PressButton / Button /
 * TextButton / clickable boxes in screens.
 */
@Composable
fun TetradButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Large,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val tone = if (enabled) toneFor(variant) else TetradTheme.colors.disabled
    val tactile = variant != ButtonVariant.Tonal && variant != ButtonVariant.Ghost && variant != ButtonVariant.InverseOutline
    val lip = if (tactile && enabled) Sizes.lip else 0.dp
    val border = when {
        (variant == ButtonVariant.Secondary || variant == ButtonVariant.InverseOutline) && enabled -> BorderStroke(2.dp, tone.lip)
        else -> null
    }
    TactileSurface(
        onClick = { if (!loading) onClick() },
        modifier = modifier.height(size.height + lip).defaultMinSize(minWidth = size.height * 2),
        color = tone.base,
        lipColor = tone.lip,
        lip = lip,
        border = border,
        enabled = enabled,
    ) {
        CompositionLocalProvider(LocalContentColor provides tone.onBase) {
            Row(
                Modifier.padding(PaddingValues(horizontal = size.hPadding)),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(size.icon), color = tone.onBase, strokeWidth = 2.5.dp)
                } else {
                    leadingIcon?.let { Icon(it, null, Modifier.size(size.icon)) }
                    Text(
                        text,
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = size.fontSize.sp,
                        letterSpacing = 0.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    trailingIcon?.let { Icon(it, null, Modifier.size(size.icon)) }
                }
            }
        }
    }
}

/** Round tactile icon button (48dp face). */
@Composable
fun TetradIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Secondary,
    enabled: Boolean = true,
) {
    val tone = if (enabled) toneFor(variant) else TetradTheme.colors.disabled
    TactileSurface(
        onClick = onClick,
        modifier = modifier.size(Sizes.minTouch, Sizes.minTouch + Sizes.lip),
        color = tone.base,
        lipColor = tone.lip,
        shape = CircleShape,
        border = if (variant == ButtonVariant.Secondary) BorderStroke(2.dp, tone.lip) else null,
        enabled = enabled,
    ) {
        Icon(icon, contentDescription, tint = tone.onBase, modifier = Modifier.size(Sizes.icon))
    }
}

/** Light fills (white / pale) need an outline to read on paper; used by the legacy PressButton bridge. */
internal fun Color.needsOutline(): Boolean = luminance() > 0.8f
