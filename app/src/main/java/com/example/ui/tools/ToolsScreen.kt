package com.example.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.NeonIconBadge
import com.example.ui.components.ZiyaActiveSheetHost
import com.example.ui.components.ZiyaGlassCard
import com.example.ui.home.HomeSheet
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.ZiyaPalette

enum class ToolItemId {
    CAMERA,
    GALLERY,
    FILE_MANAGER,
    CALCULATOR,
    TRANSLATOR,
    YOUTUBE,
    GOOGLE_SEARCH,
    STUDY_HELPER,
    AI_WRITER,
    DAILY_PLANNER,
    VISION_AI,
    STORY_AI
}

private data class ToolCardModel(
    val id: ToolItemId,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val testTag: String
)

@Composable
fun ToolsScreen(
    homeViewModel: HomeViewModel,
    onOpenVision: () -> Unit = {},
    onOpenStudy: () -> Unit = {},
    onOpenStories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val advStrings = remember(uiState.language) { ZiyaAdvancedStringsProvider.forLanguage(uiState.language) }
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var showGoogleSearchDialog by remember { mutableStateOf(false) }
    var googleQuery by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var toolsErrorMessage by remember { mutableStateOf<String?>(null) }

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = {},
            onSpeakingChanged = { homeViewModel.setSpeaking(it) },
            onPartialResult = {},
            onFinalResult = {},
            onErrorMessage = {}
        )
    }

    LaunchedEffect(uiState.language, uiState.voiceSpeechRate, uiState.voicePitch) {
        voiceManager.setLanguage(uiState.language)
        voiceManager.setVoiceParams(uiState.voiceSpeechRate, uiState.voicePitch)
    }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        homeViewModel.setCameraActive(false)
        val uri = pendingCameraUri
        if (success && uri != null) {
            homeViewModel.onPhotoSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            homeViewModel.setCameraActive(true)
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            homeViewModel.setCameraActive(false)
            homeViewModel.notifyStatus(strings.permissionDeniedMsg)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) homeViewModel.onPhotoSelected(uri)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val info = DeviceIntentHelper.readSelectedFileInfo(context, uri)
            homeViewModel.onFileSelected(info)
        }
    }

    fun launchCameraSafely() {
        if (!uiState.cameraAllowed) {
            homeViewModel.notifyStatus(strings.privacyLockedCamera)
            homeViewModel.openSheet(HomeSheet.PRIVACY)
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            homeViewModel.setCameraActive(true)
            val uri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val tools = remember(strings, advStrings) {
        listOf(
            ToolCardModel(ToolItemId.CAMERA, strings.actionCamera, strings.toolCameraSub, Icons.Rounded.CameraAlt, ZiyaPalette.NeonCyan, "tool_card_camera"),
            ToolCardModel(ToolItemId.GALLERY, strings.actionGallery, strings.toolGallerySub, Icons.Rounded.PhotoLibrary, ZiyaPalette.NeonPurple, "tool_card_gallery"),
            ToolCardModel(ToolItemId.FILE_MANAGER, strings.toolFileManager, strings.toolFileManagerSub, Icons.Rounded.FolderOpen, ZiyaPalette.ElectricBlue, "tool_card_file_manager"),
            ToolCardModel(ToolItemId.CALCULATOR, strings.actionCalculator, strings.toolCalculatorSub, Icons.Rounded.Calculate, ZiyaPalette.AmberActive, "tool_card_calculator"),
            ToolCardModel(ToolItemId.TRANSLATOR, strings.actionTranslate, strings.toolTranslatorSub, Icons.Rounded.Translate, ZiyaPalette.EmeraldOnline, "tool_card_translator"),
            ToolCardModel(ToolItemId.YOUTUBE, strings.toolYoutube, strings.toolYoutubeSub, Icons.Rounded.PlayCircle, ZiyaPalette.AlertCoral, "tool_card_youtube"),
            ToolCardModel(ToolItemId.GOOGLE_SEARCH, strings.toolGoogleSearch, strings.toolGoogleSearchSub, Icons.Rounded.TravelExplore, ZiyaPalette.NeonCyan, "tool_card_google_search"),
            ToolCardModel(ToolItemId.STUDY_HELPER, strings.featureStudyHelper, strings.featureStudyHelperSub, Icons.Rounded.School, ZiyaPalette.EmeraldOnline, "tool_card_study_helper"),
            ToolCardModel(ToolItemId.AI_WRITER, strings.featureAiWriter, strings.featureAiWriterSub, Icons.Rounded.EditNote, ZiyaPalette.ElectricBlue, "tool_card_ai_writer"),
            ToolCardModel(ToolItemId.DAILY_PLANNER, strings.featureDailyPlanner, strings.featureDailyPlannerSub, Icons.Rounded.EventNote, ZiyaPalette.AmberActive, "tool_card_daily_planner"),
            ToolCardModel(ToolItemId.VISION_AI, advStrings.toolsVisionCardTitle, advStrings.toolsVisionCardSub, Icons.Rounded.ImageSearch, ZiyaPalette.NeonCyan, "tool_card_vision_ai"),
            ToolCardModel(ToolItemId.STORY_AI, advStrings.toolsStoryCardTitle, advStrings.toolsStoryCardSub, Icons.Rounded.AutoStories, ZiyaPalette.NeonPurple, "tool_card_story_ai")
        )
    }

    val filteredTools = remember(tools, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) tools
        else tools.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient)
            .testTag("tools_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            val columns = if (maxWidth >= 560.dp) 3 else 2

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(
                        text = strings.toolsPageTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ZiyaPalette.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.toolsPageSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiyaPalette.TextSecondary
                    )
                }

                toolsErrorMessage?.let { errorMsg ->
                    androidx.compose.material3.Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = ZiyaPalette.AlertCoral.copy(alpha = 0.14f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ZiyaPalette.AlertCoral.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = ZiyaPalette.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { toolsErrorMessage = null }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel, tint = ZiyaPalette.AlertCoral, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = strings.searchToolsHint,
                            color = ZiyaPalette.TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ZiyaPalette.NeonCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.closeLabel, tint = ZiyaPalette.TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZiyaPalette.NeonCyan,
                        unfocusedBorderColor = ZiyaPalette.ElectricBlue.copy(alpha = 0.35f),
                        focusedContainerColor = ZiyaPalette.NavySurface,
                        unfocusedContainerColor = ZiyaPalette.NavySurface,
                        focusedTextColor = ZiyaPalette.TextPrimary,
                        unfocusedTextColor = ZiyaPalette.TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tools_search_input")
                )

                filteredTools.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { tool ->
                            ZiyaGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag(tool.testTag),
                                shape = RoundedCornerShape(22.dp),
                                onClick = {
                                    when (tool.id) {
                                        ToolItemId.CAMERA -> launchCameraSafely()
                                        ToolItemId.GALLERY -> photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                        ToolItemId.FILE_MANAGER -> documentPickerLauncher.launch(arrayOf("*/*"))
                                        ToolItemId.CALCULATOR -> {
                                            if (!DeviceIntentHelper.openSystemCalculator(context)) {
                                                homeViewModel.openSheet(HomeSheet.CALCULATOR)
                                            }
                                        }
                                        ToolItemId.TRANSLATOR -> homeViewModel.openSheet(HomeSheet.TRANSLATE)
                                        ToolItemId.YOUTUBE -> {
                                            if (!DeviceIntentHelper.openYouTube(context)) {
                                                toolsErrorMessage = strings.appLaunchFailedError
                                            }
                                        }
                                        ToolItemId.GOOGLE_SEARCH -> showGoogleSearchDialog = true
                                        ToolItemId.STUDY_HELPER -> onOpenStudy()
                                        ToolItemId.AI_WRITER -> homeViewModel.openSheet(HomeSheet.AI_WRITER)
                                        ToolItemId.DAILY_PLANNER -> homeViewModel.openSheet(HomeSheet.DAILY_PLANNER)
                                        ToolItemId.VISION_AI -> onOpenVision()
                                        ToolItemId.STORY_AI -> onOpenStories()
                                    }
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NeonIconBadge(accentColor = tool.accent, size = 46.dp) {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = tool.title,
                                            tint = tool.accent,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = tool.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZiyaPalette.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tool.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZiyaPalette.TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showGoogleSearchDialog) {
        AlertDialog(
            onDismissRequest = { showGoogleSearchDialog = false },
            containerColor = ZiyaPalette.NavySurface,
            titleContentColor = ZiyaPalette.NeonCyan,
            textContentColor = ZiyaPalette.TextPrimary,
            title = { Text(strings.googleSearchDialogTitle) },
            text = {
                OutlinedTextField(
                    value = googleQuery,
                    onValueChange = { googleQuery = it },
                    placeholder = { Text(strings.googleSearchHint, color = ZiyaPalette.TextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (!DeviceIntentHelper.openGoogleSearch(context, googleQuery)) {
                                toolsErrorMessage = strings.appLaunchFailedError
                            }
                            showGoogleSearchDialog = false
                            googleQuery = ""
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_search_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!DeviceIntentHelper.openGoogleSearch(context, googleQuery)) {
                            toolsErrorMessage = strings.appLaunchFailedError
                        }
                        showGoogleSearchDialog = false
                        googleQuery = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ZiyaPalette.NeonCyan),
                    modifier = Modifier.testTag("google_search_confirm_button")
                ) {
                    Text(strings.searchNowLabel, color = ZiyaPalette.NavyVoid)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoogleSearchDialog = false }) {
                    Text(strings.closeLabel, color = ZiyaPalette.TextSecondary)
                }
            },
            modifier = Modifier.testTag("google_search_dialog")
        )
    }

    ZiyaActiveSheetHost(
        uiState = uiState,
        strings = strings,
        onDismiss = { homeViewModel.dismissSheet() },
        onSetLanguage = { homeViewModel.setLanguage(it) },
        onSetMicAllowed = { homeViewModel.setMicAllowed(it) },
        onSetCameraAllowed = { homeViewModel.setCameraAllowed(it) },
        onSetMemoryEnabled = { homeViewModel.setMemoryEnabled(it) },
        onClearAllData = { homeViewModel.clearAllLocalData() },
        onClearNotifications = { homeViewModel.clearNotifications() },
        onEmergencyStop = {
            homeViewModel.triggerEmergencyStop()
            homeViewModel.dismissSheet()
        },
        onSpeakText = { text -> voiceManager.speak(text, uiState.language) },
        onStopSpeaking = { voiceManager.stopSpeaking() },
        onOpenYouTube = {
            if (!DeviceIntentHelper.openYouTube(context)) {
                toolsErrorMessage = strings.appLaunchFailedError
            }
        },
        onOpenCameraCapture = {
            homeViewModel.dismissSheet()
            launchCameraSafely()
        },
        onOpenSettingsAction = { action ->
            if (!DeviceIntentHelper.openSystemSettings(context, action)) {
                toolsErrorMessage = strings.appLaunchFailedError
            }
        },
        onPickGalleryImage = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onCopyText = { text -> DeviceIntentHelper.copyToClipboard(context, strings.appName, text) },
        onShareText = { text -> DeviceIntentHelper.shareText(context, strings.appName, text) },
        onToggleStudyTimer = { homeViewModel.toggleStudyTimer() },
        onResetStudyTimer = { homeViewModel.resetStudyTimer() },
        onAddMemory = { homeViewModel.addMemory(it) },
        onEditMemory = { id, text -> homeViewModel.updateMemory(id, text) },
        onDeleteMemory = { homeViewModel.deleteMemory(it) },
        onAddTask = { homeViewModel.addTask(it) },
        onToggleTask = { homeViewModel.toggleTask(it) },
        onDeleteTask = { homeViewModel.deleteTask(it) },
        onTranslate = { homeViewModel.translatePhrase(it) },
        onGenerateDraft = { homeViewModel.generateWriterDraft(it) },
        onAnalyzeImage = { homeViewModel.analyzeImageOrPrompt(it) },
        onAskStudyHelper = { homeViewModel.askStudyHelper(it) },
        onGenerateStory = { homeViewModel.generateNewStory(it) }
    )
}
