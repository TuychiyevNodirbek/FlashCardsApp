package uz.nodirbek.flashcardsapp.ui.screen.quickadd

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.Clock
import uz.nodirbek.flashcardsapp.shared.data.transfer.RowStatus
import uz.nodirbek.flashcardsapp.shared.data.transfer.WORD_LIST_DELIMITERS
import uz.nodirbek.flashcardsapp.shared.data.transfer.delimiterLabel
import uz.nodirbek.flashcardsapp.shared.data.transfer.parseWordList
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase
import uz.nodirbek.flashcardsapp.ui.designsystem.ButtonSize
import uz.nodirbek.flashcardsapp.ui.designsystem.ButtonVariant
import uz.nodirbek.flashcardsapp.ui.designsystem.TetradButton
import uz.nodirbek.flashcardsapp.ui.theme.TetradTheme
import uz.nodirbek.flashcardsapp.ui.theme.OutfitFamily
import uz.nodirbek.flashcardsapp.util.normalizeUzOkina
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Строка на экране «Проверьте»: редактируется на месте, чекбокс решает, попадёт ли в колоду. */
private class ReviewRow(front: String, back: String, checked: Boolean, val isDuplicate: Boolean) {
    var front by mutableStateOf(front)
    var back by mutableStateOf(back)
    var checked by mutableStateOf(checked)
    val isReady: Boolean get() = front.isNotBlank() && back.isNotBlank()
}

