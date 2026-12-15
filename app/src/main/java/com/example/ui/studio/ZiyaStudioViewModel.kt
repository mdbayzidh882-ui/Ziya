package com.example.ui.studio

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiAssistantEngine
import com.example.core.ai.GeneratedStory
import com.example.core.ai.HybridAiStatus
import com.example.core.ai.StoryCategory
import com.example.core.ai.StudyFocusMode
import com.example.core.ai.StudyQuizQuestion
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.ai.ZiyaStructuredContentParser
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaAdvancedStringsProvider
import com.example.core.intents.DeviceIntentHelper
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.ZiyaPreferencesRepository
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class StudioUiState(
    val language: AppLanguage = AppLanguage.EN,
    val cameraAllowed: Boolean = true,
    val memoryEnabled: Boolean = true,
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val selectedVoiceName: String? = null,
    val hybridStatus: HybridAiStatus = HybridAiStatus(),
    // Vision AI
    val visionImageUri: Uri? = null,
    val visionQuestion: String = "",
    val visionResult: String? = null,
    val visionError: String? = null,
    val isAnalyzingVision: Boolean = false,
    // Study AI
    val studyMode: StudyFocusMode = StudyFocusMode.EXPLAIN,
    val studyTopicInput: String = "",
    val studyImageUri: Uri? = null,
    val studyResult: String? = null,
    val studyQuizQuestions: List<StudyQuizQuestion> = emptyList(),
    val selectedQuizAnswers: Map<Int, Int> = emptyMap(),
    val checkedQuizQuestions: Set<Int> = emptySet(),
    val studyError: String? = null,
    val isStudyLoading: Boolean = false,
    // Story AI
    val storyCategory: StoryCategory = StoryCategory.MORAL,
    val storyTopicHint: String = "",
    val storyLanguage: AppLanguage = AppLanguage.EN,
    val currentStory: GeneratedStory = ZiyaStructuredContentParser.defaultOfflineStories().first(),
    val currentChapterIndex: Int = 0,
    val favoriteStories: List<GeneratedStory> = emptyList(),
    val libraryTab: Int = 0,
    val isGeneratingStory: Boolean = false,
    val storyError: String? = null,
    val isSpeakingStory: Boolean = false
)

class ZiyaStudioViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ZiyaPreferencesRepository = ZiyaServiceLocator.repository(application),
    private val aiEngine: AiAssistantEngine = ZiyaServiceLocator.hybridAiEngine(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val offlineSampleStories: List<GeneratedStory> = ZiyaStructuredContentParser.defaultOfflineStories()

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { saved ->
                _uiState.update { state ->
                    state.copy(
                        language = saved.language,
                        cameraAllowed = saved.cameraAllowed,
                        memoryEnabled = saved.memoryEnabled,
                        voiceSpeechRate = saved.voiceSpeechRate,
                        voicePitch = saved.voicePitch,
                        selectedVoiceName = saved.selectedVoiceName
                    )
                }
            }
        }
        viewModelScope.launch {
            aiEngine.hybridStatus.collect { status ->
                _uiState.update { it.copy(hybridStatus = status) }
            }
        }
        viewModelScope.launch {
            val savedFavorites = repository.loadFavoriteStories()
            _uiState.update { it.copy(favoriteStories = savedFavorites) }
        }
    }

    // --- Vision AI ---

    fun selectVisionImage(uri: Uri) {
        _uiState.update {
            it.copy(
                visionImageUri = uri,
                visionResult = null,
                visionError = null
            )
        }
    }

    fun removeVisionImage() {
        _uiState.update {
            it.copy(
                visionImageUri = null,
                visionResult = null,
                visionError = null
            )
        }
    }

    fun updateVisionQuestion(text: String) {
        _uiState.update { it.copy(visionQuestion = text, visionError = null) }
    }

    fun setVisionError(msg: String?) {
        _uiState.update { it.copy(visionError = msg) }
    }

    fun analyzeVisionImage(promptOverride: String? = null) {
        val state = _uiState.value
        val advStrings = ZiyaAdvancedStringsProvider.forLanguage(state.language)
        val effectiveQuestion = (promptOverride ?: state.visionQuestion).trim()
        val uri = state.visionImageUri

        if (uri == null) {
            _uiState.update { it.copy(visionError = advStrings.visionEmptyImageError) }
            return
        }

        if (promptOverride != null) {
            _uiState.update { it.copy(visionQuestion = promptOverride) }
        }

        _uiState.update {
            it.copy(
                isAnalyzingVision = true,
                visionError = null
            )
        }

        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                DeviceIntentHelper.loadScaledBitmap(getApplication(), uri)
            }
            if (bitmap == null) {
                _uiState.update {
                    it.copy(
                        isAnalyzingVision = false,
                        visionError = advStrings.visionEmptyImageError
                    )
                }
                return@launch
            }

            val response = aiEngine.analyzeImageOrPrompt(
                bitmap = bitmap,
                prompt = effectiveQuestion,
                language = _uiState.value.language
            )

            _uiState.update {
                if (response.isError) {
                    it.copy(
                        isAnalyzingVision = false,
                        visionError = response.replyText,
                        visionResult = null
                    )
                } else {
                    it.copy(
                        isAnalyzingVision = false,
                        visionError = null,
                        visionResult = response.replyText
                    )
                }
            }
        }
    }

    // --- Study AI ---

    fun setStudyMode(mode: StudyFocusMode) {
        _uiState.update { it.copy(studyMode = mode, studyError = null) }
    }

    fun updateStudyTopicInput(text: String) {
        _uiState.update { it.copy(studyTopicInput = text, studyError = null) }
    }

    fun selectStudyImage(uri: Uri) {
        _uiState.update { it.copy(studyImageUri = uri, studyError = null) }
    }

    fun removeStudyImage() {
        _uiState.update { it.copy(studyImageUri = null, studyError = null) }
    }

    fun submitStudyRequest() {
        val state = _uiState.value
        val topic = state.studyTopicInput.trim()
        val uri = state.studyImageUri
        val advStrings = ZiyaAdvancedStringsProvider.forLanguage(state.language)

        if (topic.isEmpty() && uri == null) {
            _uiState.update {
                it.copy(
                    studyError = if (state.language == AppLanguage.BN) {
                        "অনুগ্রহ করে পড়ার বিষয় লিখুন অথবা একটি ছবি সংযুক্ত করুন।"
                    } else {
                        "Please enter a study topic, math problem, or attach a study photo."
                    }
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isStudyLoading = true,
                studyError = null
            )
        }

        viewModelScope.launch {
            val bitmap = uri?.let { selected ->
                withContext(Dispatchers.IO) {
                    DeviceIntentHelper.loadScaledBitmap(getApplication(), selected)
                }
            }
            if (uri != null && bitmap == null) {
                _uiState.update {
                    it.copy(
                        isStudyLoading = false,
                        studyError = advStrings.visionEmptyImageError
                    )
                }
                return@launch
            }

            val lang = _uiState.value.language
            if (_uiState.value.studyMode == StudyFocusMode.PRACTICE_QUIZ) {
                val (response, questions) = aiEngine.generateStudyQuiz(topic, bitmap, lang)
                _uiState.update {
                    it.copy(
                        isStudyLoading = false,
                        studyError = if (response.isError) response.replyText else null,
                        studyQuizQuestions = if (questions.isNotEmpty()) questions else it.studyQuizQuestions,
                        selectedQuizAnswers = if (questions.isNotEmpty()) emptyMap() else it.selectedQuizAnswers,
                        checkedQuizQuestions = if (questions.isNotEmpty()) emptySet() else it.checkedQuizQuestions,
                        studyResult = if (questions.isNotEmpty()) response.replyText else it.studyResult
                    )
                }
            } else {
                val response = aiEngine.generateStudyAssist(
                    topic = topic,
                    mode = _uiState.value.studyMode,
                    bitmap = bitmap,
                    language = lang
                )
                _uiState.update {
                    it.copy(
                        isStudyLoading = false,
                        studyError = if (response.isError) response.replyText else null,
                        studyResult = if (response.isError) null else response.replyText
                    )
                }
            }
        }
    }

    fun selectQuizOption(questionIndex: Int, optionIndex: Int) {
        _uiState.update { state ->
            state.copy(selectedQuizAnswers = state.selectedQuizAnswers + (questionIndex to optionIndex))
        }
    }

    fun checkQuizAnswer(questionIndex: Int) {
        _uiState.update { state ->
            if (!state.selectedQuizAnswers.containsKey(questionIndex)) state
            else state.copy(checkedQuizQuestions = state.checkedQuizQuestions + questionIndex)
        }
    }

    fun saveStudyResultToMemory(onSavedFeedback: (String) -> Unit) {
        val state = _uiState.value
        val content = state.studyResult?.trim().orEmpty()
        if (content.isEmpty()) return
        if (!state.memoryEnabled) {
            onSavedFeedback(
                if (state.language == AppLanguage.BN) "গোপনীয়তা সেটিংসে স্মার্ট মেমোরি বন্ধ রয়েছে।"
                else "Smart Memory is disabled in Privacy settings."
            )
            return
        }
        viewModelScope.launch {
            val saved = repository.settingsFlow.first()
            val item = MemoryItem(id = UUID.randomUUID().toString(), content = content.take(400))
            repository.saveMemories(listOf(item) + saved.memories)
            onSavedFeedback(
                if (state.language == AppLanguage.BN) "স্মার্ট মেমোরিতে সংরক্ষণ করা হয়েছে।"
                else "Saved to Smart Memory."
            )
        }
    }

    // --- Story AI ---

    fun setStoryCategory(category: StoryCategory) {
        _uiState.update { it.copy(storyCategory = category, storyError = null) }
    }

    fun updateStoryTopicHint(hint: String) {
        _uiState.update { it.copy(storyTopicHint = hint, storyError = null) }
    }

    fun setStoryLanguage(language: AppLanguage) {
        _uiState.update { it.copy(storyLanguage = language, storyError = null) }
    }

    fun setLibraryTab(tab: Int) {
        _uiState.update { it.copy(libraryTab = tab) }
    }

    fun setSpeakingStory(speaking: Boolean) {
        _uiState.update { it.copy(isSpeakingStory = speaking) }
    }

    fun selectChapter(index: Int) {
        val maxIdx = (_uiState.value.currentStory.chapters.size - 1).coerceAtLeast(0)
        _uiState.update { it.copy(currentChapterIndex = index.coerceIn(0, maxIdx)) }
    }

    fun openStory(story: GeneratedStory) {
        _uiState.update {
            it.copy(
                currentStory = story,
                currentChapterIndex = 0,
                libraryTab = 0,
                storyError = null
            )
        }
    }

    fun generateStory() {
        val state = _uiState.value
        _uiState.update { it.copy(isGeneratingStory = true, storyError = null) }
        viewModelScope.launch {
            val (response, generated) = aiEngine.generateStructuredStory(
                category = state.storyCategory,
                topicHint = state.storyTopicHint,
                language = state.storyLanguage
            )
            _uiState.update { current ->
                if (generated != null) {
                    current.copy(
                        isGeneratingStory = false,
                        currentStory = generated,
                        currentChapterIndex = 0,
                        libraryTab = 0,
                        storyError = null
                    )
                } else {
                    current.copy(
                        isGeneratingStory = false,
                        storyError = response.replyText
                    )
                }
            }
        }
    }

    fun toggleFavoriteStory(story: GeneratedStory = _uiState.value.currentStory) {
        val currentFavs = _uiState.value.favoriteStories
        val exists = currentFavs.any { it.id == story.id }
        val updated = if (exists) {
            currentFavs.filterNot { it.id == story.id }
        } else {
            listOf(story.copy(savedAtMillis = System.currentTimeMillis())) + currentFavs
        }
        _uiState.update { it.copy(favoriteStories = updated) }
        viewModelScope.launch {
            repository.saveFavoriteStories(updated)
        }
    }

    fun deleteFavoriteStory(storyId: String) {
        val updated = _uiState.value.favoriteStories.filterNot { it.id == storyId }
        _uiState.update { it.copy(favoriteStories = updated) }
        viewModelScope.launch {
            repository.saveFavoriteStories(updated)
        }
    }
}
