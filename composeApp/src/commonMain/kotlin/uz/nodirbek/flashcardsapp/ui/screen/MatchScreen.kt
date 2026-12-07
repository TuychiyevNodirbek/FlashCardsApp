package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel

private data class MatchTile(val id: String, val text: String, val isFront: Boolean)

@Composable
private fun MatchTileBox(
    tile: MatchTile,
    matched: Set<String>,
    selectedId: String?,
    selectedFront: Boolean?,
    wrongIds: Set<String>,
    onClick: (Boolean) -> Unit
) {
    val isMatched = tile.id in matched
    val isSelected = selectedId == tile.id && selectedFront == tile.isFront
    val isWrong = tile.id in wrongIds && isSelected

    val bgColor = when {
        isMatched -> TetradTheme.colors.success.container
        isWrong -> TetradTheme.colors.danger.container
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isMatched -> TetradTheme.colors.success.base
        isWrong -> TetradTheme.colors.danger.base
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(MaterialTheme.shapes.small)
            .background(bgColor)
            .border(2.dp, borderColor, MaterialTheme.shapes.small)
            .then(
                if (!isMatched) Modifier.clickable {
                    if (isSelected) return@clickable
                    onClick(false)
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isMatched) {
            Text("✓", fontSize = 16.sp, color = TetradTheme.colors.success.base)
        } else {
            Text(
                tile.text,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun MatchScreen(
    deckId: String,
    viewModel: HomeViewModel,
    onBackClick: () -> Unit,
    onFinished: (seconds: Int, isNewRecord: Boolean, bestSeconds: Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val cards = remember(uiState.cards, deckId) {
        uiState.cards.filter { it.deckId == deckId }.shuffled().take(10)
    }
    MatchContent(cards = cards, onBackClick = onBackClick, onFinished = onFinished)
}

@Composable
fun MatchContent(
    cards: List<uz.nodirbek.flashcardsapp.shared.model.Card>,
    onBackClick: () -> Unit,
    onFinished: (seconds: Int, isNewRecord: Boolean, bestSeconds: Int) -> Unit,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {

    if (cards.isEmpty()) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🎯", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text("Нет карточек", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(20.dp))
                TetradButton("Назад", onBackClick, Modifier.width(160.dp), variant = ButtonVariant.Primary, size = ButtonSize.Medium)
            }
        }
        return
    }

    val tiles = remember(cards) {
        val fronts = cards.map { MatchTile(it.id, it.front, isFront = true) }
        val backs = cards.map { MatchTile(it.id, it.back, isFront = false) }
        fronts + backs.shuffled()
    }

    var selectedId by remember { mutableStateOf<String?>(null) }
    var selectedFront by remember { mutableStateOf<Boolean?>(null) }
    var matched by remember { mutableStateOf(emptySet<String>()) }
    var wrongIds by remember { mutableStateOf(emptySet<String>()) }
    var elapsedSeconds by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }

    // Timer
    LaunchedEffect(done) {
        if (!done) {
            while (true) {
                delay(1000)
                elapsedSeconds++
            }
        }
    }

    // Wrong flash reset
    LaunchedEffect(wrongIds) {
        if (wrongIds.isNotEmpty()) {
            delay(600)
            wrongIds = emptySet()
            selectedId = null
            selectedFront = null
        }
    }

    // Done check
    LaunchedEffect(matched) {
        if (matched.size == cards.size) {
            done = true
            onFinished(elapsedSeconds, false, elapsedSeconds)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) { Icon(Icons.Default.Close, null, tint = MaterialTheme.colorScheme.onSurface) }
                        Text("Совпадение", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        val mins = elapsedSeconds / 60
                        val secs = elapsedSeconds % 60
                        Box(
                            Modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), MaterialTheme.shapes.small)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "$mins:${secs.toString().padStart(2, '0')}",
                                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    LinearProgressIndicator(
                        progress = if (cards.isNotEmpty()) matched.size.toFloat() / cards.size else 0f,
                        modifier = Modifier.fillMaxWidth(),
                        color = TetradTheme.colors.success.base, trackColor = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    ) { padding ->
        val fronts = remember(tiles) { tiles.filter { it.isFront } }
        val backs = remember(tiles) { tiles.filter { !it.isFront }.shuffled() }

        Row(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left column: words (fronts)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fronts.forEach { tile ->
                    MatchTileBox(tile, matched, selectedId, selectedFront, wrongIds) { selected ->
                        if (selected) {
                            selectedId = tile.id
                            selectedFront = tile.isFront
                        } else {
                            val prevId = selectedId
                            val prevFront = selectedFront
                            if (prevId == null) {
                                selectedId = tile.id
                                selectedFront = tile.isFront
                            } else {
                                if (prevId == tile.id && prevFront != tile.isFront) {
                                    matched = matched + tile.id
                                    selectedId = null
                                    selectedFront = null
                                } else {
                                    wrongIds = setOf(prevId, tile.id)
                                    selectedId = tile.id
                                    selectedFront = tile.isFront
                                }
                            }
                        }
                    }
                }
            }

            // Right column: translations (backs)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                backs.forEach { tile ->
                    MatchTileBox(tile, matched, selectedId, selectedFront, wrongIds) { selected ->
                        if (selected) {
                            selectedId = tile.id
                            selectedFront = tile.isFront
                        } else {
                            val prevId = selectedId
                            val prevFront = selectedFront
                            if (prevId == null) {
                                selectedId = tile.id
                                selectedFront = tile.isFront
                            } else {
                                if (prevId == tile.id && prevFront != tile.isFront) {
                                    matched = matched + tile.id
                                    selectedId = null
                                    selectedFront = null
                                } else {
                                    wrongIds = setOf(prevId, tile.id)
                                    selectedId = tile.id
                                    selectedFront = tile.isFront
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
