package uz.nodirbek.flashcardsapp.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.nodirbek.flashcardsapp.ui.components.NotificationPermissionState
import uz.nodirbek.flashcardsapp.ui.components.SnackbarData
import uz.nodirbek.flashcardsapp.ui.components.TimePickerDialog
import uz.nodirbek.flashcardsapp.ui.components.TopSnackbar
import uz.nodirbek.flashcardsapp.ui.components.rememberNotificationPermissionState
import uz.nodirbek.flashcardsapp.ui.components.rememberReminderScheduler
import uz.nodirbek.flashcardsapp.ui.components.rememberSnackbarState
import uz.nodirbek.flashcardsapp.ui.components.UnifiedAppBar
import uz.nodirbek.flashcardsapp.ui.theme.*
import uz.nodirbek.flashcardsapp.ui.viewmodel.HomeViewModel

private val TTS_LANGS = listOf(
    "en" to "English (US)",
    "en-gb" to "English (UK)",
    "ru" to "Русский",
    "de" to "Deutsch",
    "es" to "Espanol",
    "fr" to "Francais",
    "it" to "Italiano",
    "pt" to "Portugues",
    "zh" to "Zhongwen",
    "ja" to "Nihongo",
    "ko" to "Hangugeo",
    "ar" to "Al-Arabiyya",
    "tr" to "Turkce",
    "la" to "Latina"
)

