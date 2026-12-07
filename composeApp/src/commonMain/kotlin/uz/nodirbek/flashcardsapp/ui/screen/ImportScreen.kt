package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.analytics.AnalyticsEvents
import uz.nodirbek.flashcardsapp.composeapp.generated.resources.*
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.Delimiter
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.Script
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.SkipReason
import uz.nodirbek.flashcardsapp.shared.data.transfer.DeckTransferRepository
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckFile
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckParseException
import uz.nodirbek.flashcardsapp.shared.data.transfer.FdeckVersionException
import uz.nodirbek.flashcardsapp.shared.model.Card
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase
import uz.nodirbek.flashcardsapp.ui.components.BackHandler
import uz.nodirbek.flashcardsapp.ui.components.FileImportOutcome
import uz.nodirbek.flashcardsapp.ui.components.HtmlText
import uz.nodirbek.flashcardsapp.ui.components.PhotoTextOutcome
import uz.nodirbek.flashcardsapp.ui.components.PressButton
import uz.nodirbek.flashcardsapp.ui.components.SharedTextInbox
import uz.nodirbek.flashcardsapp.ui.components.UnifiedAppBar
import uz.nodirbek.flashcardsapp.ui.components.rememberFileImportLauncher
import uz.nodirbek.flashcardsapp.ui.components.rememberPhotoTextRecognizer
import uz.nodirbek.flashcardsapp.ui.state.DeckWithStats
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

// ─────────────────────────────────────────────────────────────────────────────
// Модель состояния
// ─────────────────────────────────────────────────────────────────────────────

private enum class ImportSource(val analytics: String) {
    TEXT("text"), CSV("csv"), ANKI("anki"), SHARE("share"), PHOTO("photo")
}

/** Редактируемая строка предпросмотра. */
private data class DraftRow(val id: Int, val lineNumber: Int, val front: String, val back: String) {
    val isValid get() = front.isNotBlank() && back.isNotBlank()
}

private data class Draft(
    val source: ImportSource,
    /** Исходный текст — для перепарсинга при смене разделителя. null для Anki. */
    val rawText: String?,
    val suggestedDeckName: String,
    val delimiter: Delimiter = Delimiter.AUTO,
    val rows: List<DraftRow> = emptyList(),
    val skipped: List<CsvImportParser.SkippedLine> = emptyList(),
    val frontScript: Script? = null,
    val backScript: Script? = null,
    val looksSwapped: Boolean = false,
    val swapHintDismissed: Boolean = false,
) {
    val validRows get() = rows.filter { it.isValid }
    /** Пропущено разбором + строки, оставшиеся незаполненными. */
    val skippedCount get() = skipped.size + rows.size - validRows.size
}

private sealed interface DeckTarget {
    data class New(val name: String) : DeckTarget
    data class Existing(val deckId: String) : DeckTarget
}

private data class ImportResult(
    val deckId: String,
    val added: Int,
    val skipped: Int,
    val duplicates: Int,
    val cardIds: List<String>,
    val createdDeckIds: List<String>,
)

private sealed interface ImportStep {
    data object Source : ImportStep
    data class Preview(val draft: Draft) : ImportStep
    data class FdeckPreview(val file: FdeckFile) : ImportStep
    data class ChooseDeck(val draft: Draft) : ImportStep
    data class Done(val result: ImportResult) : ImportStep
}

private val ImportStep.index: Int
    get() = when (this) {
        ImportStep.Source -> 1
        is ImportStep.Preview, is ImportStep.FdeckPreview -> 2
        is ImportStep.ChooseDeck, is ImportStep.Done -> 3
    }

private var rowIdSeq = 0

private fun Draft.reparsed(delimiter: Delimiter): Draft {
    val text = rawText ?: return this
    val r = CsvImportParser.parse(text, delimiter)
    return copy(
        delimiter = delimiter,
        rows = r.rows.map { DraftRow(++rowIdSeq, it.lineNumber, it.front, it.back) },
        skipped = r.skipped,
        frontScript = r.frontScript,
        backScript = r.backScript,
        looksSwapped = r.looksSwapped,
    )
}

