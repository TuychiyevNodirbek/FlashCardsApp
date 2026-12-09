package uz.nodirbek.flashcardsapp.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Плавающее нижнее меню: 64dp сама плашка + 16dp отступ сверху и снизу (см. [BottomNavBar]). */
private val BottomNavBarFootprint = 64.dp + 16.dp * 2

/**
 * Нижний отступ для прокручиваемого контента на экранах с плавающим нижним меню.
 * Меню + системная навигация + запас [extra], чтобы последний элемент можно было докрутить
 * выше меню и ничего не оставалось под ним.
 */
@Composable
fun bottomNavClearance(extra: Dp = 32.dp): Dp {
    val navInset = with(LocalDensity.current) { WindowInsets.navigationBars.getBottom(this).toDp() }
    return BottomNavBarFootprint + navInset + extra
}
