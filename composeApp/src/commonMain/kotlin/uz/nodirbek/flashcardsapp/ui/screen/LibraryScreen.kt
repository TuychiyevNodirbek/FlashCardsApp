package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDeck
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDecks
import uz.nodirbek.flashcardsapp.data.builtin.TranslationLang
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.shared.model.Deck
import uz.nodirbek.flashcardsapp.ui.components.UnifiedAppBar
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily

/**
 * Вкладка «Библиотека» — всё, откуда берутся слова:
 * готовые курсы, импорт своего файла и онлайн-источники.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    deckTransferRepository: DeckTransferRepository,
    myDecks: List<Deck>,
    onOpenDeck: (deckId: String) -> Unit,
    onImportFile: () -> Unit,
    onBrowseAnkiWeb: () -> Unit,
    onBrowseOpenTDB: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pendingDeck by remember { mutableStateOf<BuiltInDeck?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    pendingDeck?.let { deck ->
        CourseLanguageDialog(
            deck = deck,
            isImporting = isImporting,
            error = importError,
            onDismiss = { if (!isImporting) { pendingDeck = null; importError = null } },
            onConfirm = { lang ->
                scope.launch {
                    isImporting = true
                    importError = null
                    try {
                        val courseId = BuiltInDecks.import(deckTransferRepository, deck, lang, entryPoint = "library")
                        pendingDeck = null
                        onOpenDeck(courseId)
                    } catch (e: Exception) {
                        importError = "Не удалось добавить курс. Попробуйте ещё раз."
                    } finally {
                        isImporting = false
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { UnifiedAppBar(title = "Библиотека", showBackButton = false, showDivider = true) }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                // место под плавающее нижнее меню
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle("Курсы английского", "Готовые колоды с переводом на русский или узбекский")
            BuiltInDecks.all.forEach { deck ->
                // Курс уже добавлен — открываем его, а не создаём копию.
                val existing = myDecks.firstOrNull { it.parentId == null && it.name.startsWith(deck.title) }
                CourseRow(
                    deck = deck,
                    added = existing != null,
                    onClick = { if (existing != null) onOpenDeck(existing.id) else pendingDeck = deck }
                )
            }

            Spacer(Modifier.height(10.dp))
            SectionTitle("Свои слова", "Перенесите колоду из другого приложения")
            SourceRow(
                emoji = "📂",
                title = "Импорт файла",
                subtitle = "Anki (.apkg), CSV или колода .md от друга",
                onClick = onImportFile
            )

            Spacer(Modifier.height(10.dp))
            SectionTitle("Онлайн-библиотеки", null)
            SourceRow(
                emoji = "🗂️",
                title = "AnkiWeb Shared Decks",
                subtitle = "Тысячи колод сообщества Anki: языки, медицина, история",
                onClick = onBrowseAnkiWeb
            )
            SourceRow(
                emoji = "🧠",
                title = "Open Trivia DB",
                subtitle = "Вопросы на общие знания: наука, история, география",
                onClick = onBrowseOpenTDB
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String?) {
    Column(Modifier.padding(top = 4.dp, bottom = 2.dp)) {
        Text(title, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) {
            Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CourseRow(deck: BuiltInDeck, added: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(deck.level, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${deck.levelName} · ${deck.title.substringAfter("· ")}",
                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text("${deck.wordCount} слов · EN → RU / UZ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (added) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Открыть", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
        } else {
            Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(10.dp)) {
                Text(
                    "Добавить",
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SourceRow(emoji: String, title: String, subtitle: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 20.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CourseLanguageDialog(
    deck: BuiltInDeck,
    isImporting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (TranslationLang) -> Unit
) {
    var selected by remember { mutableStateOf(TranslationLang.fromSystem()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${deck.levelName} · ${deck.level}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Язык перевода / Tarjima tili",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TranslationLang.entries.forEach { lang ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .selectable(selected = selected == lang, enabled = !isImporting, role = Role.RadioButton) { selected = lang }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = selected == lang, onClick = null, enabled = !isImporting)
                        Spacer(Modifier.width(8.dp))
                        Text("English → ${lang.label}")
                    }
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected) }, enabled = !isImporting) {
                if (isImporting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text("Добавить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isImporting) { Text("Отмена") } }
    )
}