private fun Draft.swapped(): Draft = copy(
    rows = rows.map { it.copy(front = it.back, back = it.front) },
    frontScript = backScript,
    backScript = frontScript,
    looksSwapped = false,
    swapHintDismissed = true,
)

private fun Script?.langLabel(): String = when (this) {
    Script.LATIN -> "EN"
    Script.CYRILLIC -> "RU"
    Script.OTHER, null -> "?"
}

private fun List<DraftRow>.duplicateIds(existingFronts: List<String>): Set<Int> =
    CsvImportParser.findDuplicates(map { CsvImportParser.Row(it.id, it.front, it.back) }, existingFronts)

private fun flatten(list: List<DeckWithStats>): List<DeckWithStats> =
    list.flatMap { listOf(it) + flatten(it.children) }

// ─────────────────────────────────────────────────────────────────────────────
// Экран
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalUuidApi::class)
@Composable
fun ImportScreen(
    viewModel: HomeViewModel,
    deckTransferRepository: DeckTransferRepository? = null,
    onCardsImported: (List<Card>) -> Unit,
    onBackClick: () -> Unit,
    onBrowseAnkiWeb: () -> Unit = {},
    onStudyDeck: (deckId: String) -> Unit = {},
    onOpenDeck: (deckId: String) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    val allDecks = remember(uiState.decks) { flatten(uiState.decks).distinctBy { it.deck.id } }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    var step by remember { mutableStateOf<ImportStep>(ImportStep.Source) }
    var pasteText by rememberSaveable { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf<DeckTarget?>(null) }
    var skipDuplicates by remember { mutableStateOf(true) }

    fun frontsOf(deckId: String) = uiState.cards.filter { it.deckId == deckId }.map { it.front }

    fun fail(message: String, reason: String) {
        errorMessage = message
        step = ImportStep.Source
        Analytics.log(AnalyticsEvents.IMPORT_FAILED, "reason" to reason)
    }

    fun showPreview(draft: Draft) {
        target = DeckTarget.New(draft.suggestedDeckName)
        step = ImportStep.Preview(draft)
        Analytics.log(
            AnalyticsEvents.IMPORT_PREVIEW_SHOWN, "source" to draft.source.analytics,
            "found" to draft.rows.size, "skipped" to draft.skipped.size
        )
    }

    /** Текст (файл, вставка, «Поделиться», фото) → предпросмотр или понятная ошибка. */
    suspend fun openText(content: String, source: ImportSource, fileName: String? = null) {
        errorMessage = null
        Analytics.log(AnalyticsEvents.IMPORT_STARTED, "source" to source.analytics)
        val firstLine = content.lineSequence().map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("<!--") }.orEmpty()
        if (firstLine.startsWith("# ")) {
            if (deckTransferRepository == null) {
                fail(getString(Res.string.import_error_md_unsupported), "md_unsupported"); return
            }
            try {
                val file = deckTransferRepository.parse(content)
                step = ImportStep.FdeckPreview(file)
                Analytics.log(
                    AnalyticsEvents.IMPORT_PREVIEW_SHOWN, "source" to "fdeck",
                    "found" to file.deck.cards.size + file.deck.subRows.sumOf { it.cards.size }, "skipped" to 0
                )
            } catch (e: FdeckVersionException) {
                fail(getString(Res.string.import_error_newer_version), "md_newer_version")
            } catch (e: FdeckParseException) {
                fail(getString(Res.string.import_error_generic, e.message ?: ""), "md_parse")
            }
            return
        }
        if (CsvImportParser.parse(content).tooLarge) {
            fail(getString(Res.string.import_error_too_large, CsvImportParser.MAX_LINES), "too_large"); return
        }
        val name = fileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: getString(Res.string.import_default_deck_name, RateCardUseCase.getTodayDate())
        val draft = Draft(source = source, rawText = content, suggestedDeckName = name).reparsed(Delimiter.AUTO)
        if (draft.rows.isEmpty()) fail(getString(Res.string.import_error_no_pairs), "no_pairs")
        else showPreview(draft)
    }

    val fileLauncher = rememberFileImportLauncher { outcome ->
        isLoading = false
        scope.launch {
            when (outcome) {
                is FileImportOutcome.PlainText -> openText(outcome.content, ImportSource.CSV, outcome.fileName)
                is FileImportOutcome.Anki -> {
                    errorMessage = null
                    Analytics.log(AnalyticsEvents.IMPORT_STARTED, "source" to "anki")
                    val rows = outcome.result.cards.mapIndexed { i, c -> DraftRow(++rowIdSeq, i + 1, c.front, c.back) }
                    if (rows.isEmpty()) {
                        fail(getString(Res.string.import_error_no_pairs), "anki_empty")
                    } else {
                        showPreview(
                            Draft(
                                source = ImportSource.ANKI, rawText = null,
                                suggestedDeckName = outcome.result.deckName, rows = rows,
                                frontScript = CsvImportParser.scriptOf(rows.joinToString(" ") { it.front }),
                                backScript = CsvImportParser.scriptOf(rows.joinToString(" ") { it.back }),
                            )
                        )
                    }
                }
                is FileImportOutcome.Error -> fail(outcome.message, "file_error")
            }
        }
    }

    val photoRecognizer = rememberPhotoTextRecognizer { outcome ->
        scope.launch {
            when (outcome) {
                is PhotoTextOutcome.Text -> openText(outcome.content, ImportSource.PHOTO)
                is PhotoTextOutcome.Error -> fail(outcome.message, "photo_error")
            }
        }
    }

    // Текст, присланный через «Поделиться», — сразу в предпросмотр.
    val shared by SharedTextInbox.pending.collectAsState()
    LaunchedEffect(shared) {
        if (shared != null) SharedTextInbox.consume()?.let { openText(it, ImportSource.SHARE) }
    }

    // Автопроверка буфера обмена при открытии экрана.
    var clipboardHasList by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val text = clipboard.getText()?.text.orEmpty()
        clipboardHasList = text.isNotBlank() && CsvImportParser.parse(text).rows.size >= 2
    }

    fun goBack() {
        when (val s = step) {
            ImportStep.Source, is ImportStep.Done -> onBackClick()
            is ImportStep.Preview, is ImportStep.FdeckPreview -> step = ImportStep.Source
            is ImportStep.ChooseDeck -> step = ImportStep.Preview(s.draft)
        }
    }
    // Жест «назад» внутри сценария возвращает на предыдущий шаг, не теряя введённого.
    BackHandler(enabled = step !is ImportStep.Source && step !is ImportStep.Done) { goBack() }

    fun finish(result: ImportResult, source: String) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        Analytics.log(AnalyticsEvents.IMPORT_CONFIRMED, "source" to source, "cards" to result.added)
        Analytics.log(AnalyticsEvents.DECK_IMPORTED, "source" to source, "cards" to result.added)
        step = ImportStep.Done(result)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val job = launch {
                val r = snackbar.showSnackbar(
                    message = getString(Res.string.import_snackbar_added, result.added),
                    actionLabel = getString(Res.string.import_undo),
                    duration = SnackbarDuration.Indefinite
                )
                if (r == SnackbarResult.ActionPerformed) {
                    viewModel.undoImport(result.cardIds, result.createdDeckIds)
                    Analytics.log(AnalyticsEvents.IMPORT_UNDONE, "source" to source, "cards" to result.added)
                    step = ImportStep.Source
                    snackbar.showSnackbar(getString(Res.string.import_undone))
                }
            }
            delay(7000)
            if (job.isActive && step is ImportStep.Done) snackbar.currentSnackbarData?.dismiss()
        }
    }

    fun confirmImport(draft: Draft) {
        val t = target ?: return
        val valid = draft.validRows
        val dupes = valid.duplicateIds((t as? DeckTarget.Existing)?.let { frontsOf(it.deckId) } ?: emptyList())
        val toAdd = if (skipDuplicates) valid.filter { it.id !in dupes } else valid
        val createdDeckIds = mutableListOf<String>()
        val deckId = when (t) {
            is DeckTarget.Existing -> t.deckId
            is DeckTarget.New -> Uuid.random().toString().also {
                viewModel.addDeckWithId(it, t.name.trim())
                createdDeckIds += it
            }
        }
        val today = RateCardUseCase.getTodayDate()
        val now = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
        val cards = toAdd.map {
            Card(
                id = Uuid.random().toString(), front = it.front.trim(), back = it.back.trim(),
                deckId = deckId, dueDate = today, createdAt = now
            )
        }
        onCardsImported(cards)
        val dupCount = valid.size - toAdd.size
        finish(
            ImportResult(
                deckId = deckId, added = cards.size, skipped = draft.skippedCount + dupCount,
                duplicates = dupCount, cardIds = cards.map { it.id }, createdDeckIds = createdDeckIds
            ),
            draft.source.analytics
        )
    }

    fun confirmFdeck(file: FdeckFile) {
        val repo = deckTransferRepository ?: return
        scope.launch {
            isLoading = true
            try {
                val courseId = repo.importDeck(file)
                val total = file.deck.cards.size + file.deck.subRows.sumOf { it.cards.size }
                finish(ImportResult(courseId, total, 0, 0, emptyList(), listOf(courseId)), "fdeck")
            } catch (e: Exception) {
                fail(getString(Res.string.import_error_generic, e.message ?: ""), "fdeck_import")
            }
            isLoading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            UnifiedAppBar(
                title = stringResource(Res.string.import_title),
                onBackClick = ::goBack,
                showBackButton = true,
                showDivider = true,
                showProgressBar = step !is ImportStep.Done,
                progressValue = step.index / 3f
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = step,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentKey = { it::class },
            transitionSpec = {
                val forward = targetState.index >= initialState.index
                (slideInHorizontally { if (forward) it / 4 else -it / 4 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 4 else it / 4 } + fadeOut())
            },
            label = "import_step"
        ) { s ->
            when (s) {
                ImportStep.Source -> SourceStep(
                    pasteText = pasteText,
                    onPasteChange = { pasteText = it },
                    clipboardHasList = clipboardHasList,
                    errorMessage = errorMessage,
                    isLoading = isLoading,
                    photoAvailable = photoRecognizer.isAvailable,
                    onCheckPaste = { scope.launch { openText(pasteText, ImportSource.TEXT) } },
                    onPasteFromClipboard = {
                        val text = clipboard.getText()?.text.orEmpty()
                        scope.launch {
                            if (text.isBlank()) snackbar.showSnackbar(getString(Res.string.import_clipboard_empty))
                            else { pasteText = text; openText(text, ImportSource.TEXT) }
                        }
                    },
                    onPickFile = { errorMessage = null; isLoading = true; fileLauncher.launch() },
                    onPhoto = {
                        if (photoRecognizer.isAvailable) photoRecognizer.launch()
                        else scope.launch { snackbar.showSnackbar(getString(Res.string.import_photo_soon_message)) }
                    },
                    onBrowseAnkiWeb = onBrowseAnkiWeb,
                    onCopyExample = { example ->
                        clipboard.setText(AnnotatedString(example))
                        scope.launch { snackbar.showSnackbar(getString(Res.string.import_help_copied)) }
                    },
                )
                is ImportStep.Preview -> PreviewStep(
                    draft = s.draft,
                    onDraftChange = { step = ImportStep.Preview(it) },
                    onNext = { step = ImportStep.ChooseDeck(s.draft) },
                )
                is ImportStep.FdeckPreview -> FdeckStep(
                    file = s.file,
                    isLoading = isLoading,
                    onImport = { confirmFdeck(s.file) },
                    onCancel = { step = ImportStep.Source },
                )
                is ImportStep.ChooseDeck -> DeckStep(
                    draft = s.draft,
                    decks = allDecks,
                    target = target ?: DeckTarget.New(s.draft.suggestedDeckName),
                    onTargetChange = { target = it },
                    frontsOf = ::frontsOf,
                    skipDuplicates = skipDuplicates,
                    onSkipDuplicatesChange = { skipDuplicates = it },
                    onImport = { confirmImport(s.draft) },
                )
                is ImportStep.Done -> DoneStep(
                    result = s.result,
                    onStudy = { onStudyDeck(s.result.deckId) },
                    onOpenDeck = { onOpenDeck(s.result.deckId) },
                    onFinish = onBackClick,
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Шаг 1 — источник
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SourceStep(
    pasteText: String,
    onPasteChange: (String) -> Unit,
    clipboardHasList: Boolean,
    errorMessage: String?,
    isLoading: Boolean,
    photoAvailable: Boolean,
    onCheckPaste: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onPickFile: () -> Unit,
    onPhoto: () -> Unit,
    onBrowseAnkiWeb: () -> Unit,
    onCopyExample: (String) -> Unit,
) {
    var helpOpen by rememberSaveable { mutableStateOf(false) }
    val example = stringResource(Res.string.import_help_example)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { StepHeader(1, stringResource(Res.string.import_step_source)) }

        if (errorMessage != null) {
            item { ErrorCard(errorMessage, onPickFile) }
        }

        if (clipboardHasList) {
            item {
                Banner(
                    icon = Icons.Outlined.ContentPaste,
                    text = stringResource(Res.string.import_clipboard_found),
                    action = stringResource(Res.string.import_paste_check),
                    onAction = onPasteFromClipboard
                )
            }
        }

        // Главный путь — вставка текста.
        item {
            SectionCard(highlighted = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Outlined.ContentPaste)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(Res.string.import_source_paste), style = titleStyle())
                        Text(stringResource(Res.string.import_source_paste_hint), style = hintStyle())
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = onPasteChange,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 240.dp),
                    placeholder = { Text(stringResource(Res.string.import_paste_placeholder)) },
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = stringResource(Res.string.import_paste_from_clipboard),
                        icon = Icons.Outlined.ContentPaste,
                        onClick = onPasteFromClipboard,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryButton(
                        text = stringResource(Res.string.import_paste_check),
                        onClick = onCheckPaste,
                        enabled = pasteText.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SourceTile(
                icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
                title = stringResource(Res.string.import_source_file),
                hint = if (isLoading) stringResource(Res.string.import_loading) else stringResource(Res.string.import_source_file_hint),
                enabled = !isLoading,
                trailing = { if (isLoading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) },
                onClick = onPickFile
            )
        }

        item {
            SourceTile(
                icon = Icons.Outlined.PhotoCamera,
                title = stringResource(Res.string.import_source_photo),
                hint = stringResource(Res.string.import_source_photo_hint),
                trailing = { if (!photoAvailable) Chip(stringResource(Res.string.import_soon)) },
                onClick = onPhoto
            )
        }

        item {
            TextButton(onClick = onBrowseAnkiWeb, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.import_source_ankiweb), fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            SectionCard {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Button) { helpOpen = !helpOpen },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.import_help_title), style = titleStyle(), modifier = Modifier.weight(1f))
                    Icon(if (helpOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
                }
                AnimatedVisibility(helpOpen) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(Res.string.import_help_body), style = hintStyle())
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp)
                        ) {
                            Text(example, fontFamily = OutfitFamily, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton(
                            text = stringResource(Res.string.import_help_copy),
                            icon = Icons.Outlined.ContentCopy,
                            onClick = { onCopyExample(example) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Шаг 2 — предпросмотр
// ─────────────────────────────────────────────────────────────────────────────

private const val PREVIEW_COUNT = 5

@Composable
private fun PreviewStep(draft: Draft, onDraftChange: (Draft) -> Unit, onNext: () -> Unit) {
    var showAll by remember { mutableStateOf(false) }
    var skippedOpen by remember { mutableStateOf(false) }
    var advancedOpen by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<Int?>(null) }
    val validCount = draft.validRows.size
    val visibleRows = if (showAll) draft.rows else draft.rows.take(PREVIEW_COUNT)

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                StepHeader(2, stringResource(Res.string.import_step_preview))
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.import_found_skipped, validCount, draft.skippedCount),
                        style = hintStyle(), modifier = Modifier.weight(1f)
                    )
                    Chip(stringResource(Res.string.import_detected_langs, draft.frontScript.langLabel(), draft.backScript.langLabel()))
                }
            }

            if (draft.looksSwapped && !draft.swapHintDismissed) {
                item {
                    Banner(
                        icon = Icons.Outlined.SwapHoriz,
                        text = stringResource(Res.string.import_swap_question),
                        action = stringResource(Res.string.import_swap_yes),
                        onAction = { onDraftChange(draft.swapped()) },
                        secondaryAction = stringResource(Res.string.import_swap_no),
                        onSecondaryAction = { onDraftChange(draft.copy(swapHintDismissed = true)) }
                    )
                }
            }

            items(visibleRows, key = { it.id }) { row ->
                EditableRow(
                    row = row,
                    editing = editingId == row.id,
                    onEdit = { editingId = if (editingId == row.id) null else row.id },
                    onChange = { updated -> onDraftChange(draft.copy(rows = draft.rows.map { if (it.id == row.id) updated else it })) },
                    onDelete = { onDraftChange(draft.copy(rows = draft.rows.filterNot { it.id == row.id })) },
                )
            }

            if (draft.rows.size > PREVIEW_COUNT) {
                item {
                    TextButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(
                            if (showAll) stringResource(Res.string.import_show_less)
                            else stringResource(Res.string.import_show_all, draft.rows.size),
                            fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (draft.skipped.isNotEmpty()) {
                item {
                    ExpandableHeader(
                        title = stringResource(Res.string.import_skipped_title) + " · ${draft.skipped.size}",
                        open = skippedOpen,
                        onToggle = { skippedOpen = !skippedOpen },
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                if (skippedOpen) {
                    items(draft.skipped, key = { "s${it.lineNumber}" }) { line ->
                        SkippedLineRow(line) {
                            // «Исправить»: строка становится редактируемой, исходный текст — в поле «Слово».
                            val newRow = DraftRow(++rowIdSeq, line.lineNumber, line.raw, "")
                            onDraftChange(draft.copy(rows = listOf(newRow) + draft.rows, skipped = draft.skipped - line))
                            editingId = newRow.id
                        }
                    }
                }
            }

            item {
                ExpandableHeader(
                    title = stringResource(Res.string.import_advanced),
                    open = advancedOpen,
                    onToggle = { advancedOpen = !advancedOpen }
                )
                AnimatedVisibility(advancedOpen) {
                    Column(Modifier.padding(top = 8.dp)) {
                        if (draft.rawText != null) {
                            Text(stringResource(Res.string.import_delimiter), style = hintStyle())
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Delimiter.entries.forEach { d ->
                                    FilterChip(
                                        selected = draft.delimiter == d,
                                        onClick = { onDraftChange(draft.reparsed(d)) },
                                        label = { Text(d.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        SecondaryButton(
                            text = stringResource(Res.string.import_swap_sides),
                            icon = Icons.Outlined.SwapHoriz,
                            onClick = { onDraftChange(draft.swapped()) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        BottomBar {
            PrimaryButton(
                text = stringResource(Res.string.import_next),
                onClick = onNext,
                enabled = validCount > 0,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditableRow(
    row: DraftRow,
    editing: Boolean,
    onEdit: () -> Unit,
    onChange: (DraftRow) -> Unit,
    onDelete: () -> Unit,
) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            if (v == SwipeToDismissBoxValue.EndToStart) { currentOnDelete(); true } else false
        }
    )
    val deleteLabel = stringResource(Res.string.import_delete_row)
    val editLabel = stringResource(Res.string.import_edit_row)
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    ) {
        val invalid = !row.isValid
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.5.dp,
                    if (invalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(12.dp)
                )
                .clickable(onClickLabel = editLabel, role = Role.Button, onClick = onEdit)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (editing) {
                OutlinedTextField(
                    value = row.front, onValueChange = { onChange(row.copy(front = it)) },
                    label = { Text(stringResource(Res.string.import_front)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, isError = row.front.isBlank()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = row.back, onValueChange = { onChange(row.copy(back = it)) },
                    label = { Text(stringResource(Res.string.import_back)) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, isError = row.back.isBlank()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = deleteLabel, tint = MaterialTheme.colorScheme.error)
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Check, contentDescription = editLabel, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        HtmlText(
                            row.front.ifBlank { "—" },
                            fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface, maxLines = 2
                        )
                        HtmlText(
                            row.back.ifBlank { "—" },
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
                        )
                    }
                    if (invalid) {
                        Icon(
                            Icons.Outlined.ErrorOutline,
                            contentDescription = stringResource(Res.string.import_row_invalid),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SkippedLineRow(line: CsvImportParser.SkippedLine, onFix: () -> Unit) {
    val reason = when (line.reason) {
        SkipReason.NO_SEPARATOR -> stringResource(Res.string.import_skip_no_separator)
        SkipReason.EMPTY_SIDE -> stringResource(Res.string.import_skip_empty_side)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(line.raw, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(Res.string.import_skipped_line, line.lineNumber, reason), style = hintStyle())
        }
        TextButton(onClick = onFix, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(Res.string.import_skipped_fix))
        }
    }
}

@Composable
private fun FdeckStep(file: FdeckFile, isLoading: Boolean, onImport: () -> Unit, onCancel: () -> Unit) {
    val total = file.deck.cards.size + file.deck.subRows.sumOf { it.cards.size }
    val themes = file.deck.subRows.size
    val sample = (file.deck.cards + file.deck.subRows.flatMap { it.cards }).take(PREVIEW_COUNT)
    val themesText = pluralStringResource(Res.plurals.import_themes, themes, themes)
    val cardsText = pluralStringResource(Res.plurals.import_cards, total, total)
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                StepHeader(2, stringResource(Res.string.import_fdeck_found))
                Spacer(Modifier.height(8.dp))
                Text(
                    file.deck.name, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(if (themes > 0) "$themesText · $cardsText" else cardsText, style = hintStyle())
            }
            items(sample) { c -> StaticRow(c.front, c.back) }
        }
        BottomBar {
            PrimaryButton(
                text = pluralStringResource(Res.plurals.import_button, total, total),
                onClick = onImport, loading = isLoading,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            SecondaryButton(text = stringResource(Res.string.import_back_action), onClick = onCancel, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Шаг 3 — колода
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DeckStep(
    draft: Draft,
    decks: List<DeckWithStats>,
    target: DeckTarget,
    onTargetChange: (DeckTarget) -> Unit,
    frontsOf: (String) -> List<String>,
    skipDuplicates: Boolean,
    onSkipDuplicatesChange: (Boolean) -> Unit,
    onImport: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf((target as? DeckTarget.New)?.name ?: draft.suggestedDeckName) }
    val filtered = remember(decks, query) {
        if (query.isBlank()) decks else decks.filter { it.deck.name.contains(query.trim(), ignoreCase = true) }
    }
    val valid = draft.validRows
    val dupeCount = remember(target, valid) {
        valid.duplicateIds((target as? DeckTarget.Existing)?.let { frontsOf(it.deckId) } ?: emptyList()).size
    }
    val importCount = if (skipDuplicates) valid.size - dupeCount else valid.size
    val canImport = importCount > 0 && (target !is DeckTarget.New || target.name.isNotBlank())

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { StepHeader(3, stringResource(Res.string.import_step_deck)) }

            item {
                val selected = target is DeckTarget.New
                SelectableCard(selected = selected, onClick = { onTargetChange(DeckTarget.New(newName)) }) {
                    Text(stringResource(Res.string.import_new_deck), style = titleStyle())
                    if (selected) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it; onTargetChange(DeckTarget.New(it)) },
                            label = { Text(stringResource(Res.string.import_new_deck_name)) },
                            singleLine = true,
                            isError = newName.isBlank(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (decks.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(Res.string.import_existing_deck), style = hintStyle())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        placeholder = { Text(stringResource(Res.string.import_search_decks)) },
                        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)
                    )
                }
                if (filtered.isEmpty()) {
                    item { Text(stringResource(Res.string.import_no_decks_found), style = hintStyle(), modifier = Modifier.padding(8.dp)) }
                }
                items(filtered, key = { it.deck.id }) { d ->
                    val selected = (target as? DeckTarget.Existing)?.deckId == d.deck.id
                    SelectableCard(selected = selected, onClick = { onTargetChange(DeckTarget.Existing(d.deck.id)) }) {
                        Text(d.deck.name, style = titleStyle(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(pluralStringResource(Res.plurals.import_cards, d.totalCards, d.totalCards), style = hintStyle())
                    }
                }
            }
        }

        BottomBar {
            if (dupeCount > 0) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clickable(role = Role.Switch) { onSkipDuplicatesChange(!skipDuplicates) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(Res.string.import_skip_duplicates) + " · $dupeCount",
                        style = titleStyle(), modifier = Modifier.weight(1f)
                    )
                    Switch(checked = skipDuplicates, onCheckedChange = onSkipDuplicatesChange)
                }
                Spacer(Modifier.height(8.dp))
            }
            PrimaryButton(
                text = pluralStringResource(Res.plurals.import_button, importCount, importCount),
                onClick = onImport, enabled = canImport, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Итог
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DoneStep(result: ImportResult, onStudy: () -> Unit, onOpenDeck: () -> Unit, onFinish: () -> Unit) {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(112.dp).scale(scale.value).clip(CircleShape).background(FdGreen.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FdGreen, modifier = Modifier.size(72.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(Res.string.import_done_title), fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(stringResource(Res.string.import_done_summary, result.added, result.skipped), style = hintStyle())
        if (result.duplicates > 0) {
            Text(stringResource(Res.string.import_done_dupes, result.duplicates), style = hintStyle())
        }
        Spacer(Modifier.height(32.dp))
        PrimaryButton(text = stringResource(Res.string.import_study_now), onClick = onStudy, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        SecondaryButton(text = stringResource(Res.string.import_open_deck), onClick = onOpenDeck, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = onFinish, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(Res.string.import_finish), fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Общие элементы
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun titleStyle() = MaterialTheme.typography.titleSmall.copy(
    fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
)

@Composable
private fun hintStyle() = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun StepHeader(index: Int, title: String) {
    Column {
        Text(stringResource(Res.string.import_step, index, 3), style = hintStyle())
        Text(
            title, fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SectionCard(highlighted: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                1.5.dp,
                if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
private fun SelectableCard(selected: Boolean, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                if (selected) 2.dp else 1.5.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(12.dp)
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), content = content)
        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun SourceTile(
    icon: ImageVector,
    title: String,
    hint: String,
    enabled: Boolean = true,
    trailing: @Composable () -> Unit = {},
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = titleStyle())
            Text(hint, style = hintStyle())
        }
        trailing()
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun Banner(
    icon: ImageVector,
    text: String,
    action: String,
    onAction: () -> Unit,
    secondaryAction: String? = null,
    onSecondaryAction: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.width(10.dp))
            Text(text, color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 14.sp, modifier = Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (secondaryAction != null) {
                TextButton(onClick = onSecondaryAction, modifier = Modifier.heightIn(min = 48.dp)) { Text(secondaryAction) }
            }
            TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(action, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String, onPickOther: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.import_error_title), fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(message, fontSize = 14.sp, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onPickOther, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.import_error_pick_other), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpandableHeader(
    title: String,
    open: Boolean,
    onToggle: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = titleStyle().copy(color = tint), modifier = Modifier.weight(1f))
        Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null, tint = tint)
    }
}

@Composable
private fun StaticRow(front: String, back: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        HtmlText(
            front, fontFamily = OutfitFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurface, maxLines = 2
        )
        HtmlText(back, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
    }
}

@Composable
private fun BottomBar(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background, shadowElevation = 8.dp) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), content = content)
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    PressButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
        // Тень — затемнённый primary темы, чтобы совпадать и с Dynamic Color.
        shadowColor = lerp(MaterialTheme.colorScheme.primary, Color.Black, 0.3f).let { if (enabled) it else it.copy(alpha = 0.3f) },
        shape = RoundedCornerShape(14.dp),
        enabled = enabled && !loading
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
        } else {
            Text(
                text, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    PressButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowColor = MaterialTheme.colorScheme.outline,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
