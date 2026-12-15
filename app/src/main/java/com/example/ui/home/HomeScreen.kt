package com.example.ui.home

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ai.OperatingMode
import com.example.core.i18n.ZiyaLocalizedStrings
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.DeviceIntentHelper
import com.example.core.voice.VoiceHardwareManager
import com.example.ui.components.HardwareActivityBanner
import com.example.ui.components.HybridAiStatusCard
import com.example.ui.components.QuickActionType
import com.example.ui.components.QuickActionsGrid
import com.example.ui.components.SmartFeatureType
import com.example.ui.components.SmartFeaturesGrid
import com.example.ui.components.VoiceAndChatConsole
import com.example.ui.components.ZiyaActiveSheetHost
import com.example.ui.components.ZiyaAvatarHeroCard
import com.example.ui.components.ZiyaTopHeader
import com.example.ui.theme.ZiyaPalette
import java.util.Calendar

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToMessage: () -> Unit,
    onNavigateToVoice: () -> Unit = {},
    onOpenVision: () -> Unit = {},
    onOpenStudy: () -> Unit = {},
    onOpenStories: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { ZiyaStrings.forLanguage(uiState.language) }
    val context = LocalContext.current

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val voiceManager = remember(context) {
        VoiceHardwareManager(
            context = context,
            onListeningChanged = { viewModel.setListening(it) },
            onSpeakingChanged = { viewModel.setSpeaking(it) },
            onPartialResult = { viewModel.setPartialTranscript(it) },
            onFinalResult = { transcript ->
                viewModel.handleCommandOrTranscript(transcript, speakReply = true)
            },
            onErrorMessage = { msg -> viewModel.notifyStatus(msg, addToLog = false) }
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
        viewModel.setCameraActive(false)
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.onPhotoSelected(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setCameraActive(true)
            val captureUri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = captureUri
            takePictureLauncher.launch(captureUri)
        } else {
            viewModel.setCameraActive(false)
            viewModel.notifyStatus(strings.permissionDeniedMsg)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening(
                language = uiState.language,
                preferOffline = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI
            )
        } else {
            viewModel.setListening(false)
            viewModel.notifyStatus(strings.permissionDeniedMsg)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoSelected(uri)
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val info = DeviceIntentHelper.readSelectedFileInfo(context, uri)
            viewModel.onFileSelected(info)
        }
    }

    fun launchCameraWithPermissionCheck() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.setCameraActive(true)
            val captureUri = DeviceIntentHelper.createCameraCaptureUri(context)
            pendingCameraUri = captureUri
            takePictureLauncher.launch(captureUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchMicWithPermissionCheck() {
        if (uiState.isListening) {
            voiceManager.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            voiceManager.startListening(
                language = uiState.language,
                preferOffline = uiState.hybridStatus.operatingMode != OperatingMode.ONLINE_AI
            )
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.RequestCameraPermissionAndLaunch -> launchCameraWithPermissionCheck()
                HomeEffect.LaunchPhotoPicker -> photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
                HomeEffect.LaunchDocumentPicker -> documentPickerLauncher.launch(arrayOf("*/*"))
                HomeEffect.OpenYouTube -> {
                    val opened = DeviceIntentHelper.openYouTube(context)
                    if (!opened) {
                        viewModel.notifyStatus(strings.appLaunchFailedError)
                    }
                }
                is HomeEffect.OpenGoogleSearch -> {
                    if (!DeviceIntentHelper.openGoogleSearch(context, effect.query)) {
                        viewModel.notifyStatus(strings.appLaunchFailedError)
                    }
                }
                is HomeEffect.OpenAndroidSettings -> {
                    val opened = DeviceIntentHelper.openSystemSettings(context, effect.action)
                    if (!opened && !DeviceIntentHelper.openSystemSettings(context, Settings.ACTION_SETTINGS)) {
                        viewModel.notifyStatus(strings.appLaunchFailedError)
                    }
                }
                HomeEffect.OpenCalculator -> {
                    val opened = DeviceIntentHelper.openSystemCalculator(context)
                    if (!opened) {
                        viewModel.openSheet(HomeSheet.CALCULATOR)
                    }
                }
                HomeEffect.NavigateToMessageTab -> onNavigateToMessage()
                is HomeEffect.SpeakText -> voiceManager.speak(effect.text, effect.language)
                HomeEffect.StopSpeaking -> voiceManager.stopSpeaking()
                HomeEffect.EmergencyStopHardware -> voiceManager.emergencyStop()
                is HomeEffect.CopyToClipboard -> {
                    DeviceIntentHelper.copyToClipboard(context, strings.appName, effect.text)
                    viewModel.notifyStatus(
                        if (uiState.language == com.example.core.i18n.AppLanguage.BN) {
                            "ক্লিপবোর্ডে কপি করা হয়েছে।"
                        } else {
                            "Copied to clipboard."
                        }
                    )
                }
                is HomeEffect.ShareText -> DeviceIntentHelper.shareText(context, strings.appName, effect.text)
            }
        }
    }

    val greeting = remember(uiState.language) { timeBasedGreeting(strings) }
    val displayStatus = uiState.statusMessage ?: strings.defaultStatusMessage

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ZiyaPalette.BackgroundGradient),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ZiyaTopHeader(
                strings = strings,
                language = uiState.language,
                unreadNotificationCount = uiState.notifications.size,
                isHardwareActive = uiState.isListening || uiState.isCameraActive,
                isEmergencyStopped = uiState.isEmergencyStopped,
                onToggleLanguage = { viewModel.toggleLanguage() },
                onOpenPrivacy = { viewModel.openSheet(HomeSheet.PRIVACY) },
                onOpenNotifications = { viewModel.openSheet(HomeSheet.NOTIFICATIONS) },
                onOpenSettings = { viewModel.openSheet(HomeSheet.SETTINGS) }
            )

            HardwareActivityBanner(
                strings = strings,
                isListening = uiState.isListening,
                isCameraActive = uiState.isCameraActive,
                isEmergencyStopped = uiState.isEmergencyStopped,
                onEmergencyStop = { viewModel.triggerEmergencyStop() },
                onResume = { viewModel.resumeFromEmergencyStop() }
            )

            HybridAiStatusCard(
                strings = strings,
                hybridStatus = uiState.hybridStatus,
                onToggleOfflineMode = { viewModel.toggleManualOfflineMode() },
                onRetryOnline = { viewModel.retryOnlineMode() },
                onOpenVoiceAssistant = onNavigateToVoice
            )

            ZiyaAvatarHeroCard(
                strings = strings,
                greeting = greeting,
                statusMessage = displayStatus,
                isListening = uiState.isListening,
                isSpeaking = uiState.isSpeaking,
                isCameraActive = uiState.isCameraActive,
                isEmergencyStopped = uiState.isEmergencyStopped,
                onSpeakStatus = { viewModel.requestSpeak(displayStatus) },
                onStopSpeaking = { viewModel.requestStopSpeaking() }
            )

            VoiceAndChatConsole(
                strings = strings,
                isListening = uiState.isListening,
                isEmergencyStopped = uiState.isEmergencyStopped,
                partialTranscript = uiState.partialTranscript,
                commandInput = uiState.commandInput,
                onCommandInputChanged = { viewModel.updateCommandInput(it) },
                onMicClick = {
                    viewModel.onMicAccessRequested {
                        launchMicWithPermissionCheck()
                    }
                },
                onChatClick = onNavigateToMessage,
                onEmergencyStopOrResume = {
                    if (uiState.isEmergencyStopped) viewModel.resumeFromEmergencyStop()
                    else viewModel.triggerEmergencyStop()
                },
                onSubmitCommand = { cmd ->
                    viewModel.handleCommandOrTranscript(cmd, speakReply = true)
                }
            )

            QuickActionsGrid(
                strings = strings,
                onActionClick = { action ->
                    when (action) {
                        QuickActionType.CAMERA -> viewModel.onCameraRequested()
                        QuickActionType.GALLERY -> photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                        QuickActionType.FILES -> documentPickerLauncher.launch(arrayOf("*/*"))
                        QuickActionType.STORIES -> onOpenStories()
                        QuickActionType.TRANSLATE -> viewModel.openSheet(HomeSheet.TRANSLATE)
                        QuickActionType.CALCULATOR -> {
                            val opened = DeviceIntentHelper.openSystemCalculator(context)
                            if (!opened) viewModel.openSheet(HomeSheet.CALCULATOR)
                        }
                    }
                }
            )

            SmartFeaturesGrid(
                strings = strings,
                onFeatureClick = { feature ->
                    when (feature) {
                        SmartFeatureType.PHONE_CONTROL -> viewModel.openSheet(HomeSheet.PHONE_CONTROL)
                        SmartFeatureType.AI_IMAGE -> onOpenVision()
                        SmartFeatureType.AI_WRITER -> viewModel.openSheet(HomeSheet.AI_WRITER)
                        SmartFeatureType.STUDY_HELPER -> onOpenStudy()
                        SmartFeatureType.SMART_MEMORY -> viewModel.openSheet(HomeSheet.SMART_MEMORY)
                        SmartFeatureType.DAILY_PLANNER -> viewModel.openSheet(HomeSheet.DAILY_PLANNER)
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    ZiyaActiveSheetHost(
        uiState = uiState,
        strings = strings,
        onDismiss = { viewModel.dismissSheet() },
        onSetLanguage = { viewModel.setLanguage(it) },
        onSetMicAllowed = { viewModel.setMicAllowed(it) },
        onSetCameraAllowed = { viewModel.setCameraAllowed(it) },
        onSetMemoryEnabled = { viewModel.setMemoryEnabled(it) },
        onClearAllData = { viewModel.clearAllLocalData() },
        onClearNotifications = { viewModel.clearNotifications() },
        onEmergencyStop = {
            viewModel.triggerEmergencyStop()
            viewModel.dismissSheet()
        },
        onSpeakText = { text -> viewModel.requestSpeak(text) },
        onStopSpeaking = { viewModel.requestStopSpeaking() },
        onOpenYouTube = { viewModel.requestOpenYouTube() },
        onOpenCameraCapture = {
            viewModel.dismissSheet()
            viewModel.onCameraRequested()
        },
        onOpenSettingsAction = { action -> viewModel.requestOpenSettings(action) },
        onPickGalleryImage = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onCopyText = { text -> viewModel.requestCopyText(text) },
        onShareText = { text -> viewModel.requestShareText(text) },
        onToggleStudyTimer = { viewModel.toggleStudyTimer() },
        onResetStudyTimer = { viewModel.resetStudyTimer() },
        onAddMemory = { viewModel.addMemory(it) },
        onEditMemory = { id, text -> viewModel.updateMemory(id, text) },
        onDeleteMemory = { viewModel.deleteMemory(it) },
        onAddTask = { viewModel.addTask(it) },
        onToggleTask = { viewModel.toggleTask(it) },
        onDeleteTask = { viewModel.deleteTask(it) },
        onTranslate = { viewModel.translatePhrase(it) },
        onGenerateDraft = { viewModel.generateWriterDraft(it) },
        onAnalyzeImage = { viewModel.analyzeImageOrPrompt(it) },
        onAskStudyHelper = { viewModel.askStudyHelper(it) },
        onGenerateStory = { viewModel.generateNewStory(it) }
    )
}

private fun timeBasedGreeting(strings: ZiyaLocalizedStrings): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour in 5..11 -> strings.greetingMorning
        hour in 12..16 -> strings.greetingAfternoon
        else -> strings.greetingEvening
    }
}
