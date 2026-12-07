package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun TestResultsScreen(
    results: List<TestResult> = emptyList(),
    onDone: () -> Unit,
    onRepeatMistakes: () -> Unit
) {
    val correct = results.count { it.isCorrect }
    val total = results.size
    val accuracy = if (total > 0) correct.toFloat() / total else 0f
    val mistakes = results.filter { !it.isCorrect }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)
        ) {
            // Score header
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(100.dp).clip(CircleShape)
                            .background(
                                when {
                                    accuracy >= 0.8f -> TetradTheme.colors.success.base
                                    accuracy >= 0.5f -> TetradTheme.colors.accent.base
                                    else -> TetradTheme.colors.danger.base
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${(accuracy * 100).toInt()}%",
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        when {
                            accuracy >= 0.8f -> "Отлично!"
                            accuracy >= 0.5f -> "Неплохо!"
                            else -> "Нужно практиковаться"
                        },
                        fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("$correct из $total правильных", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))

                    // Stat row
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ResultStatBox("$correct", "Правильно", TetradTheme.colors.success.base, Modifier.weight(1f))
                        ResultStatBox("${total - correct}", "Ошибок", TetradTheme.colors.danger.base, Modifier.weight(1f))
                        ResultStatBox("$total", "Всего", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }

            // Mistakes
            if (mistakes.isNotEmpty()) {
                item {
                    Text(
                        "Ошибки",
                        fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                }
                items(mistakes) { result ->
                    Column {
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(TetradTheme.colors.danger.container)
                                .border(1.5.dp, TetradTheme.colors.danger.base.copy(alpha = 0.35f), MaterialTheme.shapes.medium)
                                .padding(14.dp)
                        ) {
                            Column {
                                Text(result.card.front, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text("Ваш ответ: ${result.userAnswer}", fontSize = 12.sp, color = TetradTheme.colors.danger.base)
                                Text("Правильно: ${result.card.back}", fontSize = 12.sp, color = TetradTheme.colors.success.base)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }

            // Buttons
            item {
                if (mistakes.isNotEmpty()) {
                    TetradButton("Повторить ошибки (${mistakes.size})", onRepeatMistakes, Modifier.fillMaxWidth(), variant = ButtonVariant.Accent)
                    Spacer(Modifier.height(10.dp))
                }
                TetradButton("Готово", onDone, Modifier.fillMaxWidth(), variant = ButtonVariant.Primary)
            }
        }
    }
}

@Composable
private fun ResultStatBox(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(MaterialTheme.shapes.medium)
            .background(color.copy(alpha = 0.1f))
            .border(1.5.dp, color.copy(alpha = 0.3f), MaterialTheme.shapes.medium)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = color)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
