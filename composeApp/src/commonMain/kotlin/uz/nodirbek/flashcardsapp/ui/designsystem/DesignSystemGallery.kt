package uz.nodirbek.flashcardsapp.ui.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily
import uz.nodirbek.flashcardsapp.ui.theme.Spacing
import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme
import uz.nodirbek.flashcardsapp.ui.theme.ToneColors
import uz.nodirbek.flashcardsapp.ui.theme.notebookBackground

/** Developer gallery of the Tetrad design system (opened by long-pressing the version in Settings). */
@Composable
fun DesignSystemGallery(onBack: () -> Unit) {
    val c = TetradTheme.colors
    var clicks by remember { mutableIntStateOf(0) }
    Column(
        Modifier
            .fillMaxSize()
            .notebookBackground()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Spacer(Modifier.height(Spacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            TetradIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Назад", onBack)
            Column {
                Text("Tetrad Design System", style = MaterialTheme.typography.headlineSmall)
                Text("Ink & Paper · нажатий: $clicks", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Section("Палитра")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Swatch("Primary", c.primary, Modifier.weight(1f))
            Swatch("Accent", c.accent, Modifier.weight(1f))
            Swatch("Success", c.success, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Swatch("Danger", c.danger, Modifier.weight(1f))
            Swatch("XP", c.xp, Modifier.weight(1f))
            Swatch("Neutral", c.neutral, Modifier.weight(1f))
        }

        Section("Кнопки · Large")
        TetradButton("Начать урок", { clicks++ }, Modifier.fillMaxWidth(), leadingIcon = Icons.Default.PlayArrow)
        TetradButton("Продолжить", { clicks++ }, Modifier.fillMaxWidth(), variant = ButtonVariant.Accent, trailingIcon = Icons.AutoMirrored.Filled.ArrowForward)
        TetradButton("Пропустить", { clicks++ }, Modifier.fillMaxWidth(), variant = ButtonVariant.Secondary)
        TetradButton("Забрать +20 XP", { clicks++ }, Modifier.fillMaxWidth(), variant = ButtonVariant.Xp, leadingIcon = Icons.Default.Star)

        Section("Ответ на карточку")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            TetradButton("Не знал", { clicks++ }, Modifier.weight(1f), variant = ButtonVariant.Danger, leadingIcon = Icons.Default.Close)
            TetradButton("Знал", { clicks++ }, Modifier.weight(1f), variant = ButtonVariant.Success, leadingIcon = Icons.Default.Check)
        }

        Section("Medium · Small · Tonal · Ghost")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.Bottom) {
            TetradButton("Добавить", { clicks++ }, size = ButtonSize.Medium, leadingIcon = Icons.Default.Add)
            TetradButton("Фильтр", { clicks++ }, size = ButtonSize.Small, variant = ButtonVariant.Tonal)
            TetradButton("Отмена", { clicks++ }, size = ButtonSize.Small, variant = ButtonVariant.Ghost)
        }

        Section("Состояния")
        TetradButton("Недоступно", {}, Modifier.fillMaxWidth(), enabled = false)
        TetradButton("Загрузка", {}, Modifier.fillMaxWidth(), loading = true)

        Section("Иконки")
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            TetradIconButton(Icons.Default.PlayArrow, "Озвучить", { clicks++ }, variant = ButtonVariant.Primary)
            TetradIconButton(Icons.Default.Favorite, "В избранное", { clicks++ }, variant = ButtonVariant.Accent)
            TetradIconButton(Icons.Default.Check, "Готово", { clicks++ }, variant = ButtonVariant.Success)
            TetradIconButton(Icons.Default.Close, "Закрыть", { clicks++ })
        }

        Section("Длинные строки ru / uz (360dp)")
        TetradButton("Повторить забытые слова сейчас", { clicks++ }, Modifier.fillMaxWidth())
        TetradButton("O'rganilgan so'zlarni takrorlash", { clicks++ }, Modifier.fillMaxWidth(), variant = ButtonVariant.Secondary)

        Section("Типографика (Onest + Inter)")
        Text("Display —Привет, So'z", style = MaterialTheme.typography.displaySmall)
        Text("Headline — Урок 3: Еда", style = MaterialTheme.typography.headlineMedium)
        Text("Title — Повторение на сегодня", style = MaterialTheme.typography.titleLarge)
        Text("Body — Карточки повторяются по алгоритму SM-2, чтобы слова запоминались надолго.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(Spacing.xxl))
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title.uppercase(),
        fontFamily = OutfitFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.xs),
    )
}

@Composable
private fun Swatch(name: String, tone: ToneColors, modifier: Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
    ) {
        Box(Modifier.fillMaxWidth().height(44.dp).background(tone.base), contentAlignment = Alignment.Center) {
            Text("Aa", color = tone.onBase, fontWeight = FontWeight.ExtraBold)
        }
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.weight(1f).height(10.dp).background(tone.lip))
            Box(Modifier.weight(1f).height(10.dp).background(tone.container))
        }
        Text(
            name,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.background(MaterialTheme.colorScheme.surface).fillMaxWidth().padding(6.dp),
        )
    }
}
