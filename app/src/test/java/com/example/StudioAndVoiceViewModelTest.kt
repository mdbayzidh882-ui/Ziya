package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.core.ai.ConnectivityMonitor
import com.example.core.ai.HybridAiAssistantEngine
import com.example.core.ai.OnlineAiClient
import com.example.core.ai.OnlineAiFailureException
import com.example.core.ai.OnlineFailureReason
import com.example.core.ai.OperatingMode
import com.example.core.ai.StoryCategory
import com.example.core.ai.StudyFocusMode
import com.example.core.i18n.AppLanguage
import com.example.core.privacy.ChatMessage
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCapabilityInfo
import com.example.core.voice.VoiceOption
import com.example.ui.studio.ZiyaStudioViewModel
import com.example.ui.voice.VoiceEffect
import com.example.ui.voice.VoiceViewModel
import com.google.firebase.ai.type.Schema
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class StudioFakeConnectivity(initialOnline: Boolean) : ConnectivityMonitor {
    private val _isOnline = MutableStateFlow(initialOnline)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    override fun currentOnline(): Boolean = _isOnline.value
    fun setOnline(value: Boolean) {
        _isOnline.value = value
    }
}

private class StudioFakeOnlineClient : OnlineAiClient {
    var lastImagePrompt: String = ""
    var nextReply: String = "Photosynthesis converts sunlight into chemical energy."
    var nextImageReply: String = "Detected: Coffee mug and open science notebook on a desk."
    var nextStructuredJson: String = "{}"
    var failureToThrow: OnlineAiFailureException? = null

    override suspend fun generateSingleReply(prompt: String): String {
        failureToThrow?.let { throw it }
        return nextReply
    }

    override suspend fun analyzeImage(bitmap: Bitmap, prompt: String): String {
        lastImagePrompt = prompt
        failureToThrow?.let { throw it }
        return nextImageReply
    }

