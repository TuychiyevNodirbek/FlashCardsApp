package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel
import uz.nodirbek.flashcardsapp.ui.components.UnifiedAppBar

@Composable
fun TestSetupScreen(
    deckId: String,
    viewModel: HomeViewModel,
    onBackClick: () -> Unit,
    onStartTest: (deckId: String, count: Int, isWritten: Boolean) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val totalCards = remember(uiState.cards, deckId) { uiState.cards.count { it.deckId == deckId } }

    var selectedCount by remember { mutableStateOf(10.coerceAtMost(totalCards.coerceAtLeast(1))) }
    var isWritten by remember { mutableStateOf(false) }

    val countOptions = buildList {
        addAll(listOf(5, 10, 20, 50).filter { it < totalCards })
        add(totalCards)
    }.distinct().sorted()

    Scaffold(
        modifier = Modifier.notebookBackground(),
        containerColor = Color.Transparent,
        topBar = {
            UnifiedAppBar(
                title = "Настройки теста",
                onBackClick = onBackClick,
                showBackButton = true,
                showDivider = true
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {

            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Spacer(Modifier.height(8.dp))

                // ── Question count ─────────────────────────────────────
                SectionLabel("Количество вопросов")
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    countOptions.forEach { count ->
                        val selected = selectedCount == count
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.small)
                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                .border(2.dp, if (selected) TetradTheme.colors.primary.lip else MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                .clickable { selectedCount = count }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "$count",
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                // Custom count slider
                Spacer(Modifier.height(16.dp))
                Text(
                    "Или выберите: $selectedCount",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = selectedCount.toFloat(),
                    onValueChange = { selectedCount = it.toInt() },
                    valueRange = 1f..totalCards.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outline
                    )
                )

                Spacer(Modifier.height(28.dp))

                // ── Test type ──────────────────────────────────────────
                SectionLabel("Тип теста")
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TypeOption(
                        label = "Выбор ответа",
                        emoji = "🔤",
                        selected = !isWritten,
                        modifier = Modifier.weight(1f),
                        onClick = { isWritten = false }
                    )
                    TypeOption(
                        label = "Письменный",
                        emoji = "✏️",
                        selected = isWritten,
                        modifier = Modifier.weight(1f),
                        onClick = { isWritten = true }
                    )
                }

                Spacer(Modifier.height(40.dp))

                // ── Summary card ───────────────────────────────────────
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), MaterialTheme.shapes.medium)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📝", fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "$selectedCount вопросов · ${if (isWritten) "Письменный" else "Выбор ответа"}",
                                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "из $totalCards карточек в колоде",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                TetradButton("Начать тест", { onStartTest(deckId, selectedCount, isWritten) }, Modifier.fillMaxWidth(), variant = ButtonVariant.Primary)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TypeOption(label: String, emoji: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (selected) TetradTheme.colors.primary.lip else MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                label,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
