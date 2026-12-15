package com.example.ui.components

import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.core.intents.SelectedFileInfo
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.PlannerTask
import com.example.ui.home.HomeSheet
import com.example.ui.home.HomeUiState
import com.example.ui.theme.ZiyaPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZiyaActiveSheetHost(
    uiState: HomeUiState,
    strings: ZiyaLocalizedStrings,
    onDismiss: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetMicAllowed: (Boolean) -> Unit,
    onSetCameraAllowed: (Boolean) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onClearNotifications: () -> Unit,
    onEmergencyStop: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenCameraCapture: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onPickGalleryImage: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onToggleStudyTimer: () -> Unit,
    onResetStudyTimer: () -> Unit,
    onAddMemory: (String) -> Unit,
    onEditMemory: (String, String) -> Unit = { _, _ -> },
    onDeleteMemory: (String) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onTranslate: (String) -> Unit = {},
    onGenerateDraft: (String) -> Unit = {},
    onAnalyzeImage: (String) -> Unit = {},
    onAskStudyHelper: (String) -> Unit = {},
    onGenerateStory: (String) -> Unit = {}
) {
    val activeSheet = uiState.activeSheet ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ZiyaPalette.NavySurface,
        contentColor = ZiyaPalette.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            when (activeSheet) {
                HomeSheet.PRIVACY -> PrivacySheetContent(
                    strings = strings,
                    uiState = uiState,
                    onSetMicAllowed = onSetMicAllowed,
                    onSetCameraAllowed = onSetCameraAllowed,
                    onSetMemoryEnabled = onSetMemoryEnabled,
                    onClearAllData = onClearAllData,
                    onEmergencyStop = onEmergencyStop
                )

                HomeSheet.NOTIFICATIONS -> NotificationsSheetContent(
                    strings = strings,
                    notifications = uiState.notifications,
                    onClear = onClearNotifications
                )

                HomeSheet.SETTINGS -> SettingsSheetContent(
                    strings = strings,
                    language = uiState.language,
                    onSetLanguage = onSetLanguage,
                    onOpenAndroidSettings = { onOpenSettingsAction(Settings.ACTION_SETTINGS) }
                )

                HomeSheet.STORIES -> StoriesSheetContent(
                    strings = strings,
                    language = uiState.language,
                    generatedStoryBody = uiState.generatedStoryBody,
                    isGeneratingStory = uiState.isGeneratingStory,
                    isSpeaking = uiState.isSpeaking,
                    onGenerateStory = onGenerateStory,
                    onSpeak = { storyText -> onSpeakText(storyText) },
                    onStopSpeaking = onStopSpeaking,
                    onCopy = onCopyText
                )

                HomeSheet.TRANSLATE -> TranslateSheetContent(
                    strings = strings,
                    translationResult = uiState.translationResult,
                    isTranslating = uiState.isTranslating,
                    onTranslate = onTranslate,
                    onSpeak = onSpeakText,
                    onCopy = onCopyText
                )

                HomeSheet.CALCULATOR -> CalculatorSheetContent(strings = strings)

                HomeSheet.PHONE_CONTROL -> PhoneControlSheetContent(
                    strings = strings,
                    onOpenYouTube = onOpenYouTube,
                    onOpenCamera = onOpenCameraCapture,
                    onOpenSettings = onOpenSettingsAction
                )

                HomeSheet.AI_IMAGE -> AiImageSheetContent(
                    strings = strings,
                    language = uiState.language,
                    selectedImageUri = uiState.selectedImageUri,
                    analysisResult = uiState.imageAnalysisResult,
                    isAnalyzing = uiState.isAnalyzingImage,
                    onPickReference = onPickGalleryImage,
                    onCapturePhoto = onOpenCameraCapture,
                    onAnalyzeOrBuildPrompt = onAnalyzeImage,
                    onCopy = onCopyText,
                    onSpeak = onSpeakText
                )

                HomeSheet.AI_WRITER -> AiWriterSheetContent(
                    strings = strings,
                    language = uiState.language,
                    generatedDraft = uiState.writerDraft,
                    isGenerating = uiState.isGeneratingDraft,
                    onGenerateDraft = onGenerateDraft,
                    onCopy = onCopyText,
                    onShare = onShareText
                )

                HomeSheet.STUDY_HELPER -> StudyHelperSheetContent(
                    strings = strings,
                    language = uiState.language,
                    secondsRemaining = uiState.studySecondsRemaining,
                    isRunning = uiState.isStudyTimerRunning,
                    studyAnswer = uiState.studyAnswer,
                    isGeneratingStudy = uiState.isGeneratingStudyAnswer,
                    memoryEnabled = uiState.memoryEnabled,
                    onToggle = onToggleStudyTimer,
                    onReset = onResetStudyTimer,
                    onAskStudyHelper = onAskStudyHelper,
                    onSaveToMemory = onAddMemory,
                    onCopy = onCopyText,
                    onSpeak = onSpeakText
                )

                HomeSheet.SMART_MEMORY -> SmartMemorySheetContent(
                    strings = strings,
                    memories = uiState.memories,
                    memoryEnabled = uiState.memoryEnabled,
                    onAddMemory = onAddMemory,
                    onEditMemory = onEditMemory,
                    onDeleteMemory = onDeleteMemory
                )

                HomeSheet.DAILY_PLANNER -> DailyPlannerSheetContent(
                    strings = strings,
                    tasks = uiState.tasks,
                    onAddTask = onAddTask,
                    onToggleTask = onToggleTask,
                    onDeleteTask = onDeleteTask
                )

                HomeSheet.MEDIA_PREVIEW -> MediaPreviewSheetContent(
                    strings = strings,
                    imageUri = uiState.selectedImageUri,
                    fileInfo = uiState.selectedFileInfo,
                    onClose = onDismiss
                )
            }
        }
    }
}

