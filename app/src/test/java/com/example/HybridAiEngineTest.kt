package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.ai.ApiHealthStatus
import com.example.core.ai.ConnectivityMonitor
import com.example.core.ai.HybridAiAssistantEngine
import com.example.core.ai.OfflineAssistantCore
import com.example.core.ai.OnlineAiClient
import com.example.core.ai.OnlineAiFailureException
import com.example.core.ai.OnlineFailureReason
import com.example.core.ai.OperatingMode
import com.example.core.ai.StoryCategory
import com.example.core.ai.StudyFocusMode
import com.example.core.i18n.AppLanguage
import com.example.core.privacy.ChatMessage
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCommandAction
import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeConnectivityMonitor(initialOnline: Boolean) : ConnectivityMonitor {
    private val _isOnline = MutableStateFlow(initialOnline)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    override fun currentOnline(): Boolean = _isOnline.value

    fun setOnline(online: Boolean) {
        _isOnline.value = online
    }
}

private class FakeOnlineAiClient : OnlineAiClient {
    var callCount = 0
    var nextReply: String = "Online Gemini reply"
    var nextStructuredJson: String = "{}"
    var failureToThrow: OnlineAiFailureException? = null

    override suspend fun generateSingleReply(prompt: String): String {
        callCount++
        failureToThrow?.let { throw it }
        return nextReply
    }

    override suspend fun analyzeImage(bitmap: android.graphics.Bitmap, prompt: String): String {
        callCount++
        failureToThrow?.let { throw it }
        return "Vision: $nextReply"
    }

