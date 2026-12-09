@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodirbek.flashcardsapp.ui.screen.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.shared.model.Card
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import uz.nodirbek.flashcardsapp.ui.theme.*

// ── Single-card Listen ───────────────────────────────────────────────────────

@Composable
fun SingleCardListen(
    card: Card,
    allCards: List<Card>,
    modifier: Modifier = Modifier,
    onSpeak: (String) -> Unit,
    onResult: (Boolean) -> Unit,
    onCantListen: () -> Unit
) {
    val options = remember(card.id) {
        val distractors = allCards
            .filter { it.id != card.id }
            .map { it.back }
            .shuffled()
            .take(3)
        (distractors + card.back).shuffled()
    }
    var selected by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }

    // Auto-play on first appear
    LaunchedEffect(card.id) { onSpeak(card.front) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        ExerciseHint("🎧 Прослушайте и выберите перевод")
        Spacer(Modifier.height(20.dp))

        // Big replay button
        TactileSurface(
            onClick = { onSpeak(card.front) },
            modifier = Modifier.size(104.dp, 104.dp + 6.dp),
            color = TetradTheme.colors.primary.base,
            lipColor = TetradTheme.colors.primary.lip,
            shape = MaterialTheme.shapes.extraLarge,
            lip = 6.dp
        ) {
            Icon(Icons.Default.PlayArrow, "Прослушать ещё раз", tint = TetradTheme.colors.primary.onBase, modifier = Modifier.size(56.dp))
        }

        Spacer(Modifier.height(24.dp))

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            options.forEach { option ->
                val isSelected = selected == option
                val isCorrect = option == card.back
                AnswerOption(
                    text = option,
                    state = when {
                        !revealed -> if (isSelected) AnswerState.Selected else AnswerState.Idle
                        isCorrect -> AnswerState.Correct
                        isSelected -> AnswerState.Wrong
                        else -> AnswerState.Dimmed
                    },
                    onClick = {
                        selected = option
                        revealed = true
                    },
                    enabled = !revealed
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (revealed) {
            val ok = selected == card.back
            FeedbackBanner(ok, if (ok) "Отлично!" else "Правильно: ${card.back}")
            Spacer(Modifier.height(Spacing.sm))
            TetradButton(
                text = "Далее",
                onClick = { onResult(ok) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (ok) ButtonVariant.Success else ButtonVariant.Danger,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        } else {
            TetradButton("Не могу слушать сейчас", onCantListen, variant = ButtonVariant.Ghost, size = ButtonSize.Small)
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ── Single-card Multi-Choice ─────────────────────────────────────────────────

@Composable
fun SingleCardMultiChoice(
    card: Card,
    allCards: List<Card>,
    modifier: Modifier = Modifier,
    onResult: (Boolean) -> Unit
) {
    val options = remember(card.id) {
        val distractors = allCards
            .filter { it.id != card.id }
            .map { it.back }
            .shuffled()
            .take(3)
        (distractors + card.back).shuffled()
    }
    var selected by remember { mutableStateOf<String?>(null) }
    var revealed by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        ExerciseHint("Выберите перевод")
        Spacer(Modifier.height(14.dp))

        PromptCard(card.front)

        Spacer(Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            options.forEach { option ->
                val isSelected = selected == option
                val isCorrect = option == card.back
                AnswerOption(
                    text = option,
                    state = when {
                        !revealed -> if (isSelected) AnswerState.Selected else AnswerState.Idle
                        isCorrect -> AnswerState.Correct
                        isSelected -> AnswerState.Wrong
                        else -> AnswerState.Dimmed
                    },
                    onClick = {
                        selected = option
                        revealed = true
                    },
                    enabled = !revealed
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (revealed) {
            val ok = selected == card.back
            FeedbackBanner(ok, if (ok) "Отлично!" else "Правильно: ${card.back}")
            Spacer(Modifier.height(Spacing.sm))
            TetradButton(
                text = "Далее",
                onClick = { onResult(ok) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (ok) ButtonVariant.Success else ButtonVariant.Danger,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ── Single-card Write ────────────────────────────────────────────────────────

@Composable
fun SingleCardWrite(
    card: Card,
    modifier: Modifier = Modifier,
    onResult: (Boolean) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var revealed by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(card.id) {
        try { focusRequester.requestFocus() } catch (_: Exception) {}
    }

    val checkResult: Boolean? = if (revealed) {
        isAnswerCorrect(input, card.front) || isAnswerAlmost(input, card.front)
    } else null

    fun check() {
        if (input.isBlank() || revealed) return
        revealed = true
    }
    var submitted by remember { mutableStateOf(false) }
    fun submit() { if (submitted) return; submitted = true; onResult(checkResult == true) }
    val enterGate = rememberEnterGate()
    fun onEnter() = enterGate { if (!revealed) check() else submit() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen)
    ) {
        Spacer(Modifier.height(20.dp))
        ExerciseHint("Напечатайте слово")
        Spacer(Modifier.height(10.dp))

        PromptCard(card.back)

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    2.dp,
                    when (checkResult) {
                        true -> TetradTheme.colors.success.base
                        false -> TetradTheme.colors.danger.base
                        null -> if (input.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    },
                    MaterialTheme.shapes.medium
                )
                .padding(horizontal = Spacing.md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input,
                onValueChange = { if (!revealed) input = it },
                modifier = Modifier.weight(1f).focusRequester(focusRequester)
                    .onEnterKey { onEnter() },
                textStyle = LocalTextStyle.current.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onAny = { onEnter() }),
                decorationBox = { inner ->
                    if (input.isEmpty()) Text("Введите слово...", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    inner()
                }
            )
        }

        if (revealed) {
            Spacer(Modifier.height(12.dp))
            val isCorrect = checkResult == true
            FeedbackBanner(isCorrect, if (isCorrect) "Правильно!" else "Правильно: ${card.front}")
        }

        Spacer(Modifier.weight(1f))

        if (!revealed) {
            TetradButton("Проверить", { check() }, Modifier.fillMaxWidth(), enabled = input.isNotBlank())
        } else {
            TetradButton(
                text = "Далее",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                variant = if (checkResult == true) ButtonVariant.Success else ButtonVariant.Danger,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ── Single-card Scramble ─────────────────────────────────────────────────────

private data class ScrambleSlot(
    val isFixed: Boolean,
    val fixedChar: Char = ' ',
    val expectedText: String = ""
)

private data class ScramblePoolItem(val text: String)

private fun scrambleChunkSize(nonFixedCount: Int) = when {
    nonFixedCount > 16 -> 3
    nonFixedCount > 10 -> 2
    else -> 1
}

private fun buildScrambleSlots(word: String, chunkSize: Int): List<ScrambleSlot> {
    val result = mutableListOf<ScrambleSlot>()
    var i = 0
    while (i < word.length) {
        val ch = word[i]
        if (ch == ' ' || ch == '-') {
            result.add(ScrambleSlot(isFixed = true, fixedChar = ch))
            i++
        } else {
            val seg = buildString {
                while (i < word.length && word[i] != ' ' && word[i] != '-') append(word[i++])
            }
            seg.chunked(chunkSize).forEach { chunk ->
                result.add(ScrambleSlot(isFixed = false, expectedText = chunk))
            }
        }
    }
    return result
}

private fun buildScramblePool(word: String, chunkSize: Int): List<ScramblePoolItem> {
    val letters = word.filter { it != ' ' && it != '-' }
    val realItems = letters.chunked(chunkSize).map { ScramblePoolItem(it) }.toMutableList()
    val wordLettersLower = letters.lowercase()
    val alphabet = "abcdefghijklmnopqrstuvwxyz"
    val distractors = mutableListOf<ScramblePoolItem>()
    var attempts = 0
    while (distractors.size < 3 && attempts++ < 120) {
        val chunk = (1..chunkSize).map { alphabet.random() }.joinToString("")
        if (!wordLettersLower.contains(chunk) && distractors.none { it.text == chunk }) {
            distractors.add(ScramblePoolItem(chunk))
        }
    }
    while (distractors.size < 3) distractors.add(ScramblePoolItem("x"))
    return (realItems + distractors).shuffled()
}

@Composable
fun SingleCardScramble(
    card: Card,
    modifier: Modifier = Modifier,
    onResult: (Boolean) -> Unit
) {
    val word = card.front
    val nonFixedCount = remember(card.id) { word.count { it != ' ' && it != '-' } }
    val chunkSize = remember(card.id) { scrambleChunkSize(nonFixedCount) }

    val slots = remember(card.id) { buildScrambleSlots(word, chunkSize) }
    val pool = remember(card.id) { buildScramblePool(word, chunkSize) }
    val nonFixedSlotCount = remember(card.id) { slots.count { !it.isFixed } }

    // answerSlots[slotIndex] = pool list index, or -1 if empty
    val answerSlots = remember(card.id) { mutableStateListOf(*Array(nonFixedSlotCount) { -1 }) }
    var revealed by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf(false) }

    val usedPoolIndices = answerSlots.toSet()
    val canCheck = answerSlots.all { it >= 0 } && !revealed

    fun addTile(poolListIdx: Int) {
        if (poolListIdx in usedPoolIndices) return
        val firstEmpty = answerSlots.indexOfFirst { it < 0 }
        if (firstEmpty >= 0) answerSlots[firstEmpty] = poolListIdx
    }

    fun removeTile(slotIdx: Int) {
        if (revealed) return
        answerSlots[slotIdx] = -1
    }

    fun check() {
        if (!canCheck) return
        var slotPos = 0
        val built = buildString {
            for (slot in slots) {
                if (slot.isFixed) append(slot.fixedChar)
                else {
                    val poolIdx = answerSlots[slotPos++]
                    append(if (poolIdx >= 0) pool[poolIdx].text else "?")
                }
            }
        }
        isCorrect = built.equals(word, ignoreCase = true)
        revealed = true
    }

    val answerBorder = when {
        !revealed -> MaterialTheme.colorScheme.outlineVariant
        isCorrect -> TetradTheme.colors.success.base
        else -> TetradTheme.colors.danger.base
    }
    val answerBg = when {
        !revealed -> MaterialTheme.colorScheme.surface
        isCorrect -> TetradTheme.colors.success.container
        else -> TetradTheme.colors.danger.container
    }

    // Tile dimensions scale down for larger chunks so they still look balanced
    val tileFontSp = if (chunkSize == 1) 16 else 14
    val poolFontSp = if (chunkSize == 1) 18 else 15
    val tileMinWidthDp = if (chunkSize == 1) 32 else chunkSize * 14
    val emptySlotWidthDp = if (chunkSize == 1) 32 else chunkSize * 14

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))
        ExerciseHint(if (chunkSize == 1) "Собери слово из букв" else "Собери слово из слогов")
        Spacer(Modifier.height(12.dp))

        PromptCard(card.back)

        Spacer(Modifier.height(20.dp))

        // ── Answer field ──────────────────────────────────────────────────────
        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(answerBg)
                .border(2.dp, answerBorder, MaterialTheme.shapes.large)
                .padding(vertical = 12.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                var slotIdx = 0
                slots.forEach { slot ->
                    if (slot.isFixed) {
                        Box(
                            Modifier.height(36.dp).padding(horizontal = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                slot.fixedChar.toString(),
                                fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                            )
                        }
                    } else {
                        val currentSlot = slotIdx
                        val poolIdx = answerSlots[slotIdx]
                        slotIdx++
                        if (poolIdx >= 0) {
                            Box(
                                Modifier
                                    .padding(3.dp)
                                    .height(36.dp)
                                    .widthIn(min = tileMinWidthDp.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                                    .then(if (!revealed) Modifier.clickable { removeTile(currentSlot) } else Modifier)
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    pool[poolIdx].text.uppercase(),
                                    fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                                    fontSize = tileFontSp.sp, color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        } else {
                            Box(
                                Modifier
                                    .padding(3.dp)
                                    .height(36.dp)
                                    .width(emptySlotWidthDp.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                    }
                }
            }
        }

        if (revealed && !isCorrect) {
            Spacer(Modifier.height(8.dp))
            FeedbackBanner(false, "Правильно: ${card.front}")
        }

        Spacer(Modifier.height(20.dp))

        // ── Pool ─────────────────────────────────────────────────────────────
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            pool.forEachIndexed { poolListIdx, item ->
                val inUse = poolListIdx in usedPoolIndices
                if (inUse) {
                    Box(
                        Modifier
                            .height(52.dp)
                            .widthIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                } else {
                    TactileSurface(
                        onClick = { addTile(poolListIdx) },
                        modifier = Modifier.height(52.dp).widthIn(min = 48.dp),
                        color = TetradTheme.colors.neutral.base,
                        lipColor = TetradTheme.colors.neutral.lip,
                        shape = MaterialTheme.shapes.medium,
                        border = androidx.compose.foundation.BorderStroke(2.dp, TetradTheme.colors.neutral.lip),
                        enabled = !revealed,
                        haptic = false
                    ) {
                        Text(
                            item.text.uppercase(),
                            fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                            fontSize = poolFontSp.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (!revealed) {
            TetradButton("Проверить", { check() }, Modifier.fillMaxWidth(), enabled = canCheck)
        } else {
            TetradButton(
                text = "Далее",
                onClick = { onResult(isCorrect) },
                modifier = Modifier.fillMaxWidth(),
                variant = if (isCorrect) ButtonVariant.Success else ButtonVariant.Danger,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