@Composable
private fun PrivacySheetContent(
    strings: ZiyaLocalizedStrings,
    uiState: HomeUiState,
    onSetMicAllowed: (Boolean) -> Unit,
    onSetCameraAllowed: (Boolean) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onEmergencyStop: () -> Unit
) {
    Text(
        text = strings.privacyTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.NeonCyan
    )
    Spacer(modifier = Modifier.height(14.dp))

    PrivacyToggleRow(
        title = strings.privacyMicToggle,
        subtitle = strings.privacyMicDesc,
        checked = uiState.micAllowed,
        onCheckedChange = onSetMicAllowed,
        tag = "privacy_mic_switch"
    )
    PrivacyToggleRow(
        title = strings.privacyCameraToggle,
        subtitle = strings.privacyCameraDesc,
        checked = uiState.cameraAllowed,
        onCheckedChange = onSetCameraAllowed,
        tag = "privacy_camera_switch"
    )
    PrivacyToggleRow(
        title = strings.privacyMemoryToggle,
        subtitle = strings.privacyMemoryDesc,
        checked = uiState.memoryEnabled,
        onCheckedChange = onSetMemoryEnabled,
        tag = "privacy_memory_switch"
    )

    Spacer(modifier = Modifier.height(14.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onClearAllData,
            modifier = Modifier
                .weight(1f)
                .testTag("privacy_clear_data_button"),
            border = BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.6f))
        ) {
            Text(
                text = strings.privacyClearData,
                style = MaterialTheme.typography.labelMedium,
                color = ZiyaPalette.AlertCoral
            )
        }
        Button(
            onClick = onEmergencyStop,
            colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.EmergencyRed),
            modifier = Modifier.testTag("sheet_emergency_stop_button")
        ) {
            Icon(Icons.Rounded.Stop, contentDescription = strings.emergencyStop, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = strings.emergencyStop, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = ZiyaPalette.TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = ZiyaPalette.TextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ZiyaPalette.NavyVoid,
                checkedTrackColor = ZiyaPalette.NeonCyan
            )
        )
    }
}