    override suspend fun generateChatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        onStreamingChunk: (String) -> Unit
    ): String {
        callCount++
        failureToThrow?.let { throw it }
        onStreamingChunk(nextReply)
        return nextReply
    }

    override suspend fun generateStructuredJsonStream(
        prompt: String,
        schema: Schema,
        bitmap: android.graphics.Bitmap?
    ): String {
        callCount++
        failureToThrow?.let { throw it }
        return nextStructuredJson
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HybridAiEngineTest {

    @get:Rule
    val isolationRule = ZiyaTestIsolationRule()

    private val createdEngines = mutableListOf<HybridAiAssistantEngine>()

    @After
    fun tearDownEngines() {
        createdEngines.forEach { it.shutdown() }
        createdEngines.clear()
    }

    private fun createEngine(
        initialOnline: Boolean = true,
        onlineClient: FakeOnlineAiClient = FakeOnlineAiClient(),
        connectivity: FakeConnectivityMonitor = FakeConnectivityMonitor(initialOnline),
        clock: () -> Long = { 1_000_000L }
    ): Triple<HybridAiAssistantEngine, FakeConnectivityMonitor, FakeOnlineAiClient> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ZiyaPreferencesRepository(context)
        val engine = HybridAiAssistantEngine(
            repository = repo,
            connectivityMonitor = connectivity,
            onlineClient = onlineClient,
            quotaCooldownMs = 60_000L,
            clockMillis = clock
        )
        createdEngines.add(engine)
        return Triple(engine, connectivity, onlineClient)
    }

    @Test
    fun online_mode_handles_english_and_bengali_conversations_and_streaming() = runTest {
        val fakeClient = FakeOnlineAiClient().apply { nextReply = "হ্যালো! আমি Gemini ফ্রি এআই।" }
        val (engine, _, _) = createEngine(initialOnline = true, onlineClient = fakeClient)

        assertEquals(OperatingMode.ONLINE_AI, engine.hybridStatus.value.operatingMode)

        val chunks = mutableListOf<String>()
        val res = engine.chatReplyStream(
            userMessage = "বাংলাদেশের রাজধানী কী?",
            history = emptyList(),
            language = AppLanguage.BN,
            onStreamingChunk = { chunks.add(it) }
        )

        assertEquals(1, fakeClient.callCount)
        assertFalse(res.usedOfflineFallback)
        assertTrue(res.replyText.contains("Gemini"))
        assertTrue(chunks.isNotEmpty())
    }

    @Test
    fun offline_commands_work_without_calling_online_api() = runTest {
        val (engine, _, fakeClient) = createEngine(initialOnline = false)

        assertEquals(OperatingMode.OFFLINE_LOCAL, engine.hybridStatus.value.operatingMode)

        val camRes = engine.processCommandOrPrompt("Open Camera", AppLanguage.EN)
        assertEquals(VoiceCommandAction.OpenCamera, camRes.action)

        val mathRes = engine.processCommandOrPrompt("Calculate 24 * 5", AppLanguage.EN)
        assertTrue(mathRes.replyText.contains("120"))

        val timeRes = engine.processCommandOrPrompt("কয়টা বাজে", AppLanguage.BN)
        assertTrue(timeRes.replyText.contains("স্থানীয় সময় ও তারিখ"))

        val saveNoteRes = engine.processCommandOrPrompt("Note: Buy textbook", AppLanguage.EN)
        assertTrue(saveNoteRes.replyText.contains("Buy textbook"))

        val showNotesRes = engine.processCommandOrPrompt("Show notes", AppLanguage.EN)
        assertTrue(showNotesRes.replyText.contains("Buy textbook"))

        assertEquals(0, fakeClient.callCount)
    }

    @Test
    fun internet_disconnection_switches_automatically_and_recovers_when_restored() = runTest {
        val (engine, connectivity, fakeClient) = createEngine(initialOnline = true)

        assertEquals(OperatingMode.ONLINE_AI, engine.hybridStatus.value.operatingMode)

        connectivity.setOnline(false)
        val offlineRes = engine.processCommandOrPrompt("Explain quantum computing", AppLanguage.EN)
        assertEquals(OperatingMode.OFFLINE_LOCAL, engine.hybridStatus.value.operatingMode)
        assertEquals(ApiHealthStatus.OFFLINE, engine.hybridStatus.value.apiHealth)
        assertTrue(offlineRes.usedOfflineFallback)
        assertTrue(offlineRes.replyText.contains("Offline Mode"))
        assertEquals(0, fakeClient.callCount)

        connectivity.setOnline(true)
        val onlineRes = engine.processCommandOrPrompt("Explain quantum computing", AppLanguage.EN)
        assertEquals(OperatingMode.ONLINE_AI, engine.hybridStatus.value.operatingMode)
        assertEquals(ApiHealthStatus.READY, engine.hybridStatus.value.apiHealth)
        assertFalse(onlineRes.usedOfflineFallback)
        assertEquals(1, fakeClient.callCount)
    }

    @Test
    fun quota_exceeded_enters_cooldown_and_avoids_repeated_api_calls() = runTest {
        var now = 1_000_000L
        val fakeClient = FakeOnlineAiClient().apply {
            failureToThrow = OnlineAiFailureException(OnlineFailureReason.QUOTA_EXCEEDED, "429 Quota exceeded")
        }
        val (engine, _, _) = createEngine(initialOnline = true, onlineClient = fakeClient, clock = { now })

        val firstRes = engine.processCommandOrPrompt("Tell me about Mars", AppLanguage.EN)
        assertTrue(firstRes.quotaExceeded)
        assertTrue(firstRes.usedOfflineFallback)
        assertEquals(OperatingMode.QUOTA_COOLDOWN, engine.hybridStatus.value.operatingMode)
        assertEquals(ApiHealthStatus.QUOTA_EXCEEDED, engine.hybridStatus.value.apiHealth)
        assertEquals(1, fakeClient.callCount)

        // Subsequent request during cooldown must NOT call API repeatedly
        val secondRes = engine.processCommandOrPrompt("Tell me about Jupiter", AppLanguage.EN)
        assertTrue(secondRes.usedOfflineFallback)
        assertEquals(1, fakeClient.callCount)

        // Manual retry or elapsed cooldown restores Online AI when client recovers
        fakeClient.failureToThrow = null
        now += 120_000L
        val recoveredRes = engine.processCommandOrPrompt("Tell me about Saturn", AppLanguage.EN)
        assertFalse(recoveredRes.usedOfflineFallback)
        assertEquals(OperatingMode.ONLINE_AI, engine.hybridStatus.value.operatingMode)
        assertEquals(2, fakeClient.callCount)
    }

    @Test
    fun google_search_command_triggers_when_online_and_informs_when_offline() = runTest {
        val (engine, connectivity, _) = createEngine(initialOnline = true)

        val onlineSearch = engine.processCommandOrPrompt("Google search Android Compose", AppLanguage.EN)
        assertEquals(VoiceCommandAction.OpenGoogleSearch("Android Compose"), onlineSearch.action)

        connectivity.setOnline(false)
        val offlineSearch = engine.processCommandOrPrompt("Google search Android Compose", AppLanguage.EN)
        assertTrue(offlineSearch.usedOfflineFallback)
        assertTrue(offlineSearch.action == null)
    }

    @Test
    fun offline_math_evaluator_handles_precedence_and_zero_division() {
        assertEquals("14", OfflineAssistantCore.evaluateArithmetic("2 + 3 * 4"))
        assertEquals("2.5", OfflineAssistantCore.evaluateArithmetic("5 / 2"))
        assertEquals(null, OfflineAssistantCore.evaluateArithmetic("10 / 0"))
    }

    @Test
    fun auth_or_config_error_switches_to_offline_with_clear_bilingual_message() = runTest {
        val fakeClient = FakeOnlineAiClient().apply {
            failureToThrow = OnlineAiFailureException(OnlineFailureReason.AUTH_OR_CONFIG, "API_KEY_INVALID")
        }
        val (engine, _, _) = createEngine(initialOnline = true, onlineClient = fakeClient)

        val res = engine.processCommandOrPrompt("কবিতা লেখো", AppLanguage.BN)
        assertTrue(res.usedOfflineFallback)
        assertEquals(OperatingMode.OFFLINE_LOCAL, engine.hybridStatus.value.operatingMode)
        assertEquals(ApiHealthStatus.AUTH_CONFIG_ISSUE, engine.hybridStatus.value.apiHealth)
        assertTrue(res.replyText.contains("অফলাইন"))
    }

    @Test
    fun saving_local_note_respects_memory_privacy_consent() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ZiyaPreferencesRepository(context)
        repo.setMemoryEnabled(false)
        val engine = HybridAiAssistantEngine(
            repository = repo,
            connectivityMonitor = FakeConnectivityMonitor(false),
            onlineClient = FakeOnlineAiClient()
        )
        createdEngines.add(engine)

        val res = engine.processCommandOrPrompt("Note: Secret PIN 1234", AppLanguage.EN)
        assertTrue(res.replyText.contains("disabled", ignoreCase = true))
        val after = repo.settingsFlow.first()
        assertTrue(after.memories.none { it.content.contains("1234") })
        repo.setMemoryEnabled(true)
    }

    @Test
    fun analyze_image_or_prompt_supports_vision_online_and_honest_notice_offline() = runTest {
        val fakeClient = FakeOnlineAiClient().apply { nextReply = "A glowing blue robot emblem" }
        val (engine, connectivity, _) = createEngine(initialOnline = true, onlineClient = fakeClient)

        val bitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        val visionRes = engine.analyzeImageOrPrompt(bitmap, "Describe this photo", AppLanguage.EN)
        assertFalse(visionRes.isError)
        assertTrue(visionRes.replyText.contains("Vision:"))

        connectivity.setOnline(false)
        val offlineRes = engine.analyzeImageOrPrompt(bitmap, "Describe this photo", AppLanguage.BN)
        assertTrue(offlineRes.isError)
        assertTrue(offlineRes.usedOfflineFallback)
        assertTrue(offlineRes.replyText.contains("অফলাইন"))
    }

    @Test
    fun study_ai_solves_math_offline_and_generates_quiz_online() = runTest {
        val fakeClient = FakeOnlineAiClient().apply {
            nextStructuredJson = """
                {
                  "questions": [
                    {
                      "question": "What is the powerhouse of the cell?",
                      "options": ["Nucleus", "Mitochondria", "Ribosome", "Golgi"],
                      "correctIndex": 1,
                      "explanation": "Mitochondria generate ATP energy."
                    }
                  ]
                }
            """.trimIndent()
        }
        val (engine, connectivity, _) = createEngine(initialOnline = false, onlineClient = fakeClient)

        val offlineMath = engine.generateStudyAssist("25 * 4 + 10", StudyFocusMode.MATH_STEPS, null, AppLanguage.EN)
        assertFalse(offlineMath.isError)
        assertTrue(offlineMath.replyText.contains("110"))

        val offlineQuiz = engine.generateStudyQuiz("Biology cell", null, AppLanguage.EN)
        assertTrue(offlineQuiz.first.isError)
        assertTrue(offlineQuiz.second.isEmpty())

        connectivity.setOnline(true)
        val onlineQuiz = engine.generateStudyQuiz("Biology cell", null, AppLanguage.EN)
        assertFalse(onlineQuiz.first.isError)
        assertEquals(1, onlineQuiz.second.size)
        assertEquals(1, onlineQuiz.second.first().correctIndex)
    }

    @Test
    fun story_ai_parses_chaptered_story_and_persists_favorites_locally() = runTest {
        val fakeClient = FakeOnlineAiClient().apply {
            nextStructuredJson = """
                {
                  "title": "মঙ্গল গ্রহের বাগান",
                  "description": "বিজ্ঞান ও বন্ধুত্বের একটি শিক্ষামূলক গল্প।",
                  "chapters": [
                    {"chapterTitle": "অধ্যায় ১", "content": "লাল গ্রহে প্রথম বীজ রোপণ করা হলো।"},
                    {"chapterTitle": "অধ্যায় ২", "content": "সবুজ পাতা দেখে সবাই আনন্দ পেল।"}
                  ]
                }
            """.trimIndent()
        }
        val (engine, connectivity, _) = createEngine(initialOnline = true, onlineClient = fakeClient)

        val (res, story) = engine.generateStructuredStory(StoryCategory.EDUCATIONAL, "Mars garden", AppLanguage.BN)
        assertFalse(res.isError)
        assertTrue(story != null)
        assertEquals(2, story!!.chapters.size)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ZiyaPreferencesRepository(context)
        repo.saveFavoriteStories(listOf(story))
        val loaded = repo.loadFavoriteStories()
        assertEquals(1, loaded.size)
        assertEquals("মঙ্গল গ্রহের বাগান", loaded.first().title)
        repo.saveFavoriteStories(emptyList())

        connectivity.setOnline(false)
        val (offlineRes, offlineStory) = engine.generateStructuredStory(StoryCategory.MORAL, "", AppLanguage.EN)
        assertTrue(offlineRes.isError)
        assertTrue(offlineStory == null)
    }

    @Test
    fun vision_ai_reports_quota_error_clearly_without_crashing() = runTest {
        val fakeClient = FakeOnlineAiClient().apply {
            failureToThrow = OnlineAiFailureException(OnlineFailureReason.QUOTA_EXCEEDED, "429 Limit reached")
        }
        val (engine, _, _) = createEngine(initialOnline = true, onlineClient = fakeClient)
        val bitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)

        val res = engine.analyzeImageOrPrompt(bitmap, "Identify objects", AppLanguage.EN)
        assertTrue(res.isError)
        assertTrue(res.quotaExceeded)
        assertTrue(res.replyText.contains("Free Gemini API limit reached"))
    }
}