/**
 * «Вставить список» → «Проверьте» → «Добавить N карточек».
 * Экран проверки обязателен: пользователь видит каждую карточку до сохранения.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalUuidApi::class)
@Composable
fun PasteListSheet(
    deckId: String,
    existingFronts: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (List<Card>) -> Unit,
    initialText: String = ""
) {
    var text by remember { mutableStateOf(initialText) }
    var reviewing by remember { mutableStateOf(initialText.isNotBlank()) }
    var forcedDelimiter by remember { mutableStateOf<String?>(null) }
    var swap by remember { mutableStateOf(false) }

    val parsed = remember(text, forcedDelimiter, swap, existingFronts) {
        parseWordList(text, existingFronts, forcedDelimiter, swap)
    }
    val rows = remember(parsed) {
        parsed.rows.map {
            ReviewRow(it.front, it.back.orEmpty(), checked = it.status == RowStatus.OK, isDuplicate = it.status == RowStatus.DUPLICATE)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.32f)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            if (!reviewing) {
                PastePhase(
                    text = text,
                    onTextChange = { text = it },
                    lineCount = parsed.rows.size,
                    onParse = { reviewing = true }
                )
            } else {
                ReviewPhase(
                    rows = rows,
                    delimiter = parsed.delimiter,
                    looksSwapped = parsed.looksSwapped,
                    swapActive = swap,
                    onBack = { reviewing = false },
                    onCycleDelimiter = {
                        val current = forcedDelimiter ?: WORD_LIST_DELIMITERS.firstOrNull { delimiterLabel(it) == parsed.delimiter }
                        val i = WORD_LIST_DELIMITERS.indexOf(current)
                        forcedDelimiter = WORD_LIST_DELIMITERS[(i + 1) % WORD_LIST_DELIMITERS.size]
                    },
                    onSwap = { swap = !swap },
                    onAdd = {
                        val today = RateCardUseCase.getTodayDate()
                        val now = Clock.System.now().toEpochMilliseconds()
                        val cards = rows.filter { it.checked && it.isReady }.map {
                            Card(
                                id = Uuid.random().toString(),
                                deckId = deckId,
                                front = it.front.trim(),
                                back = it.back.trim().normalizeUzOkina(),
                                dueDate = today,
                                createdAt = now
                            )
                        }
                        if (cards.isNotEmpty()) onAdd(cards)
                    }
                )
            }
        }
    }
}

@Composable
private fun PastePhase(text: String, onTextChange: (String) -> Unit, lineCount: Int, onParse: () -> Unit) {
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    Text("Вставить список", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
        color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(6.dp))
    Text("По одному слову на строку: слово — перевод. Подойдёт пост из Telegram, заметка или таблица.",
        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        placeholder = { Text("1. abandon — tashlab ketmoq\n2. vivid — яркий\n3. acquire", fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 320.dp),
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
    Spacer(Modifier.height(10.dp))
    TetradButton("📋 Вставить из буфера", {
        clipboard.getText()?.text?.let { clip -> onTextChange(if (text.isBlank()) clip else text + "\n" + clip) }
    }, Modifier.fillMaxWidth(), variant = ButtonVariant.Secondary, size = ButtonSize.Medium)
    Spacer(Modifier.height(10.dp))
    TetradButton(if (lineCount > 0) "Разобрать ($lineCount)" else "Разобрать", onParse, Modifier.fillMaxWidth(),
        variant = ButtonVariant.Primary, size = ButtonSize.Medium, enabled = lineCount > 0)
}

@Composable
private fun ReviewPhase(
    rows: List<ReviewRow>,
    delimiter: String?,
    looksSwapped: Boolean,
    swapActive: Boolean,
    onBack: () -> Unit,
    onCycleDelimiter: () -> Unit,
    onSwap: () -> Unit,
    onAdd: () -> Unit
) {
    val ready = rows.count { it.checked && it.isReady }
    val attention = rows.count { !it.isReady || it.isDuplicate }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("‹ Назад", Modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onBack).padding(6.dp),
            fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text("Проверьте перед добавлением", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurface)
    }
    Spacer(Modifier.height(4.dp))
    Text(
        if (attention > 0) "$ready готово · $attention требуют внимания" else "$ready готово",
        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallChip("Разделитель: ${delimiter ?: "нет"} · Изменить", onCycleDelimiter)
        SmallChip(if (swapActive) "⇄ Вернуть" else "⇄ Поменять местами", onSwap, highlight = looksSwapped)
    }
    if (looksSwapped) {
        Spacer(Modifier.height(6.dp))
        Text("Похоже, слева перевод, а справа слово — нажмите ⇄", fontSize = 12.sp, color = TetradTheme.colors.danger.base)
    }
    Spacer(Modifier.height(10.dp))

    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        itemsIndexed(rows) { _, row -> ReviewRowItem(row) }
    }
    Spacer(Modifier.height(12.dp))
    TetradButton(
        if (ready > 0) "Добавить ${ready} ${cardsWord(ready)}" else "Нечего добавлять",
        onAdd, Modifier.fillMaxWidth(), variant = ButtonVariant.Primary, size = ButtonSize.Medium, enabled = ready > 0
    )
}

@Composable
private fun ReviewRowItem(row: ReviewRow) {
    var editing by remember { mutableStateOf(!row.isReady && !row.isDuplicate) }
    val warn = !row.isReady || row.isDuplicate
    Column(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(if (warn) TetradTheme.colors.danger.container.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = row.checked, onCheckedChange = { row.checked = it }, enabled = row.isReady)
            Column(Modifier.weight(1f).clickable(onClickLabel = "Изменить") { editing = !editing }) {
                Text(row.front, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    when {
                        row.isDuplicate -> "Уже есть — пропустим"
                        row.back.isBlank() -> "Нет перевода — нажмите, чтобы добавить"
                        else -> row.back
                    },
                    fontSize = 13.sp,
                    color = if (warn) TetradTheme.colors.danger.base else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (editing) {
            Spacer(Modifier.height(4.dp))
            CompactField(row.front, "Слово") { row.front = it }
            Spacer(Modifier.height(4.dp))
            CompactField(row.back, "Перевод") {
                row.back = it.normalizeUzOkina()
                if (row.isReady && !row.isDuplicate) row.checked = true
            }
        }
    }
}

@Composable
private fun CompactField(value: String, hint: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(hint, fontSize = 13.sp) },
        textStyle = LocalTextStyle.current.copy(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small
    )
}

@Composable
private fun SmallChip(label: String, onClick: () -> Unit, highlight: Boolean = false) {
    Box(
        Modifier.clip(MaterialTheme.shapes.small)
            .background(if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

private fun cardsWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "карточку"
        m10 in 2..4 && m100 !in 12..14 -> "карточки"
        else -> "карточек"
    }
}
