package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import uz.nodirbek.flashcardsapp.util.normalizeUzOkina
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.Clock
import uz.nodirbek.flashcardsapp.shared.data.transfer.CardParseResult
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.shared.model.Deck
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.components.rememberCardImportLauncher
import uz.nodirbek.flashcardsapp.ui.theme.*
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class, ExperimentalUuidApi::class)
@Composable
fun AddWordBottomSheet(
    onDismiss: () -> Unit,
    onSave: (Card) -> Unit,
    deckId: String = "default",
    subRows: List<Deck> = emptyList(),
    onSaveAndNext: ((Card) -> Unit)? = null,
    onSaveMultiple: ((List<Card>) -> Unit)? = null,
    /** Сколько карточек уже в колоде — для подсказки «ещё N, и колоду можно учить». null = не показывать. */
    existingCardCount: Int? = null,
    /** Слова, которые уже есть в колоде, — для пометки дублей при вставке списка. */
    existingFronts: Set<String> = emptySet()
) {
    var showPasteList by remember { mutableStateOf(false) }
    var addedThisSession by remember { mutableIntStateOf(0) }
    // База на момент открытия: existingCardCount растёт после каждого сохранения, иначе посчитали бы дважды
    val baseCardCount = remember { existingCardCount }
    val frontFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { frontFocus.requestFocus() } }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var frontError by remember { mutableStateOf(false) }
    var backError by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    // Куда сохранять: последняя созданная тема по умолчанию, иначе сам курс
    var targetDeckId by remember { mutableStateOf(subRows.lastOrNull()?.id ?: deckId) }

    val fileLauncher = rememberCardImportLauncher { result ->
        isImporting = false
        when (result) {
            is CardParseResult.Success -> {
                onSaveMultiple?.invoke(result.cards) ?: result.cards.forEach { onSave(it) }
                onDismiss()
            }
            is CardParseResult.Error -> {
                importError = result.message
            }
        }
    }

    fun buildCard(): Card? {
        frontError = front.isBlank()
        backError = back.isBlank()
        if (frontError || backError) return null
        return Card(
            id = Uuid.random().toString(),
            deckId = targetDeckId,
            front = front.trim(),
            back = back.trim(),
            dueDate = RateCardUseCase.getTodayDate(),
            createdAt = Clock.System.now().toEpochMilliseconds()
        )
    }

    if (showPasteList) {
        uz.nodirbek.flashcardsapp.ui.screen.quickadd.PasteListSheet(
            deckId = targetDeckId,
            existingFronts = existingFronts,
            onDismiss = { showPasteList = false },
            onAdd = { cards ->
                onSaveMultiple?.invoke(cards) ?: cards.forEach { onSave(it) }
                onDismiss()
            }
        )
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header with close
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Новая карточка",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Paste a list (Telegram post, notes, table)
                    Box(
                        Modifier
                            .height(32.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), MaterialTheme.shapes.small)
                            .clickable(onClickLabel = "Вставить список") { showPasteList = true }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("📋 Список", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    // Import from file button
                    Box(
                        Modifier
                            .height(32.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), MaterialTheme.shapes.small)
                            .clickable(enabled = !isImporting) {
                                isImporting = true
                                importError = null
                                fileLauncher.launch(targetDeckId)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isImporting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                        } else {
                            Text("📂 Файл", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Close,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Import error
            if (importError != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(TetradTheme.colors.danger.container)
                        .border(1.dp, TetradTheme.colors.danger.base.copy(alpha = 0.3f), MaterialTheme.shapes.small)
                        .padding(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⚠️", fontSize = 14.sp)
                        Text(importError!!, fontSize = 12.sp, color = TetradTheme.colors.danger.base, modifier = Modifier.weight(1f))
                        Box(Modifier.minimumInteractiveComponentSize().clickable(onClickLabel = "Закрыть") { importError = null }, contentAlignment = Alignment.Center) {
                            Text("✕", fontSize = 12.sp, color = TetradTheme.colors.danger.base)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // Выбор темы (subRow), если они есть у курса
            if (subRows.isNotEmpty()) {
                Text(
                    "Тема",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        SubRowChip(
                            label = "Общее",
                            isActive = targetDeckId == deckId,
                            onClick = { targetDeckId = deckId }
                        )
                    }
                    items(subRows.size) { i ->
                        val subRow = subRows[i]
                        SubRowChip(
                            label = subRow.name,
                            isActive = targetDeckId == subRow.id,
                            onClick = { targetDeckId = subRow.id }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Сохранить и сразу вводить следующую: поля очищаются, фокус возвращается на «Лицо»
            val saveAndNext: () -> Unit = {
                if (onSaveAndNext != null) {
                    buildCard()?.let { card ->
                        onSaveAndNext(card)
                        addedThisSession++
                        front = ""
                        back = ""
                        runCatching { frontFocus.requestFocus() }
                    }
                } else {
                    buildCard()?.let(onSave)
                }
            }

            // Input fields
            SheetField(
                label = "Лицевая сторона",
                hint = "Слово или фраза",
                value = front,
                isError = frontError,
                modifier = Modifier.focusRequester(frontFocus),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                onValueChange = { front = it; frontError = false }
            )
            Spacer(Modifier.height(16.dp))
            SheetField(
                label = "Оборотная сторона",
                hint = "Перевод или определение",
                value = back,
                isError = backError,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { saveAndNext() }),
                // o' / g' → oʻ / gʻ прямо при вводе (длина не меняется, курсор на месте)
                onValueChange = { back = it.normalizeUzOkina(); backError = false }
            )

            // Прогресс сессии ввода
            if (addedThisSession > 0 || baseCardCount != null) {
                Spacer(Modifier.height(10.dp))
                val total = (baseCardCount ?: 0) + addedThisSession
                val left = (MIN_CARDS_TO_STUDY - total).coerceAtLeast(0)
                val text = buildString {
                    if (addedThisSession > 0) append("Добавлено: $addedThisSession")
                    if (baseCardCount != null && left > 0) {
                        if (isNotEmpty()) append(" · ")
                        append("ещё $left — и колоду можно учить")
                    }
                }
                if (text.isNotEmpty()) {
                    Text(text, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(20.dp))

            // Actions: "+ ещё" (save & continue) and primary save — per design
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onSaveAndNext != null) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                            .clickable { saveAndNext() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "+ ещё",
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                TetradButton("Сохранить", { buildCard()?.let(onSave) }, Modifier
                        .weight(1f)
                        , variant = ButtonVariant.Primary, size = ButtonSize.Medium)
            }
        }
    }
}

/** Порог «колоду можно учить» для подсказки прогресса. */
private const val MIN_CARDS_TO_STUDY = 10

@Composable
private fun SubRowChip(label: String, isActive: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                1.5.dp,
                if (isActive) TetradTheme.colors.primary.lip else MaterialTheme.colorScheme.outline,
                MaterialTheme.shapes.small
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            fontFamily = OutfitFamily,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp,
            color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditCardBottomSheet(
    card: Card,
    onDismiss: () -> Unit,
    onSave: (Card) -> Unit,
    onDelete: (Card) -> Unit
) {
    var front by remember(card) { mutableStateOf(card.front) }
    var back by remember(card) { mutableStateOf(card.back) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        dragHandle = {
            Box(
                Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Редактировать карточку",
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            SheetField(
                label = "Лицевая сторона",
                hint = "Слово или фраза",
                value = front,
                onValueChange = { front = it }
            )
            Spacer(Modifier.height(12.dp))
            SheetField(
                label = "Оборотная сторона",
                hint = "Перевод или определение",
                value = back,
                onValueChange = { back = it }
            )
            Spacer(Modifier.height(20.dp))

            if (showDeleteConfirm) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(TetradTheme.colors.danger.container)
                        .border(1.5.dp, TetradTheme.colors.danger.base.copy(alpha = 0.3f), MaterialTheme.shapes.medium)
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            "Удалить карточку?",
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TetradTheme.colors.danger.base
                        )
                        Text("Это действие необратимо", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                    .clickable { showDeleteConfirm = false }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Отмена", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(TetradTheme.colors.danger.base)
                                    .border(2.dp, TetradTheme.colors.danger.lip, MaterialTheme.shapes.small)
                                    .clickable { onDelete(card) }
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Удалить", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TetradTheme.colors.danger.onBase)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Save button (full width)
            TetradButton("Сохранить", {
                    if (front.isNotBlank() && back.isNotBlank()) {
                        onSave(card.copy(front = front.trim(), back = back.trim()))
                    }
                }, Modifier
                    .fillMaxWidth()
                    , variant = ButtonVariant.Primary, size = ButtonSize.Medium, enabled = front.isNotBlank() && back.isNotBlank())

            // Delete button
            if (!showDeleteConfirm) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(TetradTheme.colors.danger.container)
                        .border(1.5.dp, TetradTheme.colors.danger.base.copy(alpha = 0.3f), MaterialTheme.shapes.medium)
                        .clickable { showDeleteConfirm = true }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "🗑️ Удалить карточку",
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TetradTheme.colors.danger.base
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetField(
    label: String,
    hint: String,
    value: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    onValueChange: (String) -> Unit
) {

    Column {
        Text(
            label,
            fontFamily = OutfitFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp) },
            isError = isError,
            modifier = modifier.fillMaxWidth(),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = MaterialTheme.shapes.medium,
            textStyle = androidx.compose.material3.LocalTextStyle.current.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                errorBorderColor = TetradTheme.colors.danger.base,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                errorContainerColor = TetradTheme.colors.danger.container
            ),
            singleLine = false,
            minLines = 2,
            maxLines = 4
        )
        if (isError) {
            Text(
                "Обязательное поле",
                fontSize = 11.sp,
                color = TetradTheme.colors.danger.base,
                modifier = Modifier.padding(top = 3.dp, start = 4.dp)
            )
        }
    }
}
