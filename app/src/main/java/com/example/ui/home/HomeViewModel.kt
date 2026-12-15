package com.example.ui.home

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiAssistantEngine
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.intents.SelectedFileInfo
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.NeonAccentTheme
import com.example.core.privacy.PlannerTask
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCommandAction
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface HomeEffect {
    data object RequestCameraPermissionAndLaunch : HomeEffect
    data object LaunchPhotoPicker : HomeEffect
    data object LaunchDocumentPicker : HomeEffect
    data object OpenYouTube : HomeEffect
    data class OpenGoogleSearch(val query: String) : HomeEffect
    data class OpenAndroidSettings(val action: String) : HomeEffect
    data object OpenCalculator : HomeEffect
    data object NavigateToMessageTab : HomeEffect
    data class SpeakText(val text: String, val language: AppLanguage) : HomeEffect
    data object StopSpeaking : HomeEffect
    data object EmergencyStopHardware : HomeEffect
    data class CopyToClipboard(val text: String) : HomeEffect
    data class ShareText(val text: String) : HomeEffect
}

class HomeViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ZiyaPreferencesRepository = ZiyaServiceLocator.repository(application),
    private val aiEngine: AiAssistantEngine = ZiyaServiceLocator.hybridAiEngine(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<HomeEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<HomeEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { saved ->
                _uiState.update { state ->
                    state.copy(
                        language = saved.language,
                        micAllowed = saved.micAllowed,
                        cameraAllowed = saved.cameraAllowed,
                        memoryEnabled = saved.memoryEnabled,
                        memories = saved.memories,
                        tasks = saved.tasks,
                        userName = saved.userName,
                        userEmail = saved.userEmail,
                        profilePhotoUri = saved.profilePhotoUri,
                        voiceSpeechRate = saved.voiceSpeechRate,
                        voicePitch = saved.voicePitch,
                        autoSpeakReplies = saved.autoSpeakReplies,
                        accentTheme = saved.accentTheme,
                        notificationsEnabled = saved.notificationsEnabled
                    )
                }
            }
        }
        viewModelScope.launch {
            aiEngine.hybridStatus.collect { status ->
                _uiState.update { it.copy(hybridStatus = status) }
            }
        }
    }

    fun toggleManualOfflineMode() {
        val currentlyOffline = _uiState.value.hybridStatus.manualOfflineOverride
        aiEngine.setManualOfflineMode(!currentlyOffline)
    }

    fun retryOnlineMode() {
        aiEngine.retryOnlineMode()
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        setLanguage(next)
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language, statusMessage = null) }
        viewModelScope.launch { repository.setLanguage(language) }
    }

    fun openSheet(sheet: HomeSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = null) }
    }

    fun updateCommandInput(value: String) {
        _uiState.update { it.copy(commandInput = value) }
    }

    fun setListening(listening: Boolean) {
        _uiState.update {
            it.copy(
                isListening = listening,
                partialTranscript = if (!listening) "" else it.partialTranscript
            )
        }
    }

    fun setSpeaking(speaking: Boolean) {
        _uiState.update { it.copy(isSpeaking = speaking) }
    }

    fun setCameraActive(active: Boolean) {
        _uiState.update { it.copy(isCameraActive = active) }
    }

    fun setPartialTranscript(partial: String) {
        _uiState.update { it.copy(partialTranscript = partial) }
    }

    fun notifyStatus(message: String, addToLog: Boolean = true) {
        _uiState.update { state ->
            state.copy(
                statusMessage = message,
                notifications = if (addToLog && state.notificationsEnabled) {
                    (listOf(message) + state.notifications).take(25)
                } else {
                    state.notifications
                }
            )
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun onMicAccessRequested(startHardwareListening: () -> Unit) {
        val state = _uiState.value
        val strings = ZiyaStrings.forLanguage(state.language)
        if (state.isEmergencyStopped) {
            resumeFromEmergencyStop()
        }
        if (!_uiState.value.micAllowed) {
            notifyStatus(strings.privacyLockedMic)
            openSheet(HomeSheet.PRIVACY)
            return
        }
        startHardwareListening()
    }

    fun onCameraRequested() {
        val state = _uiState.value
        val strings = ZiyaStrings.forLanguage(state.language)
        if (state.isEmergencyStopped) {
            notifyStatus(strings.statusEmergencyPaused, addToLog = false)
            return
        }
        if (!state.cameraAllowed) {
            notifyStatus(strings.privacyLockedCamera)
            openSheet(HomeSheet.PRIVACY)
            return
        }
        _effects.tryEmit(HomeEffect.RequestCameraPermissionAndLaunch)
    }

    fun handleCommandOrTranscript(rawText: String, speakReply: Boolean = true) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        _uiState.update { it.copy(commandInput = "", partialTranscript = "") }

        viewModelScope.launch {
            val lang = _uiState.value.language
            val response = aiEngine.processCommandOrPrompt(trimmed, lang)

            if (response.action == VoiceCommandAction.EmergencyStop) {
                triggerEmergencyStop()
                return@launch
            }

            if (_uiState.value.isEmergencyStopped) {
                _uiState.update { it.copy(isEmergencyStopped = false) }
            }

            notifyStatus(response.replyText)
            if (speakReply && response.speakText != null && response.action != VoiceCommandAction.TellStory) {
                _effects.tryEmit(HomeEffect.SpeakText(response.speakText, lang))
            }

            when (val action = response.action) {
                VoiceCommandAction.OpenCamera,
                VoiceCommandAction.TakePicture -> onCameraRequested()
                VoiceCommandAction.OpenYouTube -> _effects.tryEmit(HomeEffect.OpenYouTube)
                is VoiceCommandAction.OpenGoogleSearch -> _effects.tryEmit(HomeEffect.OpenGoogleSearch(action.query))
                VoiceCommandAction.OpenSettings -> _effects.tryEmit(
                    HomeEffect.OpenAndroidSettings(android.provider.Settings.ACTION_SETTINGS)
                )
                VoiceCommandAction.TellStory -> {
                    openSheet(HomeSheet.STORIES)
                    val strings = ZiyaStrings.forLanguage(lang)
                    _effects.tryEmit(HomeEffect.SpeakText("${strings.storyTitle}. ${strings.storyBody}", lang))
                }
                VoiceCommandAction.StartConversation -> _effects.tryEmit(HomeEffect.NavigateToMessageTab)
                VoiceCommandAction.OpenGallery -> _effects.tryEmit(HomeEffect.LaunchPhotoPicker)
                VoiceCommandAction.OpenCalculator -> _effects.tryEmit(HomeEffect.OpenCalculator)
                is VoiceCommandAction.OpenTranslate -> openSheet(HomeSheet.TRANSLATE)
                VoiceCommandAction.EmergencyStop -> triggerEmergencyStop()
                is VoiceCommandAction.CalculateExpression,
                VoiceCommandAction.GetDateTime,
                VoiceCommandAction.ShowNotesAndTasks,
                is VoiceCommandAction.SaveLocalNote,
                VoiceCommandAction.OfflineHelp,
                is VoiceCommandAction.Unknown,
                null -> Unit
            }
        }
    }

    fun triggerEmergencyStop() {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        _effects.tryEmit(HomeEffect.EmergencyStopHardware)
        _uiState.update {
            it.copy(
                isListening = false,
                isSpeaking = false,
                isCameraActive = false,
                isEmergencyStopped = true,
                partialTranscript = "",
                statusMessage = strings.statusEmergencyPaused,
                notifications = (listOf(strings.statusEmergencyPaused) + it.notifications).take(25)
            )
        }
    }

    fun resumeFromEmergencyStop() {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        _uiState.update {
            it.copy(
                isEmergencyStopped = false,
                statusMessage = strings.defaultStatusMessage
            )
        }
    }

    fun setMicAllowed(allowed: Boolean) {
        if (!allowed && _uiState.value.isListening) {
            _effects.tryEmit(HomeEffect.EmergencyStopHardware)
        }
        _uiState.update { it.copy(micAllowed = allowed, isListening = if (!allowed) false else it.isListening) }
        viewModelScope.launch { repository.setMicAllowed(allowed) }
    }

    fun setCameraAllowed(allowed: Boolean) {
        _uiState.update { it.copy(cameraAllowed = allowed, isCameraActive = if (!allowed) false else it.isCameraActive) }
        viewModelScope.launch { repository.setCameraAllowed(allowed) }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        _uiState.update { it.copy(memoryEnabled = enabled) }
        viewModelScope.launch { repository.setMemoryEnabled(enabled) }
    }

    fun clearAllLocalData() {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        _uiState.update {
            it.copy(
                memories = emptyList(),
                tasks = emptyList(),
                statusMessage = strings.privacyDataCleared
            )
        }
        viewModelScope.launch { repository.clearMemoryAndTasks() }
    }

    fun onPhotoSelected(uri: Uri) {
        val isAiImageOpen = _uiState.value.activeSheet == HomeSheet.AI_IMAGE
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                selectedFileInfo = null,
                isCameraActive = false,
                activeSheet = if (isAiImageOpen) HomeSheet.AI_IMAGE else HomeSheet.MEDIA_PREVIEW
            )
        }
    }

    fun onFileSelected(info: SelectedFileInfo) {
        _uiState.update {
            it.copy(
                selectedFileInfo = info,
                selectedImageUri = null,
                activeSheet = HomeSheet.MEDIA_PREVIEW
            )
        }
    }

    fun addMemory(content: String) {
        if (!_uiState.value.memoryEnabled || content.isBlank()) return
        val updated = listOf(MemoryItem(id = UUID.randomUUID().toString(), content = content.trim())) + _uiState.value.memories
        _uiState.update { it.copy(memories = updated) }
        viewModelScope.launch { repository.saveMemories(updated) }
    }

    fun updateMemory(id: String, newContent: String) {
        val trimmed = newContent.trim()
        if (!_uiState.value.memoryEnabled || trimmed.isEmpty()) return
        val updated = _uiState.value.memories.map { item ->
            if (item.id == id) item.copy(content = trimmed) else item
        }
        _uiState.update { it.copy(memories = updated) }
        viewModelScope.launch { repository.saveMemories(updated) }
    }

    fun deleteMemory(id: String) {
        val updated = _uiState.value.memories.filterNot { it.id == id }
        _uiState.update { it.copy(memories = updated) }
        viewModelScope.launch { repository.saveMemories(updated) }
    }

    fun addTask(title: String) {
        if (title.isBlank()) return
        val updated = listOf(PlannerTask(id = UUID.randomUUID().toString(), title = title, isDone = false)) + _uiState.value.tasks
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch { repository.saveTasks(updated) }
    }

    fun toggleTask(id: String) {
        val updated = _uiState.value.tasks.map { if (it.id == id) it.copy(isDone = !it.isDone) else it }
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch { repository.saveTasks(updated) }
    }

    fun deleteTask(id: String) {
        val updated = _uiState.value.tasks.filterNot { it.id == id }
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch { repository.saveTasks(updated) }
    }

    fun toggleStudyTimer() {
        val willRun = !_uiState.value.isStudyTimerRunning
        _uiState.update { it.copy(isStudyTimerRunning = willRun) }
        if (willRun) {
            viewModelScope.launch {
                while (_uiState.value.isStudyTimerRunning && _uiState.value.studySecondsRemaining > 0) {
                    delay(1000L)
                    if (_uiState.value.isStudyTimerRunning) {
                        _uiState.update {
                            val next = (it.studySecondsRemaining - 1).coerceAtLeast(0)
                            it.copy(
                                studySecondsRemaining = next,
                                isStudyTimerRunning = next > 0
                            )
                        }
                    }
                }
            }
        }
    }

    fun resetStudyTimer() {
        _uiState.update { it.copy(isStudyTimerRunning = false, studySecondsRemaining = 25 * 60) }
    }

    fun requestSpeak(text: String) {
        if (_uiState.value.isEmergencyStopped) resumeFromEmergencyStop()
        _effects.tryEmit(HomeEffect.SpeakText(text, _uiState.value.language))
    }

    fun requestStopSpeaking() {
        _effects.tryEmit(HomeEffect.StopSpeaking)
        _uiState.update { it.copy(isSpeaking = false) }
    }

    fun requestOpenYouTube() {
        _effects.tryEmit(HomeEffect.OpenYouTube)
    }

    fun requestOpenSettings(action: String) {
        _effects.tryEmit(HomeEffect.OpenAndroidSettings(action))
    }

    fun requestCopyText(text: String) {
        _effects.tryEmit(HomeEffect.CopyToClipboard(text))
    }

    fun requestShareText(text: String) {
        _effects.tryEmit(HomeEffect.ShareText(text))
    }

    fun updateProfile(name: String, email: String) {
        viewModelScope.launch { repository.updateProfile(name, email) }
    }

    fun setProfilePhotoUri(uri: String?) {
        viewModelScope.launch { repository.setProfilePhotoUri(uri) }
    }

    fun resetProfile() {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        _uiState.update { it.copy(statusMessage = strings.resetProfileDone) }
        viewModelScope.launch { repository.resetProfile() }
    }

    fun setVoiceParams(speechRate: Float, pitch: Float, autoSpeak: Boolean) {
        viewModelScope.launch { repository.setVoiceParams(speechRate, pitch, autoSpeak) }
    }

    fun setAccentTheme(theme: NeonAccentTheme) {
        viewModelScope.launch { repository.setAccentTheme(theme) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun translatePhrase(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(isTranslating = true) }
        viewModelScope.launch {
            val result = aiEngine.translatePhrase(trimmed, _uiState.value.language)
            _uiState.update {
                it.copy(
                    isTranslating = false,
                    translationResult = result.replyText
                )
            }
        }
    }

    fun generateWriterDraft(promptInput: String) {
        val trimmed = promptInput.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(isGeneratingDraft = true) }
        viewModelScope.launch {
            val lang = _uiState.value.language
            val prompt = if (lang == AppLanguage.BN) {
                "Write a polished, clear message or note in Bengali based on: $trimmed"
            } else {
                "Write a polished, concise message or email draft in English based on: $trimmed"
            }
            val result = aiEngine.processCommandOrPrompt(prompt, lang)
            _uiState.update {
                it.copy(
                    isGeneratingDraft = false,
                    writerDraft = result.replyText
                )
            }
        }
    }

    fun analyzeImageOrPrompt(promptInput: String) {
        val uri = _uiState.value.selectedImageUri
        val trimmed = promptInput.trim()
        if (uri == null && trimmed.isEmpty()) return
        _uiState.update { it.copy(isAnalyzingImage = true) }
        viewModelScope.launch {
            val bitmap = uri?.let { selectedUri ->
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.core.intents.DeviceIntentHelper.loadScaledBitmap(getApplication(), selectedUri)
                }
            }
            val result = aiEngine.analyzeImageOrPrompt(
                bitmap = bitmap,
                prompt = trimmed,
                language = _uiState.value.language
            )
            _uiState.update {
                it.copy(
                    isAnalyzingImage = false,
                    imageAnalysisResult = result.replyText
                )
            }
        }
    }

    fun askStudyHelper(topicPrompt: String) {
        val trimmed = topicPrompt.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(isGeneratingStudyAnswer = true) }
        viewModelScope.launch {
            val lang = _uiState.value.language
            val prompt = if (lang == AppLanguage.BN) {
                "একজন শিক্ষার্থীর জন্য সহজ বাংলায় সংক্ষেপে ব্যাখ্যা ও মূল পয়েন্ট দাও: $trimmed"
            } else {
                "Explain clearly for a student with key takeaways and a quick self-check question: $trimmed"
            }
            val result = aiEngine.processCommandOrPrompt(prompt, lang)
            _uiState.update {
                it.copy(
                    isGeneratingStudyAnswer = false,
                    studyAnswer = result.replyText
                )
            }
        }
    }

    fun generateNewStory(themeHint: String = "") {
        _uiState.update { it.copy(isGeneratingStory = true) }
        viewModelScope.launch {
            val lang = _uiState.value.language
            val topic = themeHint.trim()
            val prompt = if (lang == AppLanguage.BN) {
                if (topic.isEmpty()) "বাংলায় একটি ছোট, সুন্দর ও অনুপ্রেরণামূলক মৌলিক গল্প লেখো।"
                else "বাংলায় \"$topic\" বিষয়ের ওপর একটি ছোট, সুন্দর ও অনুপ্রেরণামূলক মৌলিক গল্প লেখো।"
            } else {
                if (topic.isEmpty()) "Write a short, inspiring original story in 2 concise paragraphs."
                else "Write a short, inspiring original story about \"$topic\" in 2 concise paragraphs."
            }
            val result = aiEngine.processCommandOrPrompt(prompt, lang)
            _uiState.update {
                it.copy(
                    isGeneratingStory = false,
                    generatedStoryBody = result.replyText
                )
            }
        }
    }
}
