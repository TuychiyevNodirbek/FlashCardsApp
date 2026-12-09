package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDeck
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDecks
import uz.nodirbek.flashcardsapp.data.builtin.TranslationLang
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.ui.theme.InterFamily
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/**
 * Первый экран для пользователя без колод: выбор уровня встроенного курса.
 * Создать свою колоду и импорт остаются доступны как второстепенные действия.
 */
@Composable
fun CourseStartState(
    deckTransferRepository: DeckTransferRepository,
    onCourseAdded: (courseId: String) -> Unit,
    onCreateDeck: () -> Unit,
    onImport: () -> Unit,
    onPlacementTest: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    var lang by remember { mutableStateOf(TranslationLang.fromSystem()) }
    var selected by remember { mutableStateOf(BuiltInDecks.levels.first()) }
    var isAdding by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Text(
            "С чего начнём?",
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Выберите уровень английского — курс с переводом будет готов за секунду.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        PlacementBanner(enabled = !isAdding, onClick = onPlacementTest)

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TranslationLang.entries.forEach { option ->
                LangChip(
                    label = "EN → ${option.code.uppercase()}",
                    selected = lang == option,
                    enabled = !isAdding,
                    onClick = { lang = option }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BuiltInDecks.levels.forEach { deck ->
                LevelRow(
                    deck = deck,
                    selected = selected == deck,
                    enabled = !isAdding,
                    onClick = { selected = deck; error = null }
                )
            }
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }

        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(enabled = !isAdding) {
                    scope.launch {
                        isAdding = true
                        error = null
                        try {
                            val courseId = BuiltInDecks.import(
                                deckTransferRepository, selected, lang, entryPoint = "empty_state"
                            )
                            onCourseAdded(courseId)
                        } catch (e: Exception) {
                            error = "Не удалось добавить курс. Попробуйте ещё раз."
                        } finally {
                            isAdding = false
                        }
                    }
                }
                .padding(15.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isAdding) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    "Начать курс",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SecondaryLink("Создать свою колоду", enabled = !isAdding, onClick = onCreateDeck)
            Text("  ·  ", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            SecondaryLink("Импорт", enabled = !isAdding, onClick = onImport)
        }
    }
}

/** Плашка «Не знаю свой уровень» → тест на уровень. Используется и в библиотеке. */
@Composable
fun PlacementBanner(enabled: Boolean = true, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🎯", fontSize = 26.sp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Не знаете свой уровень?", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                fontSize = 15.sp, color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Пройдите тест за 2 минуты — подберём курс",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
        Text("→", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun LangChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .border(
                1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape
            )
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontFamily = InterFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LevelRow(deck: BuiltInDeck, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape
            )
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(deck.level, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                deck.levelName,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${deck.title.substringAfter("· ")} · ${deck.wordCount} слов",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SecondaryLink(text: String, enabled: Boolean, onClick: () -> Unit) {
    Text(
        text,
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    )
}
