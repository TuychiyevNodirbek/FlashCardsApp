package uz.nodirbek.flashcardsapp.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/**
 * iOS-подобный «резиновый» overscroll: на краю списка контент тянется за пальцем с нарастающим
 * сопротивлением и пружиной возвращается после отпускания. Быстрый fling в край даёт короткий отскок.
 * Заменяет стандартный Android-эффект (stretch / glow) во всём приложении через LocalOverscrollFactory.
 */
object BounceOverscrollFactory : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = BounceOverscrollEffect()
    override fun hashCode(): Int = 1
    override fun equals(other: Any?): Boolean = other === this
}

/** Предел растяжения в px: ближе к нему сопротивление почти бесконечное. */
private const val MAX_STRETCH_PX = 280f

/** Возврат после отпускания — без колебаний, как UIScrollView. */
private val ReturnSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 300f)

/** Отскок после fling — мягче, чтобы был виден «вылет». */
private val FlingBounceSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 200f)

private class BounceOverscrollEffect : OverscrollEffect {
    private var offsetX by mutableFloatStateOf(0f)
    private var offsetY by mutableFloatStateOf(0f)

    override val isInProgress: Boolean get() = offsetX != 0f || offsetY != 0f

    override val node: DelegatableNode = object : Modifier.Node(), LayoutModifierNode {
        override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
            val placeable = measurable.measure(constraints)
            return layout(placeable.width, placeable.height) {
                // Значения читаются в блоке слоя: смещение меняется без перераскладки.
                placeable.placeWithLayer(0, 0) {
                    translationX = offsetX
                    translationY = offsetY
                }
            }
        }
    }

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset
    ): Offset {
        // 1. Контент вытянут, палец идёт обратно — сначала сматываем растяжение.
        val relaxX = relax(offsetX, delta.x).also { offsetX += it }
        val relaxY = relax(offsetY, delta.y).also { offsetY += it }
        val rest = Offset(delta.x - relaxX, delta.y - relaxY)

        // 2. Остаток отдаём списку.
        val consumed = performScroll(rest)
        val leftover = rest - consumed

        // 3. Список упёрся в край — тянем «резинкой» (только от пальца; fling — в applyToFling).
        if (source == NestedScrollSource.UserInput) {
            if (leftover.x != 0f) offsetX = rubberBand(offsetX, leftover.x)
            if (leftover.y != 0f) offsetY = rubberBand(offsetY, leftover.y)
            return delta
        }
        return Offset(relaxX, relaxY) + consumed
    }

    override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) {
        if (isInProgress) {
            // Отпустили в растянутом состоянии — пружиной на место, fling не продолжаем.
            coroutineScope {
                launch { animate(offsetX, 0f, velocity.x, ReturnSpring) { v, _ -> offsetX = v } }
                launch { animate(offsetY, 0f, velocity.y, ReturnSpring) { v, _ -> offsetY = v } }
            }
            return
        }
        val left = performFling(velocity)
        // Fling дошёл до края с остатком скорости — отскок «наружу и обратно».
        coroutineScope {
            if (abs(left.x) > 1f) launch {
                animate(0f, 0f, capped(left.x), FlingBounceSpring) { v, _ -> offsetX = v }
            }
            if (abs(left.y) > 1f) launch {
                animate(0f, 0f, capped(left.y), FlingBounceSpring) { v, _ -> offsetY = v }
            }
        }
    }

    /** Часть [delta], которая уменьшает текущее растяжение (движение только к нулю). */
    private fun relax(current: Float, delta: Float): Float {
        if (current == 0f || delta == 0f || sign(delta) == sign(current)) return 0f
        return if (abs(delta) >= abs(current)) -current else delta
    }

    /** Резинка: чем сильнее вытянуто, тем меньше сдвиг за тот же ход пальца. */
    private fun rubberBand(current: Float, delta: Float): Float {
        val resistance = (1f - abs(current) / MAX_STRETCH_PX).coerceIn(0.05f, 1f) * 0.55f
        return (current + delta * resistance).coerceIn(-MAX_STRETCH_PX, MAX_STRETCH_PX)
    }

    /** Ограничение скорости отскока: от очень быстрого fling контент не улетает на полэкрана. */
    private fun capped(v: Float): Float = v.coerceIn(-5000f, 5000f) * 0.3f
}
