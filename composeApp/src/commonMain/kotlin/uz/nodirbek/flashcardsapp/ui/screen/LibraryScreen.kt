package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDeck
import uz.nodirbek.flashcardsapp.data.builtin.BuiltInDecks
import uz.nodirbek.flashcardsapp.data.builtin.TranslationLang
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.ui.state.DeckWithStats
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
    myDecks: List<DeckWithStats>,
    onOpenDeck: (deckId: String) -> Unit,
    onImportFile: () -> Unit,
    onBrowseAnkiWeb: () -> Unit,
    onBrowseOpenTDB: () -> Unit,
    onPlacementTest: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pendingDeck by remember { mutableStateOf<BuiltInDeck?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    pendingDeck?.let { deck ->
        CoursePreviewSheet(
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
            PlacementBanner(onClick = onPlacementTest)
            Spacer(Modifier.height(6.dp))
            SectionTitle("Курсы английского", "Готовые колоды с переводом на русский или узбекский")
            BuiltInDecks.all.forEach { deck ->
                // Курс уже добавлен — открываем его, а не создаём копию.
                val existing = myDecks.firstOrNull { it.deck.parentId == null && it.deck.name.startsWith(deck.title) }
                CourseRow(
                    deck = deck,
                    progress = existing?.let { courseProgress(it) },
                    onClick = { if (existing != null) onOpenDeck(existing.deck.id) else pendingDeck = deck }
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
private fun CourseRow(deck: BuiltInDeck, progress: CourseProgress?, onClick: () -> Unit) {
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
            if (progress == null) {
                Text("${deck.wordCount} слов · EN → RU / UZ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(
                    "Начато ${progress.started} из ${progress.total} слов",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        if (progress != null) {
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

/** Сколько слов курса пользователь уже начал учить. */
private data class CourseProgress(val started: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else started.toFloat() / total
}

private fun courseProgress(course: DeckWithStats): CourseProgress {
    // Счётчики курса уже включают слова всех его частей.
    val total = course.totalCards
    val fresh = course.newCards
    return CourseProgress(started = (total - fresh).coerceAtLeast(0), total = total)
}

/**
 * Предпросмотр курса перед добавлением: уровень, объём, примеры слов
 * на выбранном языке перевода и кнопка «Добавить курс».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CoursePreviewSheet(
    deck: BuiltInDeck,
    isImporting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (TranslationLang) -> Unit
) {
    var selected by remember { mutableStateOf(TranslationLang.fromSystem()) }
    val sample by produceState<List<Pair<String, String>>>(emptyList(), deck, selected) {
        value = runCatching { BuiltInDecks.preview(deck, selected) }.getOrDefault(emptyList())
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                "${deck.levelName} · ${deck.level}",
                fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(deck.description, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Text(
                "${deck.wordCount} слов · ${BuiltInDecks.partCount(deck)} частей · юниты по 10 слов",
                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.height(16.dp))
            Text("Язык перевода / Tarjima tili", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TranslationLang.entries.forEach { lang ->
                    FilterChip(
                        selected = selected == lang,
                        onClick = { selected = lang },
                        enabled = !isImporting,
                        label = { Text("EN → ${lang.label}") }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Примеры слов",
                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            val shape = RoundedCornerShape(12.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            ) {
                if (sample.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                }
                sample.forEachIndexed { i, (en, tr) ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Text(en, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(tr, Modifier.weight(1f), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { onConfirm(selected) },
                enabled = !isImporting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isImporting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("Добавить курс", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
