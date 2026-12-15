package com.example.ui.home

import android.net.Uri
import com.example.core.ai.HybridAiStatus
import com.example.core.i18n.AppLanguage
import com.example.core.intents.SelectedFileInfo
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.NeonAccentTheme
import com.example.core.privacy.PlannerTask

enum class HomeSheet {
    PRIVACY,
    NOTIFICATIONS,
    SETTINGS,
    STORIES,
    TRANSLATE,
    CALCULATOR,
    PHONE_CONTROL,
    AI_IMAGE,
    AI_WRITER,
    STUDY_HELPER,
    SMART_MEMORY,
    DAILY_PLANNER,
    MEDIA_PREVIEW
}

data class HomeUiState(
    val language: AppLanguage = AppLanguage.EN,
    val statusMessage: String? = null,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isCameraActive: Boolean = false,
    val isEmergencyStopped: Boolean = false,
    val partialTranscript: String = "",
    val commandInput: String = "",
    val micAllowed: Boolean = true,
    val cameraAllowed: Boolean = true,
    val memoryEnabled: Boolean = true,
    val notifications: List<String> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val tasks: List<PlannerTask> = emptyList(),
    val activeSheet: HomeSheet? = null,
    val selectedImageUri: Uri? = null,
    val selectedFileInfo: SelectedFileInfo? = null,
    val studySecondsRemaining: Int = 25 * 60,
    val isStudyTimerRunning: Boolean = false,
    val userName: String = "Ziya Explorer",
    val userEmail: String = "explorer@ziya.ai",
    val profilePhotoUri: String? = null,
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val accentTheme: NeonAccentTheme = NeonAccentTheme.CYAN,
    val notificationsEnabled: Boolean = true,
    val translationResult: String = "",
    val isTranslating: Boolean = false,
    val writerDraft: String = "",
    val isGeneratingDraft: Boolean = false,
    val imageAnalysisResult: String = "",
    val isAnalyzingImage: Boolean = false,
    val studyAnswer: String = "",
    val isGeneratingStudyAnswer: Boolean = false,
    val generatedStoryBody: String = "",
    val isGeneratingStory: Boolean = false,
    val hybridStatus: HybridAiStatus = HybridAiStatus()
)
