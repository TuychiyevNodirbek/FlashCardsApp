package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.animation.core.animateFloatAsState
import uz.nodirbek.flashcardsapp.ui.designsystem.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.tts.rememberTtsManager
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel
import uz.nodirbek.flashcardsapp.ui.theme.LocalIsDarkTheme

private fun PagerState.offsetForPage(page: Int) =
    (currentPage - page) + currentPageOffsetFraction

private fun PagerState.startOffsetForPage(page: Int) =
    offsetForPage(page).coerceAtLeast(0f)

@Composable
fun FlashcardsScreen(
    deckId: String,
    viewModel: HomeViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val cards = remember(uiState.cards, deckId) { uiState.cards.filter { it.deckId == deckId } }
    FlashcardsContent(
        cards = cards,
        ttsLang = uiState.ttsLang,
        ttsSpeed = uiState.ttsSpeed,
        onDone = onBackClick,
        onBackClick = onBackClick
    )
}

@Composable
fun FlashcardsContent(
    cards: List<uz.nodirbek.flashcardsapp.shared.model.Card>,
    ttsLang: String = "en",
    ttsSpeed: Float = 1f,
    onDone: () -> Unit,
    onBackClick: () -> Unit,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val isDarkTheme = LocalIsDarkTheme.current
    val ttsManager = rememberTtsManager()
    DisposableEffect(Unit) { onDispose { ttsManager.shutdown() } }

    var displayCards by remember { mutableStateOf(cards.shuffled()) }
    val pagerState = rememberPagerState { displayCards.size }
    val coroutineScope = rememberCoroutineScope()
    val flippedPages = remember { mutableStateMapOf<Int, Boolean>() }

    val currentPage = pagerState.currentPage

    if (cards.isEmpty()) {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📋", fontSize = 48.sp)
                Spacer(Modifier.height(12.dp))
                Text("Нет карточек", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text("Добавьте карточки в колоду", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                TetradButton("Назад", onBackClick, Modifier.width(160.dp), variant = ButtonVariant.Primary, size = ButtonSize.Medium)
            }
        }
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (showTopBar) Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 0.dp) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            "Карточки ${currentPage + 1}/${displayCards.size}",
                            fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            Modifier
                                .clip(MaterialTheme.shapes.small)
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                .clickable {
                                    displayCards = cards.shuffled()
                                    coroutineScope.launch { pagerState.scrollToPage(0) }
                                    flippedPages.clear()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("🔀", fontSize = 14.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    LinearProgressIndicator(
                        progress = if (displayCards.isNotEmpty()) (currentPage + 1f) / displayCards.size else 0f,
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {

            // ── Pager ────────────────────────────────────────────
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(horizontal = 28.dp),
                pageSpacing = 14.dp,
            ) { page ->
                val card = displayCards[page]
                val isFlipped = flippedPages[page] ?: false
                val rotation by animateFloatAsState(
                    targetValue = if (isFlipped) 180f else 0f,
                    animationSpec = tween(420),
                    label = "flip_$page"
                )
                val startOffset = pagerState.startOffsetForPage(page)
                val blurRadius = (startOffset * 20f).coerceAtLeast(0.1f)

                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(vertical = 20.dp)
                        // Movie carousel effect
                        .graphicsLayer {
                            translationX = size.width * (startOffset * .99f)
                            alpha = (2f - startOffset) / 2f
                            val scale = 1f - (startOffset * .1f)
                            scaleX = scale
                            scaleY = scale
                        }
                        .blur(blurRadius.dp)
                        // Flip animation (separate layer)
                        .graphicsLayer {
                            rotationY = rotation
                            cameraDistance = 12f * density
                        }
                        .clickable { flippedPages[page] = !isFlipped }
                ) {
                    if (rotation <= 90f) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.large)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                Box(
                                    Modifier.clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("ЛИЦО", fontSize = 11.sp, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Spacer(Modifier.height(20.dp))
                                Text(card.front, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp,
                                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(20.dp))
                                TetradIconButton(
                                    icon = androidx.compose.material.icons.Icons.Default.PlayArrow,
                                    contentDescription = "Озвучить",
                                    onClick = { ttsManager.speak(card.front, ttsLang, ttsSpeed) },
                                    variant = ButtonVariant.Primary
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Нажмите для переворота", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            }
                        }
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(MaterialTheme.shapes.extraLarge)
                                .background(MaterialTheme.colorScheme.primary)
                                .graphicsLayer { rotationY = 180f },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                                Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f)).padding(horizontal = 12.dp, vertical = 4.dp)) {
                                    Text("ОБОРОТ", fontSize = 11.sp, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f))
                                }
                                Spacer(Modifier.height(20.dp))
                                Text(card.back, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp,
                                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }

            // ── Navigation ───────────────────────────────────────
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TetradButton("← Назад", {
                        if (currentPage > 0) {
                            coroutineScope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                        }
                    }, Modifier.weight(1f), variant = ButtonVariant.Secondary, enabled = currentPage > 0)
                PressButton(
                    onClick = {
                        if (currentPage < displayCards.size - 1) {
                            coroutineScope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                        } else {
                            onDone()
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowColor = TetradTheme.colors.primary.lip,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        if (currentPage < displayCards.size - 1) "Вперёд →" else "Готово",
                        fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

}