@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    onBackClick: () -> Unit = {},
    onNavigateToDeleted: () -> Unit = {},
    onOpenDesignSystem: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val notificationScheduler = rememberReminderScheduler()
    var showResetConfirm by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val snackbar = rememberSnackbarState()
    val snackPrimary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()

    val permissionState = rememberNotificationPermissionState()
    val permissionGranted = permissionState.granted
    LaunchedEffect(permissionGranted) {
        if (permissionGranted && uiState.reminderEnabled) {
            notificationScheduler.scheduleReminder(uiState.reminderTime)
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.notebookBackground(),
        containerColor = Color.Transparent,
        topBar = {
            UnifiedAppBar(
                title = "Настройки",
                showBackButton = false,
                showDivider = true
            )
        }
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = uz.nodirbek.flashcardsapp.ui.navigation.bottomNavClearance())) {

            // ── ТЕМА ─────────────────────────────────────────────────────
            item {
                SectionLabel("ТЕМА")
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                ) {
                    listOf("light" to "Светлая", "dark" to "Тёмная", "system" to "Система").forEach { (value, label) ->
                        val sel = uiState.theme == value
                        Box(
                            Modifier.weight(1f)
                                .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { viewModel.setTheme(value) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (isDynamicColorSupported) {
                    Spacer(Modifier.height(10.dp))
                    SettingsGroup {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Цвета из обоев", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text("Material You: палитра под ваши обои", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                            }
                            Switch(
                                checked = uiState.dynamicColor,
                                onCheckedChange = { viewModel.setDynamicColor(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    }
                }
            }

            // ── ЕЖЕДНЕВНЫЕ ЛИМИТЫ ────────────────────────────────────────
            item {
                SectionLabel("ЕЖЕДНЕВНЫЕ ЛИМИТЫ")
                SettingsGroup {
                    NumberSettingRow(
                        label = "Новые карточки в день",
                        value = uiState.dailyNewLimit,
                        onCommit = { viewModel.setDailyNewLimit(it) }
                    )
                    Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                    NumberSettingRow(
                        label = "Повторения в день",
                        value = uiState.dailyReviewLimit,
                        onCommit = { viewModel.setDailyReviewLimit(it) }
                    )
                }
            }

            // ── НАПОМИНАНИЯ ──────────────────────────────────────────────
            item {
                SectionLabel("НАПОМИНАНИЯ")
                SettingsGroup {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Ежедневное напоминание", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Уведомление о времени повторения", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                        }
                        Switch(
                            checked = uiState.reminderEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.setReminderEnabled(enabled)
                                if (enabled) {
                                    if (permissionGranted) {
                                        notificationScheduler.scheduleReminder(uiState.reminderTime)
                                    } else {
                                        permissionState.request()
                                    }
                                } else {
                                    notificationScheduler.cancelReminder()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = TetradTheme.colors.success.base,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                    if (uiState.reminderEnabled) {
                        Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                        val timeParts = uiState.reminderTime.split(":").let {
                            if (it.size == 2) (it[0].toIntOrNull() ?: 9) to (it[1].toIntOrNull() ?: 0) else 9 to 0
                        }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Время", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                                    .clickable { showTimePicker = true }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🕐", fontSize = 18.sp)
                                Spacer(Modifier.width(10.dp))
                                Text(uiState.reminderTime, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (!permissionGranted) {
                                Spacer(Modifier.height(10.dp))
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .background(TetradTheme.colors.accent.container)
                                        .border(1.5.dp, TetradTheme.colors.accent.base.copy(alpha = 0.35f), MaterialTheme.shapes.small)
                                        .padding(12.dp)
                                ) {
                                    Text("⚠️ Уведомления не разрешены", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TetradTheme.colors.accent.base)
                                    Spacer(Modifier.height(6.dp))
                                    Box(
                                        Modifier.clip(MaterialTheme.shapes.small)
                                            .background(TetradTheme.colors.accent.base)
                                            .clickable { permissionState.request() }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text("Разрешить", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TetradTheme.colors.accent.onBase)
                                    }
                                }
                            } else {
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Check, null, tint = TetradTheme.colors.success.base, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Уведомления включены", fontSize = 12.sp, color = TetradTheme.colors.success.base)
                                }
                            }
                        }
                        if (showTimePicker) {
                            TimePickerDialog(
                                initialHour = timeParts.first,
                                initialMinute = timeParts.second,
                                onDismiss = { showTimePicker = false },
                                onConfirm = { h, m ->
                                    val newTime = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
                                    viewModel.setReminderTime(newTime)
                                    if (uiState.reminderEnabled && permissionGranted) {
                                        notificationScheduler.scheduleReminder(newTime)
                                    }
                                    showTimePicker = false
                                }
                            )
                        }
                    }
                }
            }

            // ── ОЗВУЧКА (TTS) ────────────────────────────────────────────
            item {
                SectionLabel("ОЗВУЧКА (TTS)")
                SettingsGroup {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text("Язык", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        TtsLangSelector(
                            selected = uiState.ttsLang,
                            onSelect = { viewModel.setTtsLang(it) }
                        )
                    }
                    Divider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        val speedLabel = if (uiState.ttsSpeed % 1f == 0f) "${uiState.ttsSpeed.toInt()}×" else "${uiState.ttsSpeed}×"
                        Text("Скорость $speedLabel", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = uiState.ttsSpeed,
                            onValueChange = { viewModel.setTtsSpeed(it) },
                            valueRange = 0.5f..2f,
                            steps = 5,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
            }

            // ── ДАННЫЕ ───────────────────────────────────────────────────
            item {
                SectionLabel("ДАННЫЕ")
                SettingsGroup {
                    val deletedCount = uiState.deletedDecks.size + uiState.deletedCardBatches.size
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(onClick = onNavigateToDeleted)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🗑️", fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Недавно удалённые", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(if (deletedCount > 0) "Колоды и юниты · $deletedCount" else "Пусто", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (deletedCount > 0) {
                            Box(
                                Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .background(TetradTheme.colors.danger.container)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("$deletedCount", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = TetradTheme.colors.danger.base)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.padding(horizontal = 14.dp)) {
                    Box(
                        Modifier.clip(MaterialTheme.shapes.small)
                            .background(TetradTheme.colors.danger.container)
                            .border(1.5.dp, TetradTheme.colors.danger.base.copy(alpha = 0.2f), MaterialTheme.shapes.small)
                            .clickable { showResetConfirm = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text("🗑  Сбросить прогресс", fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TetradTheme.colors.danger.base)
                    }
                }
            }

            // Privacy policy (обязательна для Google Play и App Store)
            item {
                val uriHandler = LocalUriHandler.current
                Spacer(Modifier.height(20.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Политика конфиденциальности",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // App version
            item {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(onClick = {}, onLongClick = onOpenDesignSystem),
                    contentAlignment = Alignment.Center
                ) {
                    Text("FlashCards App v2.0", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Сбросить прогресс?", fontFamily = OutfitFamily, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("Серия, XP, статистика и прогресс всех карточек будут удалены. Это действие необратимо.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetProgress()
                    showResetConfirm = false
                    scope.launch { snackbar.show(SnackbarData("Прогресс сброшен", icon = "🔄", color = snackPrimary)) }
                }) { Text("Сбросить", color = TetradTheme.colors.danger.base, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Отмена", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        )
    }

    TopSnackbar(data = snackbar.data)
    } // end outer Box
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
    ) { content() }
}

@Composable
private fun NumberSettingRow(label: String, value: Int, onCommit: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(label, fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { new ->
                text = new.filter { it.isDigit() }.take(3)
                text.toIntOrNull()?.let(onCommit)
            },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = LocalTextStyle.current.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontFamily = OutfitFamily,
                fontWeight = FontWeight.Bold
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun TtsLangSelector(selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                TTS_LANGS.firstOrNull { it.first == selected }?.second ?: selected,
                fontFamily = OutfitFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text("▾", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TTS_LANGS.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name, fontFamily = OutfitFamily, fontWeight = if (code == selected) FontWeight.Bold else FontWeight.Normal) },
                    onClick = {
                        onSelect(code)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** Политика конфиденциальности: docs/privacy-policy.html, опубликованная через GitHub Pages. */
const val PRIVACY_POLICY_URL = "https://tuychiyevnodirbek.github.io/FlashCardsApp/privacy-policy.html"
