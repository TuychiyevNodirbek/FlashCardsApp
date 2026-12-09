package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.ui.state.HomeHero
import uz.nodirbek.flashcardsapp.ui.theme.*

private data class HeroLook(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val accentDark: Color,
    val cta: String?
)

private fun look(hero: HomeHero): HeroLook = when (hero) {
    is HomeHero.StreakAtRisk -> HeroLook(
        "🔥", "Серия ${hero.streak} ${ruPlural(hero.streak, "день", "дня", "дней")} под угрозой",
        "Сегодня ещё ни одного ответа. Пара минут — и серия сохранена.",
        FdRed, FdRedDark, "Спасти серию"
    )
    is HomeHero.Review -> HeroLook(
        "🧠", "${hero.reviewCount} ${ruPlural(hero.reviewCount, "слово", "слова", "слов")} пора повторить",
        if (hero.newCount > 0) "Плюс ${hero.newCount} новых · около ${hero.minutes} мин"
        else "Пока не забылись · около ${hero.minutes} мин",
        FdOrange, FdOrangeDark, "Повторить · ~${hero.minutes} мин"
    )
    is HomeHero.NewWords -> HeroLook(
        "✨", "${hero.newCount} ${ruPlural(hero.newCount, "новое слово", "новых слова", "новых слов")} на сегодня",
        "Повторов нет — время узнать новое.",
        FdPrimary, FdPrimaryDark, "Учить · ~${hero.minutes} мин"
    )
    is HomeHero.Done -> HeroLook(
        "✅", "На сегодня всё",
        if (hero.reviewedToday > 0) "${hero.reviewedToday} ${ruPlural(hero.reviewedToday, "ответ", "ответа", "ответов")} сегодня. Возвращайся завтра!"
        else "Всё повторено. Возвращайся завтра!",
        FdGreen, FdGreenDark, null
    )
    HomeHero.Empty -> HeroLook(
        "📦", "Добавь первые слова",
        "Импортируй колоду из Anki или CSV — или создай свою.",
        FdPrimary, FdPrimaryDark, "Импорт"
    )
}

/**
 * Главная карточка экрана: одно состояние — одно действие.
 * Заменяет карусель баннеров.
 */
@Composable
fun HomeHeroCard(
    hero: HomeHero,
    onStudy: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(hero.id) { Analytics.log(AnalyticsEvents.HOME_HERO_SHOWN, "type" to hero.id) }

    AnimatedContent(
        targetState = hero,
        contentKey = { it.id },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "homeHero",
        modifier = modifier
    ) { h ->
        val l = look(h)
        val shape = RoundedCornerShape(18.dp)
        val click = {
            Analytics.log(AnalyticsEvents.HOME_HERO_CLICKED, "type" to h.id)
            if (h is HomeHero.Empty) onImport() else onStudy()
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, l.accent.copy(alpha = 0.45f), shape)
                .height(IntrinsicSize.Min)
        ) {
            // Акцентная полоса цвета состояния вместо градиента «рекламы».
            Box(Modifier.width(6.dp).fillMaxHeight().background(l.accent))
            Row(
                Modifier.weight(1f).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(l.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { Text(l.emoji, fontSize = 24.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        l.title,
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        l.subtitle,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    l.cta?.let { cta ->
                        Spacer(Modifier.height(10.dp))
                        PressButton(
                            onClick = click,
                            modifier = Modifier.height(40.dp),
                            color = l.accent,
                            shadowColor = l.accentDark,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                cta,
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun ruPlural(n: Int, one: String, few: String, many: String): String {
    val mod100 = n % 100
    if (mod100 in 11..14) return many
    return when (n % 10) { 1 -> one; 2, 3, 4 -> few; else -> many }
}