@Composable
private fun NotificationsSheetContent(
    strings: ZiyaLocalizedStrings,
    notifications: List<String>,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = strings.notificationsTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.NeonPurple
        )
        if (notifications.isNotEmpty()) {
            TextButton(onClick = onClear) {
                Text(strings.clearNotifications, color = ZiyaPalette.NeonCyan)
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    if (notifications.isEmpty()) {
        Text(
            text = strings.notificationsEmpty,
            style = MaterialTheme.typography.bodyMedium,
            color = ZiyaPalette.TextSecondary,
            modifier = Modifier.padding(vertical = 18.dp)
        )
    } else {
        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
            items(notifications) { entry ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ZiyaPalette.NavyElevated
                ) {
                    Text(
                        text = entry,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSheetContent(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpenAndroidSettings: () -> Unit
) {
    Text(
        text = strings.settingsTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.NeonCyan
    )
    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = strings.languageLabel,
        style = MaterialTheme.typography.titleSmall,
        color = ZiyaPalette.TextPrimary
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == language
            FilledTonalButton(
                onClick = { onSetLanguage(lang) },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (selected) ZiyaPalette.NeonCyan else ZiyaPalette.NavyElevated,
                    contentColor = if (selected) ZiyaPalette.NavyVoid else ZiyaPalette.TextPrimary
                ),
                modifier = Modifier.testTag("settings_lang_${lang.code}")
            ) {
                Text(text = lang.displayName, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ZiyaPalette.NavyElevated,
        border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = strings.aiEngineSectionTitle,
                style = MaterialTheme.typography.titleSmall,
                color = ZiyaPalette.NeonPurple
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.aiEngineReadySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ZiyaPalette.TextSecondary
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Button(
        onClick = onOpenAndroidSettings,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.ElectricBlue)
    ) {
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = strings.openDeviceSettings, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = strings.openDeviceSettings)
    }
}

@Composable
private fun StoriesSheetContent(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    generatedStoryBody: String,
    isGeneratingStory: Boolean,
    isSpeaking: Boolean,
    onGenerateStory: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopy: (String) -> Unit
) {
    val activeStory = generatedStoryBody.ifBlank { strings.storyBody }
    val topics = if (language == AppLanguage.BN) {
        listOf("মহাকাশ অভিযান", "নৈতিক শিক্ষা", "ভবিষ্যতের ঢাকা", "বন্ধুত্ব")
    } else {
        listOf("Space Odyssey", "Kindness & Wisdom", "Future City", "Science Adventure")
    }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = strings.storyTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.MagentaGlow
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            topics.forEach { topic ->
                OutlinedButton(
                    onClick = { onGenerateStory(topic) },
                    enabled = !isGeneratingStory,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(topic, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = ZiyaPalette.NavyElevated,
            border = BorderStroke(1.dp, ZiyaPalette.MagentaGlow.copy(alpha = 0.35f))
        ) {
            Text(
                text = activeStory,
                style = MaterialTheme.typography.bodyLarge,
                color = ZiyaPalette.TextPrimary,
                modifier = Modifier.padding(16.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { onGenerateStory("") },
                enabled = !isGeneratingStory,
                modifier = Modifier
                    .weight(1f)
                    .testTag("story_generate_button"),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = ZiyaPalette.NeonCyan.copy(alpha = 0.2f),
                    contentColor = ZiyaPalette.NeonCyan
                )
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isGeneratingStory) strings.statusThinking else strings.generateNewStoryLabel)
            }
            OutlinedButton(onClick = { onCopy(activeStory) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { if (isSpeaking) onStopSpeaking() else onSpeak(activeStory) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSpeaking) ZiyaPalette.EmergencyRed else ZiyaPalette.NeonPurple
            )
        ) {
            Icon(
                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                contentDescription = if (isSpeaking) strings.stopReading else strings.readAloud,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isSpeaking) strings.stopReading else strings.readAloud)
        }
    }
}

@Composable
private fun TranslateSheetContent(
    strings: ZiyaLocalizedStrings,
    translationResult: String,
    isTranslating: Boolean,
    onTranslate: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    val dictionary = remember {
        mapOf(
            "hello" to "হ্যালো / নমস্কার",
            "good morning" to "শুভ সকাল",
            "good evening" to "শুভ সন্ধ্যা",
            "thank you" to "ধন্যবাদ",
            "how are you" to "কেমন আছেন?",
            "i am fine" to "আমি ভালো আছি",
            "open camera" to "ক্যামেরা খোলো",
            "ধন্যবাদ" to "Thank you",
            "শুভ সকাল" to "Good morning",
            "কেমন আছেন" to "How are you?",
            "হ্যালো" to "Hello"
        )
    }
    var input by remember { mutableStateOf("") }
    var instantResult by remember { mutableStateOf("") }
    val output = translationResult.ifBlank { instantResult }

    Text(
        text = strings.translateTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.EmeraldOnline
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        placeholder = { Text(strings.translateInputHint, color = ZiyaPalette.TextMuted) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZiyaPalette.EmeraldOnline,
            unfocusedBorderColor = ZiyaPalette.GlassBorder
        )
    )
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Good morning", "Thank you", "How are you", "ধন্যবাদ").forEach { phrase ->
            OutlinedButton(
                onClick = {
                    input = phrase
                    instantResult = dictionary[phrase.lowercase()] ?: phrase
                },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(phrase, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Button(
        onClick = {
            val normalized = input.trim().lowercase()
            val quick = dictionary[normalized]
            if (quick != null) {
                instantResult = quick
            } else {
                onTranslate(input)
            }
        },
        enabled = !isTranslating && input.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.EmeraldOnline)
    ) {
        Text(
            text = if (isTranslating) strings.statusThinking else strings.translateButton,
            color = ZiyaPalette.NavyVoid
        )
    }
    if (output.isNotBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ZiyaPalette.NavyElevated
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = output,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiyaPalette.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSpeak(output) }) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = strings.speakResponse, tint = ZiyaPalette.NeonCyan)
                }
                IconButton(onClick = { onCopy(output) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, tint = ZiyaPalette.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun CalculatorSheetContent(strings: ZiyaLocalizedStrings) {
    var display by remember { mutableStateOf("0") }
    var pendingOp by remember { mutableStateOf<Char?>(null) }
    var storedValue by remember { mutableStateOf(0.0) }
    var resetOnNextDigit by remember { mutableStateOf(false) }

    fun applyPending(current: Double): Double {
        return when (pendingOp) {
            '+' -> storedValue + current
            '-' -> storedValue - current
            '×' -> storedValue * current
            '÷' -> if (current == 0.0) 0.0 else storedValue / current
            else -> current
        }
    }

    fun formatResult(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
    }

    Text(
        text = strings.calculatorTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.AmberActive
    )
    Spacer(modifier = Modifier.height(12.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ZiyaPalette.NavyVoid
    ) {
        Text(
            text = display,
            style = MaterialTheme.typography.displaySmall,
            color = ZiyaPalette.NeonCyan,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
    Spacer(modifier = Modifier.height(10.dp))

    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("C", "0", "=", "+")
    )
    rows.forEach { row ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            row.forEach { key ->
                val isOp = key in listOf("÷", "×", "-", "+", "=", "C")
                FilledTonalButton(
                    onClick = {
                        when (key) {
                            "C" -> {
                                display = "0"
                                storedValue = 0.0
                                pendingOp = null
                                resetOnNextDigit = false
                            }
                            "+", "-", "×", "÷" -> {
                                val current = display.toDoubleOrNull() ?: 0.0
                                storedValue = if (pendingOp != null && !resetOnNextDigit) {
                                    applyPending(current)
                                } else {
                                    current
                                }
                                display = formatResult(storedValue)
                                pendingOp = key[0]
                                resetOnNextDigit = true
                            }
                            "=" -> {
                                val current = display.toDoubleOrNull() ?: 0.0
                                val result = applyPending(current)
                                display = formatResult(result)
                                pendingOp = null
                                resetOnNextDigit = true
                            }
                            else -> {
                                display = if (resetOnNextDigit || display == "0") {
                                    resetOnNextDigit = false
                                    key
                                } else {
                                    display + key
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isOp) ZiyaPalette.ElectricBlue.copy(alpha = 0.25f) else ZiyaPalette.NavyElevated,
                        contentColor = if (isOp) ZiyaPalette.NeonCyan else ZiyaPalette.TextPrimary
                    )
                ) {
                    Text(key, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun PhoneControlSheetContent(
    strings: ZiyaLocalizedStrings,
    onOpenYouTube: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSettings: (String) -> Unit
) {
    Text(
        text = strings.phoneControlTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.NeonCyan
    )
    Spacer(modifier = Modifier.height(12.dp))
    val controls = listOf(
        strings.openYoutube to onOpenYouTube,
        strings.openCameraApp to onOpenCamera,
        strings.openDeviceSettings to { onOpenSettings(Settings.ACTION_SETTINGS) },
        strings.openWifiSettings to { onOpenSettings(Settings.ACTION_WIFI_SETTINGS) },
        strings.openDisplaySettings to { onOpenSettings(Settings.ACTION_DISPLAY_SETTINGS) },
        strings.openSoundSettings to { onOpenSettings(Settings.ACTION_SOUND_SETTINGS) }
    )
    controls.forEach { (label, action) ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            onClick = action,
            shape = RoundedCornerShape(14.dp),
            color = ZiyaPalette.NavyElevated
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = ZiyaPalette.TextPrimary)
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = label, tint = ZiyaPalette.NeonCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AiImageSheetContent(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    selectedImageUri: Uri?,
    analysisResult: String,
    isAnalyzing: Boolean,
    onPickReference: () -> Unit,
    onCapturePhoto: () -> Unit,
    onAnalyzeOrBuildPrompt: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    val presets = if (language == AppLanguage.BN) {
        if (selectedImageUri != null) {
            listOf("ছবিটি বর্ণনা করো", "ছবি থেকে লেখা পড়ো", "এর জন্য এআই প্রম্পট দাও")
        } else {
            listOf("নিওন সাইবারপাঙ্ক ঢাকা", "জলরঙে সূর্যাস্ত", "রবোটিক এআই লোগো")
        }
    } else {
        if (selectedImageUri != null) {
            listOf("Describe this photo", "Extract text (OCR)", "Turn into AI art prompt")
        } else {
            listOf("Cyberpunk Neo-Dhaka skyline", "Minimal 3D robot emblem", "Watercolor sunrise")
        }
    }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = strings.aiImageTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.NeonPurple
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (selectedImageUri != null) {
            AsyncImage(
                model = selectedImageUri,
                contentDescription = strings.mediaPreviewTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPickReference,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = strings.pickReferencePhoto, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.actionGallery)
            }
            OutlinedButton(
                onClick = onCapturePhoto,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = strings.aiImageCameraAction, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.aiImageCameraAction)
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            placeholder = { Text(strings.aiImagePromptHint, color = ZiyaPalette.TextMuted) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_image_prompt_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZiyaPalette.NeonPurple,
                unfocusedBorderColor = ZiyaPalette.GlassBorder
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                OutlinedButton(
                    onClick = { prompt = preset },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(preset, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onAnalyzeOrBuildPrompt(prompt) },
            enabled = !isAnalyzing && (selectedImageUri != null || prompt.isNotBlank()),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_image_run_button"),
            colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.NeonPurple)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isAnalyzing -> strings.statusThinking
                    selectedImageUri != null -> strings.aiImageAnalyzeAction
                    else -> strings.aiImageBuildPromptAction
                }
            )
        }
        if (analysisResult.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ZiyaPalette.NavyElevated,
                border = BorderStroke(1.dp, ZiyaPalette.NeonPurple.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = analysisResult,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { onSpeak(analysisResult) }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = strings.speakResponse, tint = ZiyaPalette.NeonCyan)
                        }
                        IconButton(onClick = { onCopy(analysisResult) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, tint = ZiyaPalette.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiWriterSheetContent(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    generatedDraft: String,
    isGenerating: Boolean,
    onGenerateDraft: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    var draft by remember(generatedDraft) {
        mutableStateOf(
            generatedDraft.ifBlank {
                if (language == AppLanguage.BN) {
                    "প্রিয় সহকর্মী,\nআজকের মিটিংয়ের সারসংক্ষেপ নিচে তুলে ধরা হলো।"
                } else {
                    "Hi team,\nHere is a quick summary of today's action items."
                }
            }
        )
    }
    Text(
        text = strings.aiWriterTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.ElectricBlue
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = draft,
        onValueChange = { draft = it },
        placeholder = { Text(strings.aiWriterHint) },
        minLines = 4,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ZiyaPalette.ElectricBlue,
            unfocusedBorderColor = ZiyaPalette.GlassBorder
        )
    )
    Spacer(modifier = Modifier.height(10.dp))
    FilledTonalButton(
        onClick = { onGenerateDraft(draft) },
        enabled = !isGenerating && draft.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = ZiyaPalette.NeonPurple.copy(alpha = 0.24f),
            contentColor = ZiyaPalette.NeonCyan
        )
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isGenerating) strings.statusThinking
            else if (language == AppLanguage.BN) "Ziya AI দিয়ে লিখুন"
            else "Polish & Expand with Ziya AI"
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = { onCopy(draft) },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.copyText)
        }
        Button(
            onClick = { onShare(draft) },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.ElectricBlue)
        ) {
            Icon(Icons.Rounded.Share, contentDescription = strings.shareText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.shareText)
        }
    }
}

@Composable
private fun StudyHelperSheetContent(
    strings: ZiyaLocalizedStrings,
    language: AppLanguage,
    secondsRemaining: Int,
    isRunning: Boolean,
    studyAnswer: String,
    isGeneratingStudy: Boolean,
    memoryEnabled: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onAskStudyHelper: (String) -> Unit,
    onSaveToMemory: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    val minutes = secondsRemaining / 60
    val seconds = secondsRemaining % 60
    val formatted = String.format(Locale.US, "%02d:%02d", minutes, seconds)
    var topicInput by remember { mutableStateOf("") }
    var savedToast by remember { mutableStateOf(false) }

    val quickTopics = if (language == AppLanguage.BN) {
        listOf("সালোকসংশ্লেষণ সহজ ব্যাখ্যা", "নিউটনের গতিসূত্র", "ইংরেজি গ্রামার টিপস")
    } else {
        listOf("Photosynthesis basics", "Newton's 3 laws", "Time management tips")
    }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = strings.studyHelperTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.EmeraldOnline
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = ZiyaPalette.NavyVoid,
            border = BorderStroke(1.dp, ZiyaPalette.EmeraldOnline.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.displaySmall,
                    color = ZiyaPalette.EmeraldOnline,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.studyMinutesLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ZiyaPalette.TextSecondary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) ZiyaPalette.AmberActive else ZiyaPalette.EmeraldOnline
                )
            ) {
                Icon(
                    if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = strings.startTimer,
                    tint = ZiyaPalette.NavyVoid
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRunning) strings.tapToStop else strings.startTimer,
                    color = ZiyaPalette.NavyVoid
                )
            }
            OutlinedButton(onClick = onReset) {
                Icon(Icons.Rounded.Refresh, contentDescription = strings.resetTimer)
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.resetTimer)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = ZiyaPalette.GlassBorder.copy(alpha = 0.25f))
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = topicInput,
            onValueChange = { topicInput = it; savedToast = false },
            placeholder = { Text(strings.studyAskHint, color = ZiyaPalette.TextMuted) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("study_topic_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZiyaPalette.EmeraldOnline,
                unfocusedBorderColor = ZiyaPalette.GlassBorder
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickTopics.forEach { topic ->
                OutlinedButton(
                    onClick = { topicInput = topic; savedToast = false },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(topic, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        FilledTonalButton(
            onClick = { onAskStudyHelper(topicInput) },
            enabled = !isGeneratingStudy && topicInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("study_ask_button"),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = ZiyaPalette.EmeraldOnline.copy(alpha = 0.22f),
                contentColor = ZiyaPalette.EmeraldOnline
            )
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isGeneratingStudy) strings.statusThinking else strings.studyAskButton)
        }

        if (studyAnswer.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = ZiyaPalette.NavyElevated,
                border = BorderStroke(1.dp, ZiyaPalette.EmeraldOnline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = studyAnswer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (memoryEnabled) {
                            OutlinedButton(
                                onClick = {
                                    onSaveToMemory(studyAnswer.take(240))
                                    savedToast = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (savedToast) "✓ ${strings.saveLabel}" else strings.studySaveNoteButton,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Row {
                            IconButton(onClick = { onSpeak(studyAnswer) }) {
                                Icon(Icons.Rounded.VolumeUp, contentDescription = strings.speakResponse, tint = ZiyaPalette.NeonCyan)
                            }
                            IconButton(onClick = { onCopy(studyAnswer) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyText, tint = ZiyaPalette.TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartMemorySheetContent(
    strings: ZiyaLocalizedStrings,
    memories: List<MemoryItem>,
    memoryEnabled: Boolean,
    onAddMemory: (String) -> Unit,
    onEditMemory: (String, String) -> Unit,
    onDeleteMemory: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }

    Text(
        text = strings.smartMemoryTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.MagentaGlow
    )
    if (!memoryEnabled) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = strings.privacyMemoryDisabledHint,
            style = MaterialTheme.typography.bodySmall,
            color = ZiyaPalette.AmberActive
        )
    }
    Spacer(modifier = Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text(strings.addMemoryHint, color = ZiyaPalette.TextMuted) },
            enabled = memoryEnabled,
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("smart_memory_input")
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = {
                if (input.isNotBlank()) {
                    onAddMemory(input.trim())
                    input = ""
                }
            },
            enabled = memoryEnabled && input.isNotBlank(),
            modifier = Modifier.testTag("smart_memory_save_button")
        ) {
            Text(strings.saveLabel)
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
        itemsIndexed(memories, key = { _, item -> item.id }) { index, item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (editingId == item.id) {
                    OutlinedTextField(
                        value = editingText,
                        onValueChange = { editingText = it },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_memory_edit_input")
                    )
                    IconButton(
                        onClick = {
                            if (editingText.isNotBlank()) {
                                onEditMemory(item.id, editingText.trim())
                                editingId = null
                                editingText = ""
                            }
                        },
                        modifier = Modifier.testTag("smart_memory_edit_confirm_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = strings.saveLabel, tint = ZiyaPalette.EmeraldOnline)
                    }
                    IconButton(
                        onClick = {
                            editingId = null
                            editingText = ""
                        },
                        modifier = Modifier.testTag("smart_memory_edit_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel, tint = ZiyaPalette.TextSecondary)
                    }
                } else {
                    Text(
                        text = item.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_memory_item_text_$index")
                    )
                    IconButton(
                        onClick = {
                            editingId = item.id
                            editingText = item.content
                        },
                        enabled = memoryEnabled,
                        modifier = Modifier.testTag("smart_memory_edit_button_$index")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = ZiyaPalette.NeonCyan)
                    }
                    IconButton(
                        onClick = { onDeleteMemory(item.id) },
                        modifier = Modifier.testTag("smart_memory_delete_button_$index")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ZiyaPalette.AlertCoral)
                    }
                }
            }
            HorizontalDivider(color = ZiyaPalette.GlassBorder.copy(alpha = 0.25f))
        }
    }
}

@Composable
private fun DailyPlannerSheetContent(
    strings: ZiyaLocalizedStrings,
    tasks: List<PlannerTask>,
    onAddTask: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    Text(
        text = strings.dailyPlannerTitle,
        style = MaterialTheme.typography.headlineSmall,
        color = ZiyaPalette.AmberActive
    )
    Spacer(modifier = Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text(strings.addTaskHint, color = ZiyaPalette.TextMuted) },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = {
                if (input.isNotBlank()) {
                    onAddTask(input.trim())
                    input = ""
                }
            },
            enabled = input.isNotBlank()
        ) {
            Text(strings.addLabel)
        }
    }
    Spacer(modifier = Modifier.height(10.dp))
    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
        items(tasks, key = { it.id }) { task ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = task.isDone,
                    onCheckedChange = { onToggleTask(task.id) },
                    colors = CheckboxDefaults.colors(checkedColor = ZiyaPalette.NeonCyan)
                )
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (task.isDone) ZiyaPalette.TextMuted else ZiyaPalette.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onDeleteTask(task.id) }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ZiyaPalette.AlertCoral)
                }
            }
        }
    }
}

@Composable
private fun MediaPreviewSheetContent(
    strings: ZiyaLocalizedStrings,
    imageUri: Uri?,
    fileInfo: SelectedFileInfo?,
    onClose: () -> Unit
) {
    if (imageUri != null) {
        Text(
            text = strings.mediaPreviewTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.NeonCyan
        )
        Spacer(modifier = Modifier.height(12.dp))
        AsyncImage(
            model = imageUri,
            contentDescription = strings.mediaPreviewTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .clip(RoundedCornerShape(18.dp))
        )
    } else if (fileInfo != null) {
        Text(
            text = strings.fileSelectedTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = ZiyaPalette.ElectricBlue
        )
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ZiyaPalette.NavyElevated
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Description, contentDescription = fileInfo.displayName, tint = ZiyaPalette.NeonCyan, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(fileInfo.displayName, style = MaterialTheme.typography.titleMedium, color = ZiyaPalette.TextPrimary)
                    Text(
                        text = "${fileInfo.mimeType} • ${fileInfo.sizeBytes?.let { "${it / 1024} KB" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZiyaPalette.TextSecondary
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
        Text(strings.closeLabel)
    }
}