    override suspend fun generateChatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        onStreamingChunk: (String) -> Unit
    ): String {
        failureToThrow?.let { throw it }
        onStreamingChunk(nextReply)
        return nextReply
    }

    override suspend fun generateStructuredJsonStream(
        prompt: String,
        schema: Schema,
        bitmap: Bitmap?
    ): String {
        failureToThrow?.let { throw it }
        return nextStructuredJson
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioAndVoiceViewModelTest {

    @get:Rule
    val isolationRule = ZiyaTestIsolationRule()

    private lateinit var app: Application
    private lateinit var repo: ZiyaPreferencesRepository

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        repo = ZiyaPreferencesRepository(app)
    }

    private fun createTempPngUri(name: String): Uri {
        val file = File(app.cacheDir, name)
        val bmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return Uri.fromFile(file)
    }

    @Test
    fun vision_image_selection_preview_removal_analysis_and_quota_error() = runBlocking {
        val fakeClient = StudioFakeOnlineClient().apply {
            nextImageReply = "এই ছবিতে একটি বিজ্ঞান বই ও একটি ল্যাপটপ দেখা যাচ্ছে।"
        }
        val connectivity = StudioFakeConnectivity(true)
        val engine = HybridAiAssistantEngine(repo, connectivity, fakeClient)
        val vm = ZiyaStudioViewModel(app, repo, engine)

        try {
            // Requires image before analyzing
            vm.analyzeVisionImage("What is this?")
            assertNotNull(vm.uiState.value.visionError)
            assertNull(vm.uiState.value.visionResult)

            // Select real image file -> preview state set, then analyze in Bengali
            val uri = createTempPngUri("vision_test.png")
            repo.setLanguage(AppLanguage.BN)
            TestIsolationHelper.awaitCondition(failureMessage = "Language did not switch to BN") {
                vm.uiState.value.language == AppLanguage.BN
            }
            vm.selectVisionImage(uri)
            assertEquals(uri, vm.uiState.value.visionImageUri)

            vm.analyzeVisionImage("ছবিতে কী আছে?")
            TestIsolationHelper.awaitCondition(failureMessage = "Vision analysis did not finish: error=${vm.uiState.value.visionError}") {
                !vm.uiState.value.isAnalyzingVision && (vm.uiState.value.visionResult != null || vm.uiState.value.visionError != null)
            }
            assertNull(vm.uiState.value.visionError)
            assertTrue(vm.uiState.value.visionResult.orEmpty().contains("বিজ্ঞান বই"))
            assertTrue(fakeClient.lastImagePrompt.contains("বাংলায়"))

            // Removing image clears preview and old result
            vm.removeVisionImage()
            assertNull(vm.uiState.value.visionImageUri)
            assertNull(vm.uiState.value.visionResult)

            // Quota exceeded error is handled cleanly
            vm.selectVisionImage(uri)
            fakeClient.failureToThrow = OnlineAiFailureException(OnlineFailureReason.QUOTA_EXCEEDED, "429")
            vm.analyzeVisionImage("Identify objects")
            TestIsolationHelper.awaitCondition(failureMessage = "Quota error was not reported") {
                !vm.uiState.value.isAnalyzingVision && vm.uiState.value.visionError != null
            }
            assertNotNull(vm.uiState.value.visionError)
            assertNull(vm.uiState.value.visionResult)
        } finally {
            TestIsolationHelper.clearViewModel(vm)
            engine.shutdown()
        }
    }

    @Test
    fun study_ai_explanations_math_steps_study_image_notes_and_quiz_workflow() = runBlocking {
        val fakeClient = StudioFakeOnlineClient()
        val connectivity = StudioFakeConnectivity(true)
        val engine = HybridAiAssistantEngine(repo, connectivity, fakeClient)
        val vm = ZiyaStudioViewModel(app, repo, engine)

        try {
            // 1. Science explanation in Bengali
            repo.setLanguage(AppLanguage.BN)
            TestIsolationHelper.awaitCondition { vm.uiState.value.language == AppLanguage.BN }
            fakeClient.nextReply = "সালোকসংশ্লেষণ প্রক্রিয়ায় উদ্ভিদ সূর্যালোকের সাহায্যে খাদ্য তৈরি করে।"
            vm.setStudyMode(StudyFocusMode.EXPLAIN)
            vm.updateStudyTopicInput("Photosynthesis")
            vm.submitStudyRequest()
            TestIsolationHelper.awaitCondition {
                !vm.uiState.value.isStudyLoading && vm.uiState.value.studyResult != null
            }
            assertTrue(vm.uiState.value.studyResult.orEmpty().contains("সালোকসংশ্লেষণ"))

            // 2. Study image attachment & analysis
            val studyUri = createTempPngUri("study_math.png")
            vm.selectStudyImage(studyUri)
            assertEquals(studyUri, vm.uiState.value.studyImageUri)
            fakeClient.nextImageReply = "Step 1: x + 5 = 12, so x = 7."
            vm.setStudyMode(StudyFocusMode.MATH_STEPS)
            vm.updateStudyTopicInput("")
            vm.submitStudyRequest()
            TestIsolationHelper.awaitCondition(failureMessage = "Study image analysis did not return x = 7; err=${vm.uiState.value.studyError}, res=${vm.uiState.value.studyResult}") {
                !vm.uiState.value.isStudyLoading && (vm.uiState.value.studyResult?.contains("x = 7") == true || vm.uiState.value.studyError != null)
            }
            assertNull(vm.uiState.value.studyError)
            assertTrue(vm.uiState.value.studyResult.orEmpty().contains("x = 7"))
            vm.removeStudyImage()
            assertNull(vm.uiState.value.studyImageUri)

            // 3. Offline math step solver
            connectivity.setOnline(false)
            repo.setLanguage(AppLanguage.EN)
            TestIsolationHelper.awaitCondition { vm.uiState.value.language == AppLanguage.EN }
            vm.updateStudyTopicInput("18 * 3 + 6")
            vm.submitStudyRequest()
            TestIsolationHelper.awaitCondition {
                !vm.uiState.value.isStudyLoading && vm.uiState.value.studyResult?.contains("60") == true
            }
            assertTrue(vm.uiState.value.studyResult.orEmpty().contains("60"))

            // 4. Short notes + Save to Smart Memory
            connectivity.setOnline(true)
            fakeClient.nextReply = "• Earth orbits the Sun in 365.25 days."
            vm.setStudyMode(StudyFocusMode.SHORT_NOTES)
            vm.updateStudyTopicInput("Solar system GK")
            vm.submitStudyRequest()
            TestIsolationHelper.awaitCondition {
                !vm.uiState.value.isStudyLoading && vm.uiState.value.studyResult?.contains("Earth orbits") == true
            }
            var feedback = ""
            vm.saveStudyResultToMemory { feedback = it }
            TestIsolationHelper.awaitCondition { feedback.isNotEmpty() }
            assertTrue(feedback.contains("Smart Memory"))
            assertTrue(repo.settingsFlow.first().memories.any { it.content.contains("Earth orbits") })

            // 5. Practice Quiz interactive answer checking
            fakeClient.nextStructuredJson = """
                {
                  "questions": [
                    {
                      "question": "What gas do plants absorb during photosynthesis?",
                      "options": ["Oxygen", "Carbon Dioxide", "Nitrogen", "Helium"],
                      "correctIndex": 1,
                      "explanation": "Plants use CO2 and sunlight to produce glucose."
                    }
                  ]
                }
            """.trimIndent()
            vm.setStudyMode(StudyFocusMode.PRACTICE_QUIZ)
            vm.updateStudyTopicInput("Photosynthesis")
            vm.submitStudyRequest()
            TestIsolationHelper.awaitCondition {
                !vm.uiState.value.isStudyLoading && vm.uiState.value.studyQuizQuestions.isNotEmpty()
            }
            assertEquals(1, vm.uiState.value.studyQuizQuestions.size)
            vm.selectQuizOption(0, 1)
            vm.checkQuizAnswer(0)
            assertTrue(0 in vm.uiState.value.checkedQuizQuestions)
        } finally {
            TestIsolationHelper.clearViewModel(vm)
            engine.shutdown()
        }
    }

    @Test
    fun story_ai_generates_categories_chapters_and_saves_favorites_locally() = runBlocking {
        val fakeClient = StudioFakeOnlineClient().apply {
            nextStructuredJson = """
                {
                  "title": "The Echoing Cave",
                  "description": "A mystery adventure in Sylhet hills.",
                  "chapters": [
                    {"chapterTitle": "Chapter 1: Misty Trail", "content": "Two friends followed a glowing compass."},
                    {"chapterTitle": "Chapter 2: Crystal Chamber", "content": "They discovered ancient carvings."}
                  ]
                }
            """.trimIndent()
        }
        val connectivity = StudioFakeConnectivity(true)
        val engine = HybridAiAssistantEngine(repo, connectivity, fakeClient)
        val vm = ZiyaStudioViewModel(app, repo, engine)

        try {
            assertTrue(vm.offlineSampleStories.any { it.category == StoryCategory.MORAL })
            assertTrue(vm.offlineSampleStories.any { it.category == StoryCategory.ADVENTURE })
            assertTrue(vm.offlineSampleStories.any { it.category == StoryCategory.MYSTERY })
            assertTrue(vm.offlineSampleStories.any { it.category == StoryCategory.EDUCATIONAL })

            TestIsolationHelper.awaitCondition {
                vm.uiState.value.hybridStatus.operatingMode == OperatingMode.ONLINE_AI
            }

            vm.setStoryCategory(StoryCategory.MYSTERY)
            vm.setStoryLanguage(AppLanguage.EN)
            vm.updateStoryTopicHint("Sylhet cave")
            vm.generateStory()
            TestIsolationHelper.awaitCondition {
                !vm.uiState.value.isGeneratingStory && vm.uiState.value.currentStory.title == "The Echoing Cave"
            }

            assertEquals("The Echoing Cave", vm.uiState.value.currentStory.title)
            assertEquals(2, vm.uiState.value.currentStory.chapters.size)
            vm.selectChapter(1)
            assertEquals(1, vm.uiState.value.currentChapterIndex)

            vm.toggleFavoriteStory()
            TestIsolationHelper.awaitCondition {
                vm.uiState.value.favoriteStories.size == 1 && repo.loadFavoriteStories().size == 1
            }
            assertEquals(1, repo.loadFavoriteStories().size)

            vm.deleteFavoriteStory(vm.uiState.value.currentStory.id)
            TestIsolationHelper.awaitCondition {
                vm.uiState.value.favoriteStories.isEmpty() && repo.loadFavoriteStories().isEmpty()
            }
            assertEquals(0, repo.loadFavoriteStories().size)
        } finally {
            TestIsolationHelper.clearViewModel(vm)
            engine.shutdown()
        }
    }

    @Test
    fun voice_viewmodel_supports_bn_en_repeat_speed_voice_picker_and_mic_privacy() = runBlocking {
        val fakeClient = StudioFakeOnlineClient().apply {
            nextReply = "আমি আপনাকে সাহায্য করতে প্রস্তুত।"
        }
        val connectivity = StudioFakeConnectivity(true)
        val engine = HybridAiAssistantEngine(repo, connectivity, fakeClient)
        val vm = VoiceViewModel(app, repo, engine)

        val emittedEffects = mutableListOf<VoiceEffect>()
        val collectJob = launch(Dispatchers.Unconfined) {
            vm.effects.collect { emittedEffects.add(it) }
        }

        try {
            // Update available voices & verify state
            vm.onCapabilitiesUpdated(
                VoiceCapabilityInfo(
                    hasOfflineBengaliTts = true,
                    selectedVoiceName = "bn-bd-x-ban-local",
                    availableVoicesForLang = listOf(
                        VoiceOption("bn-bd-x-ban-local", "bn-BD", true, "V1 bn-BD (Offline)")
                    )
                )
            )
            assertTrue(vm.uiState.value.hasOfflineBengaliTts)
            assertEquals(1, vm.uiState.value.availableVoices.size)

            // Speed & voice selection persist
            vm.setSpeechSpeed(1.25f)
            vm.selectVoice("bn-bd-x-ban-local")
            TestIsolationHelper.awaitCondition {
                vm.uiState.value.voiceSpeechRate == 1.25f && vm.uiState.value.selectedVoiceName == "bn-bd-x-ban-local"
            }

            // Bengali reply emits SpeakText, then mute + repeat unmutes & speaks again
            repo.setLanguage(AppLanguage.BN)
            TestIsolationHelper.awaitCondition { vm.uiState.value.language == AppLanguage.BN }
            vm.processSpokenOrTypedInput("তুমি কেমন আছো?")
            TestIsolationHelper.awaitCondition {
                emittedEffects.any { it is VoiceEffect.SpeakText && it.language == AppLanguage.BN }
            }

            vm.toggleMute()
            assertTrue(vm.uiState.value.isMuted)
            emittedEffects.clear()
            vm.repeatLastReply()
            TestIsolationHelper.awaitCondition {
                emittedEffects.any { it is VoiceEffect.SpeakText && it.text.contains("প্রস্তুত") }
            }
            assertFalse(vm.uiState.value.isMuted)

            // Privacy lock stops mic and notifies user
            vm.setMicAllowed(false)
            TestIsolationHelper.awaitCondition { !vm.uiState.value.micAllowed }
            vm.notifyMicLocked()
            assertNotNull(vm.uiState.value.feedbackMessage)
        } finally {
            collectJob.cancel()
            TestIsolationHelper.clearViewModel(vm)
            engine.shutdown()
        }
    }
}
