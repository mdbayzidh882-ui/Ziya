package com.example.core.ai

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.example.core.i18n.AppLanguage
import com.example.core.privacy.ChatMessage
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCommandAction
import com.example.core.voice.VoiceCommandParser
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "ZiyaHybridAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DEFAULT_QUOTA_COOLDOWN_MS = 5 * 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val QUOTA_PHRASES = listOf("quota", "resource exhausted", "resource_exhausted", "rate limit", "too many requests", "429")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class OperatingMode {
    ONLINE_AI,
    OFFLINE_LOCAL,
    QUOTA_COOLDOWN
}

enum class ApiHealthStatus {
    READY,
    OFFLINE,
    QUOTA_EXCEEDED,
    NETWORK_ERROR,
    AUTH_CONFIG_ISSUE
}

data class HybridAiStatus(
    val isInternetAvailable: Boolean = true,
    val operatingMode: OperatingMode = OperatingMode.ONLINE_AI,
    val apiHealth: ApiHealthStatus = ApiHealthStatus.READY,
    val manualOfflineOverride: Boolean = false,
    val quotaCooldownUntilMillis: Long = 0L,
    val freeTierRequestsToday: Int = 0,
    val activeModelLabel: String = "Gemini Free Tier",
    val lastStatusBanner: String? = null
)

data class AiEngineMetadata(
    val engineName: String,
    val isCloudConnected: Boolean,
    val supportsVoiceCommands: Boolean,
    val supportedLanguages: List<AppLanguage>
)

data class AiAssistantResponse(
    val replyText: String,
    val speakText: String? = null,
    val action: VoiceCommandAction? = null,
    val isError: Boolean = false,
    val usedOfflineFallback: Boolean = false,
    val quotaExceeded: Boolean = false
)

enum class OnlineFailureReason {
    QUOTA_EXCEEDED,
    NETWORK_OR_TIMEOUT,
    AUTH_OR_CONFIG,
    EMPTY_OR_OTHER
}

class OnlineAiFailureException(
    val reason: OnlineFailureReason,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

interface OnlineAiClient {
    suspend fun generateSingleReply(prompt: String): String
    suspend fun analyzeImage(bitmap: Bitmap, prompt: String): String
    suspend fun generateChatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        onStreamingChunk: (String) -> Unit
    ): String
    suspend fun generateStructuredJsonStream(
        prompt: String,
        schema: Schema,
        bitmap: Bitmap? = null
    ): String
}

interface AiAssistantEngine {
    val metadata: AiEngineMetadata
    val hybridStatus: StateFlow<HybridAiStatus>

    fun setManualOfflineMode(offline: Boolean)
    fun retryOnlineMode()

    suspend fun processCommandOrPrompt(
        input: String,
        language: AppLanguage
    ): AiAssistantResponse

    suspend fun translatePhrase(
        phrase: String,
        targetLanguageHint: AppLanguage
    ): AiAssistantResponse

    suspend fun chatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        onStreamingChunk: (String) -> Unit
    ): AiAssistantResponse

    suspend fun analyzeImageOrPrompt(
        bitmap: Bitmap?,
        prompt: String,
        language: AppLanguage
    ): AiAssistantResponse

    suspend fun generateStudyAssist(
        topic: String,
        mode: StudyFocusMode,
        bitmap: Bitmap?,
        language: AppLanguage
    ): AiAssistantResponse

    suspend fun generateStudyQuiz(
        topic: String,
        bitmap: Bitmap?,
        language: AppLanguage
    ): Pair<AiAssistantResponse, List<StudyQuizQuestion>>

    suspend fun generateStructuredStory(
        category: StoryCategory,
        topicHint: String,
        language: AppLanguage
    ): Pair<AiAssistantResponse, GeneratedStory?>
}

/**
 * Free-tier Firebase AI Logic client (billing NOT required: gemini-4-hydrogen -> gemini-3.5-flash-lite).
 */
class FirebaseOnlineAiClient : OnlineAiClient {

    private val systemPrompt = content {
        text(
            """
            You are Ziya, a helpful, warm, and intelligent female AI assistant in the Ziya AI Android app.
            You communicate fluently in both Bengali (বাংলা) and English, matching the user's language naturally.
            Keep answers concise, accurate, friendly, and well-structured for mobile reading and optional voice playback.
            Privacy rule: Never invent, guess, or claim to remember personal facts, preferences, or saved notes that were not explicitly provided in this conversation.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryFreeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackFreeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun classifyFailure(e: Exception): OnlineFailureReason {
        if (e is QuotaExceededException) return OnlineFailureReason.QUOTA_EXCEEDED
        val msg = e.message.orEmpty().lowercase()
        if (QUOTA_PHRASES.any { it in msg }) return OnlineFailureReason.QUOTA_EXCEEDED
        if ("app check" in msg || "api key" in msg || "api_key" in msg ||
            "permission denied" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)
        ) {
            return OnlineFailureReason.AUTH_OR_CONFIG
        }
        if (e is RequestTimeoutException || e is TimeoutCancellationException || e is IOException ||
            "unable to resolve host" in msg || "timeout" in msg || "network" in msg
        ) {
            return OnlineFailureReason.NETWORK_OR_TIMEOUT
        }
        return OnlineFailureReason.EMPTY_OR_OTHER
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryFreeModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Free Tier model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw OnlineAiFailureException(classifyFailure(e), e.localizedMessage ?: "AI request failed", e)
            }
            Log.w(TAG, "Primary Free Tier model hit transient error; failing over to gemini-3.5-flash-lite", e)
        }

        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackFreeModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            throw OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, "Request timed out", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw OnlineAiFailureException(classifyFailure(e), e.localizedMessage ?: "AI request failed", e)
        }
    }

    override suspend fun generateSingleReply(prompt: String): String {
        val text = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { if (it.isNotEmpty()) buffer.append(it) }
            }
            buffer.toString().trim()
        }
        if (text.isBlank()) {
            throw OnlineAiFailureException(OnlineFailureReason.EMPTY_OR_OTHER, "Model returned an empty response.")
        }
        return text
    }

    override suspend fun analyzeImage(bitmap: Bitmap, prompt: String): String {
        val multimodalPrompt = content {
            image(bitmap)
            text(prompt)
        }
        val text = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(multimodalPrompt).collect { chunk ->
                chunk.text?.let { if (it.isNotEmpty()) buffer.append(it) }
            }
            buffer.toString().trim()
        }
        if (text.isBlank()) {
            throw OnlineAiFailureException(OnlineFailureReason.EMPTY_OR_OTHER, "Model returned an empty response.")
        }
        return text
    }

    override suspend fun generateChatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        onStreamingChunk: (String) -> Unit
    ): String {
        val chatHistory = history
            .dropLast(1)
            .filter { !it.isSampleNotice && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isFromUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
        if (fullText.isBlank()) {
            throw OnlineAiFailureException(OnlineFailureReason.EMPTY_OR_OTHER, "Model returned an empty response.")
        }
        return fullText
    }

    override suspend fun generateStructuredJsonStream(
        prompt: String,
        schema: Schema,
        bitmap: Bitmap?
    ): String {
        val modelSpecs = listOf(
            "gemini-4-hydrogen" to ThinkingLevel.LOW,
            "gemini-3.5-flash-lite" to ThinkingLevel.MINIMAL
        )
        var lastError: Exception? = null
        val inputContent = content {
            if (bitmap != null) image(bitmap)
            text(prompt)
        }

        for ((idx, spec) in modelSpecs.withIndex()) {
            val (modelName, level) = spec
            val timeoutMs = if (idx == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS
            try {
                val structuredModel = Firebase.ai.generativeModel(
                    modelName = modelName,
                    systemInstruction = systemPrompt,
                    generationConfig = generationConfig {
                        responseMimeType = "application/json"
                        responseSchema = schema
                        maxOutputTokens = 4096
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = level
                        }
                    }
                )
                val result = withTimeout(timeoutMs) {
                    val buffer = StringBuilder()
                    structuredModel.generateContentStream(inputContent).collect { chunk ->
                        chunk.text?.let { if (it.isNotEmpty()) buffer.append(it) }
                    }
                    buffer.toString().trim()
                }
                if (result.isNotBlank()) return result
                throw OnlineAiFailureException(OnlineFailureReason.EMPTY_OR_OTHER, "Model returned empty JSON.")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, "Request timed out", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: OnlineAiFailureException) {
                lastError = e
                if (idx == 0 && e.reason == OnlineFailureReason.QUOTA_EXCEEDED) continue
                if (idx == 1) throw e
            } catch (e: Exception) {
                if (idx == 0 && isTransientAiFailure(e)) {
                    lastError = e
                    continue
                }
                throw OnlineAiFailureException(classifyFailure(e), e.localizedMessage ?: "Structured AI failed", e)
            }
        }
        throw (lastError as? OnlineAiFailureException)
            ?: OnlineAiFailureException(OnlineFailureReason.EMPTY_OR_OTHER, lastError?.localizedMessage ?: "Structured AI failed", lastError)
    }
}

class HybridAiAssistantEngine(
    private val repository: ZiyaPreferencesRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val onlineClient: OnlineAiClient = FirebaseOnlineAiClient(),
    private val quotaCooldownMs: Long = DEFAULT_QUOTA_COOLDOWN_MS,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) : AiAssistantEngine {

    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var latestMemoryEnabled: Boolean = true
    @Volatile
    private var latestMemories: List<MemoryItem> = emptyList()
    @Volatile
    private var latestTasks: List<com.example.core.privacy.PlannerTask> = emptyList()
    @Volatile
    private var pendingManualOffline: Boolean? = null

    private val _hybridStatus = MutableStateFlow(
        HybridAiStatus(
            isInternetAvailable = connectivityMonitor.currentOnline(),
            operatingMode = if (connectivityMonitor.currentOnline()) {
                OperatingMode.ONLINE_AI
            } else {
                OperatingMode.OFFLINE_LOCAL
            },
            apiHealth = if (connectivityMonitor.currentOnline()) {
                ApiHealthStatus.READY
            } else {
                ApiHealthStatus.OFFLINE
            }
        )
    )
    override val hybridStatus: StateFlow<HybridAiStatus> = _hybridStatus.asStateFlow()

    override val metadata: AiEngineMetadata
        get() = AiEngineMetadata(
            engineName = if (_hybridStatus.value.operatingMode == OperatingMode.ONLINE_AI) {
                "Ziya Hybrid AI (Gemini Free Tier)"
            } else {
                "Ziya Hybrid AI (Offline Local Engine)"
            },
            isCloudConnected = _hybridStatus.value.operatingMode == OperatingMode.ONLINE_AI,
            supportsVoiceCommands = true,
            supportedLanguages = listOf(AppLanguage.EN, AppLanguage.BN)
        )

    init {
        engineScope.launch {
            connectivityMonitor.isOnline.collect { online ->
                recomputeMode(online = online)
            }
        }
        engineScope.launch {
            repository.settingsFlow.collect { saved ->
                latestMemoryEnabled = saved.memoryEnabled
                latestMemories = saved.memories
                latestTasks = saved.tasks
                val targetPending = pendingManualOffline
                val effectiveOffline = if (targetPending != null) {
                    if (saved.manualOfflineOverride == targetPending) {
                        pendingManualOffline = null
                    }
                    targetPending
                } else {
                    saved.manualOfflineOverride
                }
                _hybridStatus.update {
                    it.copy(
                        freeTierRequestsToday = saved.freeTierRequestsToday,
                        manualOfflineOverride = effectiveOffline
                    )
                }
                recomputeMode(online = connectivityMonitor.currentOnline())
            }
        }
    }

    private fun recomputeMode(online: Boolean) {
        val now = clockMillis()
        _hybridStatus.update { current ->
            val cooldownActive = current.quotaCooldownUntilMillis > now
            val nextMode = when {
                current.manualOfflineOverride || !online -> OperatingMode.OFFLINE_LOCAL
                cooldownActive -> OperatingMode.QUOTA_COOLDOWN
                else -> OperatingMode.ONLINE_AI
            }
            val nextHealth = when {
                !online -> ApiHealthStatus.OFFLINE
                cooldownActive -> ApiHealthStatus.QUOTA_EXCEEDED
                current.manualOfflineOverride -> ApiHealthStatus.OFFLINE
                current.apiHealth == ApiHealthStatus.OFFLINE || current.apiHealth == ApiHealthStatus.QUOTA_EXCEEDED ->
                    ApiHealthStatus.READY
                else -> current.apiHealth
            }
            current.copy(
                isInternetAvailable = online,
                operatingMode = nextMode,
                apiHealth = nextHealth,
                quotaCooldownUntilMillis = if (cooldownActive) current.quotaCooldownUntilMillis else 0L
            )
        }
    }

    override fun setManualOfflineMode(offline: Boolean) {
        pendingManualOffline = offline
        _hybridStatus.update { it.copy(manualOfflineOverride = offline) }
        recomputeMode(online = connectivityMonitor.currentOnline())
        engineScope.launch {
            repository.setManualOfflineOverride(offline)
        }
    }

    override fun retryOnlineMode() {
        pendingManualOffline = false
        val online = connectivityMonitor.currentOnline()
        _hybridStatus.update {
            it.copy(
                isInternetAvailable = online,
                manualOfflineOverride = false,
                quotaCooldownUntilMillis = 0L,
                apiHealth = if (online) ApiHealthStatus.READY else ApiHealthStatus.OFFLINE,
                operatingMode = if (online) OperatingMode.ONLINE_AI else OperatingMode.OFFLINE_LOCAL,
                lastStatusBanner = null
            )
        }
        engineScope.launch {
            repository.setManualOfflineOverride(false)
        }
    }

    fun shutdown() {
        engineScope.cancel()
        connectivityMonitor.release()
    }

    private fun canAttemptOnlineApi(): Boolean {
        val online = connectivityMonitor.currentOnline()
        recomputeMode(online)
        val status = _hybridStatus.value
        return online && !status.manualOfflineOverride && status.operatingMode == OperatingMode.ONLINE_AI
    }

    private suspend fun buildOfflineSnapshot(isOnlineNow: Boolean): OfflineContextSnapshot {
        val currentSettings = repository.settingsFlow.first()
        latestMemories = currentSettings.memories
        latestTasks = currentSettings.tasks
        latestMemoryEnabled = currentSettings.memoryEnabled
        return OfflineContextSnapshot(
            isOnline = isOnlineNow,
            memories = currentSettings.memories,
            tasks = currentSettings.tasks,
            onSaveNote = { note ->
                val fresh = repository.settingsFlow.first()
                if (!fresh.memoryEnabled || note.isBlank()) {
                    false
                } else {
                    val updated = listOf(MemoryItem(id = UUID.randomUUID().toString(), content = note)) + fresh.memories
                    latestMemories = updated
                    repository.saveMemories(updated)
                    true
                }
            }
        )
    }

    override suspend fun processCommandOrPrompt(
        input: String,
        language: AppLanguage
    ): AiAssistantResponse {
        val action = VoiceCommandParser.parse(input)
        val isBn = language == AppLanguage.BN || input.any { it in '\u0980'..'\u09FF' }
        val onlineNow = connectivityMonitor.currentOnline()

        // Local device commands & built-in offline utilities execute directly without wasting free quota
        if (action !is VoiceCommandAction.Unknown && action !is VoiceCommandAction.OpenTranslate) {
            return OfflineAssistantCore.handleAction(
                action = action,
                language = language,
                snapshot = buildOfflineSnapshot(onlineNow)
            )
        }

        if (action is VoiceCommandAction.OpenTranslate) {
            return OfflineAssistantCore.handleAction(
                action = action,
                language = language,
                snapshot = buildOfflineSnapshot(onlineNow)
            )
        }

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            return OfflineAssistantCore.handleOfflineConversationOrFallback(input, language, banner)
        }

        return try {
            val promptWithHint = if (isBn) {
                "Respond concisely in natural Bengali (or bilingual if requested): $input"
            } else {
                "Respond concisely in English: $input"
            }
            val text = onlineClient.generateSingleReply(promptWithHint)
            onOnlineSuccess()
            AiAssistantResponse(replyText = text, speakText = text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            handleOnlineFailureFallback(input, language, e, isBn)
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "AI Error", e)
            handleOnlineFailureFallback(input, language, wrapped, isBn)
        }
    }

    override suspend fun translatePhrase(
        phrase: String,
        targetLanguageHint: AppLanguage
    ): AiAssistantResponse {
        val trimmed = phrase.trim()
        if (trimmed.isEmpty()) {
            return AiAssistantResponse(replyText = "")
        }
        val hasBengali = trimmed.any { it in '\u0980'..'\u09FF' }
        val isBnUi = targetLanguageHint == AppLanguage.BN

        if (!canAttemptOnlineApi()) {
            val dictResult = OfflineAssistantCore.translateOfflinePhrase(trimmed, targetLanguageHint)
            return AiAssistantResponse(
                replyText = dictResult,
                speakText = dictResult,
                usedOfflineFallback = true
            )
        }

        val prompt = if (hasBengali) {
            "Translate this Bengali text accurately to natural English. Return only the translation: $trimmed"
        } else {
            "Translate this English text accurately to natural Bengali (বাংলা). Return only the translation: $trimmed"
        }

        return try {
            val result = onlineClient.generateSingleReply(prompt)
            onOnlineSuccess()
            AiAssistantResponse(replyText = result, speakText = result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            recordOnlineFailure(e, isBnUi)
            val dictResult = OfflineAssistantCore.translateOfflinePhrase(trimmed, targetLanguageHint)
            AiAssistantResponse(
                replyText = dictResult,
                speakText = dictResult,
                usedOfflineFallback = true,
                quotaExceeded = e.reason == OnlineFailureReason.QUOTA_EXCEEDED
            )
        }
    }

    override suspend fun chatReplyStream(
        userMessage: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        onStreamingChunk: (String) -> Unit
    ): AiAssistantResponse {
        val action = VoiceCommandParser.parse(userMessage)
        val isBn = language == AppLanguage.BN || userMessage.any { it in '\u0980'..'\u09FF' }
        val onlineNow = connectivityMonitor.currentOnline()

        if (action !is VoiceCommandAction.Unknown && action !is VoiceCommandAction.StartConversation &&
            action !is VoiceCommandAction.OpenTranslate
        ) {
            val localRes = OfflineAssistantCore.handleAction(
                action = action,
                language = language,
                snapshot = buildOfflineSnapshot(onlineNow)
            )
            onStreamingChunk(localRes.replyText)
            return localRes
        }

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            val offlineRes = OfflineAssistantCore.handleOfflineConversationOrFallback(userMessage, language, banner)
            onStreamingChunk(offlineRes.replyText)
            return offlineRes
        }

        return try {
            val fullText = onlineClient.generateChatReplyStream(
                userMessage = userMessage,
                history = history,
                onStreamingChunk = onStreamingChunk
            )
            onOnlineSuccess()
            AiAssistantResponse(replyText = fullText, speakText = fullText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            val fallback = handleOnlineFailureFallback(userMessage, language, e, isBn)
            onStreamingChunk(fallback.replyText)
            fallback
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "AI Error", e)
            val fallback = handleOnlineFailureFallback(userMessage, language, wrapped, isBn)
            onStreamingChunk(fallback.replyText)
            fallback
        }
    }

    override suspend fun analyzeImageOrPrompt(
        bitmap: Bitmap?,
        prompt: String,
        language: AppLanguage
    ): AiAssistantResponse {
        val isBn = language == AppLanguage.BN || prompt.any { it in '\u0980'..'\u09FF' }
        val cleanPrompt = prompt.trim().ifEmpty {
            if (isBn) "এই ছবিটি বিস্তারিতভাবে বর্ণনা করো।" else "Describe this photo clearly and concisely."
        }

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            val offlineMsg = if (isBn) {
                "$banner\n\nঅফলাইন মোডে ছবির ভিশন বিশ্লেষণ বা এআই প্রম্পট তৈরি করা যায় না। ফ্রি Gemini Vision ব্যবহার করতে ইন্টারনেট সংযোগ চালু করুন।"
            } else {
                "$banner\n\nVision photo analysis and AI art prompt generation require an active internet connection for Gemini Free Tier. You can still preview photos safely offline."
            }
            return AiAssistantResponse(
                replyText = offlineMsg,
                speakText = null,
                usedOfflineFallback = true,
                isError = true
            )
        }

        return try {
            val effectivePrompt = if (bitmap != null) {
                if (isBn) "বাংলায় উত্তর দাও: $cleanPrompt" else cleanPrompt
            } else {
                if (isBn) {
                    "নিচের আইডিয়া থেকে একটি বিস্তারিত ও সুন্দর এআই ইমেজ জেনারেশন প্রম্পট তৈরি করো (ইংরেজি প্রম্পট ও সংক্ষিপ্ত বাংলা ব্যাখ্যা সহ): $cleanPrompt"
                } else {
                    "Turn this idea into a rich, detailed AI image generation prompt (lighting, composition, style, mood) plus a short caption: $cleanPrompt"
                }
            }
            val result = if (bitmap != null) {
                onlineClient.analyzeImage(bitmap, effectivePrompt)
            } else {
                onlineClient.generateSingleReply(effectivePrompt)
            }
            onOnlineSuccess()
            AiAssistantResponse(replyText = result, speakText = result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            val banner = recordOnlineFailure(e, isBn)
            AiAssistantResponse(
                replyText = banner,
                usedOfflineFallback = true,
                quotaExceeded = e.reason == OnlineFailureReason.QUOTA_EXCEEDED,
                isError = true
            )
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "Vision Error", e)
            val banner = recordOnlineFailure(wrapped, isBn)
            AiAssistantResponse(
                replyText = banner,
                usedOfflineFallback = true,
                isError = true
            )
        }
    }

    override suspend fun generateStudyAssist(
        topic: String,
        mode: StudyFocusMode,
        bitmap: Bitmap?,
        language: AppLanguage
    ): AiAssistantResponse {
        val cleanTopic = topic.trim()
        val isBn = language == AppLanguage.BN || cleanTopic.any { it in '\u0980'..'\u09FF' }

        val evaluatedMath = if (mode == StudyFocusMode.MATH_STEPS && bitmap == null && cleanTopic.isNotEmpty()) {
            OfflineAssistantCore.evaluateArithmetic(cleanTopic)
        } else {
            null
        }

        if (evaluatedMath != null && !canAttemptOnlineApi()) {
            val offlineMath = buildOfflineMathSteps(cleanTopic, evaluatedMath, isBn)
            return AiAssistantResponse(
                replyText = offlineMath,
                speakText = offlineMath,
                usedOfflineFallback = true
            )
        }

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            val msg = if (isBn) {
                "$banner\n\nঅফলাইন মোডে সম্পূর্ণ স্টাডি ব্যাখ্যা বা ছবির অঙ্ক সমাধান পাওয়া যায় না। ফ্রি Gemini স্টাডি সহায়তা ব্যবহার করতে ইন্টারনেট চালু করুন।"
            } else {
                "$banner\n\nFull Study AI explanations and study photo analysis require an internet connection on Gemini Free Tier. Basic arithmetic (like 24 * 5) still solves offline."
            }
            return AiAssistantResponse(
                replyText = msg,
                usedOfflineFallback = true,
                isError = true
            )
        }

        val effectiveTopic = cleanTopic.ifEmpty {
            if (isBn) "এই ছবির পাঠ্য ও প্রশ্নটি সহজভাবে সমাধান ও ব্যাখ্যা করো।"
            else "Explain the problem or concepts shown in this study photo clearly."
        }
        val prompt = when (mode) {
            StudyFocusMode.EXPLAIN -> if (isBn) {
                "একজন শিক্ষার্থীর জন্য নিচের বিষয়টি সহজ, পরিষ্কার বাংলায় উদাহরণসহ ব্যাখ্যা করো: $effectiveTopic"
            } else {
                "Explain this topic clearly in simple English for a student with a helpful example: $effectiveTopic"
            }
            StudyFocusMode.MATH_STEPS -> if (isBn) {
                "নিচের গণিত সমস্যাটি ধাপে ধাপে সহজ বাংলায় সমাধান করো এবং শেষে চূড়ান্ত উত্তর লেখো: $effectiveTopic"
            } else {
                "Solve this mathematics problem step-by-step clearly, showing formulas and the final answer: $effectiveTopic"
            }
            StudyFocusMode.SHORT_NOTES -> if (isBn) {
                "নিচের বিষয়ের ওপর সংক্ষিপ্ত, গুছানো স্টাডি নোট ও ৫টি মূল বুলেট পয়েন্ট বাংলায় লেখো: $effectiveTopic"
            } else {
                "Create concise study notes with key formulas/facts and 5 quick revision bullet points on: $effectiveTopic"
            }
            StudyFocusMode.PRACTICE_QUIZ -> if (isBn) {
                "নিচের বিষয়ের ওপর সংক্ষিপ্ত ব্যাখ্যা দাও: $effectiveTopic"
            } else {
                "Give a concise study summary on: $effectiveTopic"
            }
        }

        return try {
            val text = if (bitmap != null) {
                onlineClient.analyzeImage(bitmap, prompt)
            } else {
                onlineClient.generateSingleReply(prompt)
            }
            onOnlineSuccess()
            AiAssistantResponse(replyText = text, speakText = text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            val banner = recordOnlineFailure(e, isBn)
            if (evaluatedMath != null) {
                val offlineMath = "$banner\n\n${buildOfflineMathSteps(cleanTopic, evaluatedMath, isBn)}"
                AiAssistantResponse(replyText = offlineMath, speakText = offlineMath, usedOfflineFallback = true)
            } else {
                AiAssistantResponse(
                    replyText = banner,
                    usedOfflineFallback = true,
                    quotaExceeded = e.reason == OnlineFailureReason.QUOTA_EXCEEDED,
                    isError = true
                )
            }
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "Study AI Error", e)
            val banner = recordOnlineFailure(wrapped, isBn)
            if (evaluatedMath != null) {
                val offlineMath = "$banner\n\n${buildOfflineMathSteps(cleanTopic, evaluatedMath, isBn)}"
                AiAssistantResponse(replyText = offlineMath, speakText = offlineMath, usedOfflineFallback = true)
            } else {
                AiAssistantResponse(replyText = banner, usedOfflineFallback = true, isError = true)
            }
        }
    }

    private fun buildOfflineMathSteps(expression: String, answer: String, isBn: Boolean): String = if (isBn) {
        "অফলাইন গণিত সমাধান:\n• সমস্যা: $expression\n• ধাপ ১: সংখ্যা ও চিহ্ন আলাদা করে বদমাশ (BODMAS) নিয়মে হিসাব করা হয়েছে।\n• ধাপ ২: চূড়ান্ত উত্তর = $answer"
    } else {
        "Offline Math Steps:\n• Expression: $expression\n• Step 1: Applied operator precedence (× and ÷ before + and -).\n• Step 2: Final Answer = $answer"
    }

    override suspend fun generateStudyQuiz(
        topic: String,
        bitmap: Bitmap?,
        language: AppLanguage
    ): Pair<AiAssistantResponse, List<StudyQuizQuestion>> {
        val cleanTopic = topic.trim()
        val isBn = language == AppLanguage.BN || cleanTopic.any { it in '\u0980'..'\u09FF' }

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            val msg = if (isBn) {
                "$banner\n\nঅনুশীলন কুইজ তৈরি করতে ইন্টারনেট সংযোগ প্রয়োজন।"
            } else {
                "$banner\n\nPractice quiz generation requires an active internet connection for Gemini Free Tier."
            }
            return AiAssistantResponse(replyText = msg, usedOfflineFallback = true, isError = true) to emptyList()
        }

        val quizSchema = Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "correctIndex" to Schema.integer(),
                            "explanation" to Schema.string()
                        )
                    )
                )
            )
        )

        val effectiveTopic = cleanTopic.ifEmpty {
            if (isBn) "এই স্টাডি ছবির বিষয়বস্তু" else "the concepts in this study image"
        }
        val prompt = if (isBn) {
            "নিচের বিষয়ের ওপর শিক্ষার্থীদের অনুশীলনের জন্য ৩টি বহুনির্বাচনী (MCQ) প্রশ্ন বাংলায় তৈরি করো। প্রতিটি প্রশ্নে ৪টি বিকল্প, সঠিক সূচক (0-3) এবং সংক্ষিপ্ত ব্যাখ্যা দাও। এগুলো কেবল অনুশীলনের জন্য। বিষয়: $effectiveTopic"
        } else {
            "Create 3 multiple-choice practice quiz questions for self-study on: $effectiveTopic. Provide 4 options per question, 0-based correctIndex, and a brief educational explanation."
        }

        return try {
            val json = onlineClient.generateStructuredJsonStream(prompt = prompt, schema = quizSchema, bitmap = bitmap)
            val questions = ZiyaStructuredContentParser.parseQuizJson(json)
            if (questions.isEmpty()) {
                val emptyMsg = if (isBn) "কুইজ তৈরি করা যায়নি। আরেকটি বিষয় লিখে চেষ্টা করুন।"
                else "Could not format quiz questions for that topic. Please try rephrasing."
                AiAssistantResponse(replyText = emptyMsg, isError = true) to emptyList()
            } else {
                onOnlineSuccess()
                val summary = if (isBn) "${questions.size}টি অনুশীলন প্রশ্ন তৈরি হয়েছে।"
                else "Generated ${questions.size} practice quiz questions."
                AiAssistantResponse(replyText = summary) to questions
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            val banner = recordOnlineFailure(e, isBn)
            AiAssistantResponse(
                replyText = banner,
                usedOfflineFallback = true,
                quotaExceeded = e.reason == OnlineFailureReason.QUOTA_EXCEEDED,
                isError = true
            ) to emptyList()
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "Quiz Error", e)
            val banner = recordOnlineFailure(wrapped, isBn)
            AiAssistantResponse(replyText = banner, usedOfflineFallback = true, isError = true) to emptyList()
        }
    }

    override suspend fun generateStructuredStory(
        category: StoryCategory,
        topicHint: String,
        language: AppLanguage
    ): Pair<AiAssistantResponse, GeneratedStory?> {
        val cleanHint = topicHint.trim()
        val isBn = language == AppLanguage.BN || cleanHint.any { it in '\u0980'..'\u09FF' }
        val targetLang = if (isBn) AppLanguage.BN else AppLanguage.EN

        if (!canAttemptOnlineApi()) {
            val banner = offlineReasonBanner(isBn)
            val msg = if (isBn) {
                "$banner\n\nনতুন এআই গল্প তৈরি করতে ইন্টারনেট প্রয়োজন। নিচের সংরক্ষিত/অফলাইন গল্পগুলো পড়তে ও শুনতে পারেন।"
            } else {
                "$banner\n\nGenerating new AI chapter stories requires internet access. You can read & listen to offline stories below."
            }
            return AiAssistantResponse(replyText = msg, usedOfflineFallback = true, isError = true) to null
        }

        val storySchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "description" to Schema.string(),
                "chapters" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "chapterTitle" to Schema.string(),
                            "content" to Schema.string()
                        )
                    )
                )
            )
        )

        val categoryLabelEn = when (category) {
            StoryCategory.MORAL -> "children's moral"
            StoryCategory.ADVENTURE -> "adventure"
            StoryCategory.MYSTERY -> "mystery"
            StoryCategory.EDUCATIONAL -> "educational science or history"
        }
        val categoryLabelBn = when (category) {
            StoryCategory.MORAL -> "শিশুতোষ নৈতিক"
            StoryCategory.ADVENTURE -> "রোমাঞ্চকর অ্যাডভেঞ্চার"
            StoryCategory.MYSTERY -> "রহস্য"
            StoryCategory.EDUCATIONAL -> "শিক্ষামূলক"
        }

        val prompt = if (isBn) {
            val topicClause = if (cleanHint.isEmpty()) "" else " গল্পের বিষয়বস্তু/ভাবনা: $cleanHint।"
            "বাংলায় একটি চমৎকার $categoryLabelBn গল্প লেখো।$topicClause শিরোনাম, সংক্ষিপ্ত বিবরণ এবং ৩টি স্পষ্ট অধ্যায় দাও যেন পড়ে ও শুনে আনন্দ পাওয়া যায়।"
        } else {
            val topicClause = if (cleanHint.isEmpty()) "" else " Theme/topic: $cleanHint."
            "Write an engaging original $categoryLabelEn story in English.$topicClause Include a memorable title, a 1-sentence description, and 3 well-paced chapters suitable for reading and voice narration."
        }

        return try {
            val json = onlineClient.generateStructuredJsonStream(prompt = prompt, schema = storySchema, bitmap = null)
            val parsed = ZiyaStructuredContentParser.parseStoryJson(
                id = "story_${UUID.randomUUID()}",
                rawJson = json,
                category = category,
                language = targetLang
            )
            if (parsed == null) {
                val errMsg = if (isBn) "গল্পটি ফরম্যাট করা যায়নি। আবার চেষ্টা করুন।"
                else "Could not format the generated story. Please try again."
                AiAssistantResponse(replyText = errMsg, isError = true) to null
            } else {
                onOnlineSuccess()
                AiAssistantResponse(replyText = parsed.title, speakText = parsed.title) to parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: OnlineAiFailureException) {
            val banner = recordOnlineFailure(e, isBn)
            AiAssistantResponse(
                replyText = banner,
                usedOfflineFallback = true,
                quotaExceeded = e.reason == OnlineFailureReason.QUOTA_EXCEEDED,
                isError = true
            ) to null
        } catch (e: Exception) {
            val wrapped = OnlineAiFailureException(OnlineFailureReason.NETWORK_OR_TIMEOUT, e.localizedMessage ?: "Story Error", e)
            val banner = recordOnlineFailure(wrapped, isBn)
            AiAssistantResponse(replyText = banner, usedOfflineFallback = true, isError = true) to null
        }
    }

    private suspend fun onOnlineSuccess() {
        repository.incrementFreeTierUsage()
        _hybridStatus.update {
            it.copy(
                apiHealth = ApiHealthStatus.READY,
                operatingMode = OperatingMode.ONLINE_AI,
                lastStatusBanner = null
            )
        }
    }

    private fun recordOnlineFailure(e: OnlineAiFailureException, isBn: Boolean): String {
        val now = clockMillis()
        return when (e.reason) {
            OnlineFailureReason.QUOTA_EXCEEDED -> {
                val msg = if (isBn) {
                    "ফ্রি Gemini API সীমা শেষ হয়েছে। জিয়া স্বয়ংক্রিয়ভাবে অফলাইন মোডে চালু হয়েছে।"
                } else {
                    "Free Gemini API limit reached. Switched to Offline Mode automatically."
                }
                _hybridStatus.update {
                    it.copy(
                        operatingMode = OperatingMode.QUOTA_COOLDOWN,
                        apiHealth = ApiHealthStatus.QUOTA_EXCEEDED,
                        quotaCooldownUntilMillis = now + quotaCooldownMs,
                        lastStatusBanner = msg
                    )
                }
                msg
            }
            OnlineFailureReason.NETWORK_OR_TIMEOUT -> {
                val online = connectivityMonitor.currentOnline()
                val msg = if (isBn) {
                    "নেটওয়ার্ক সংযোগ ব্যর্থ হয়েছে। অফলাইন মোডে চালু রাখা হয়েছে।"
                } else {
                    "Network unreachable or timed out. Switched to Offline Mode."
                }
                _hybridStatus.update {
                    it.copy(
                        isInternetAvailable = online,
                        operatingMode = OperatingMode.OFFLINE_LOCAL,
                        apiHealth = if (online) ApiHealthStatus.NETWORK_ERROR else ApiHealthStatus.OFFLINE,
                        lastStatusBanner = msg
                    )
                }
                msg
            }
            OnlineFailureReason.AUTH_OR_CONFIG -> {
                val msg = if (isBn) {
                    "এআই API কী বা App Check অনুমোদন সঠিক নয়। নিরাপদ অফলাইন মোড চালু করা হয়েছে।"
                } else {
                    "AI API key or App Check configuration is invalid. Offline Mode is active."
                }
                _hybridStatus.update {
                    it.copy(
                        operatingMode = OperatingMode.OFFLINE_LOCAL,
                        apiHealth = ApiHealthStatus.AUTH_CONFIG_ISSUE,
                        lastStatusBanner = msg
                    )
                }
                msg
            }
            OnlineFailureReason.EMPTY_OR_OTHER -> {
                val msg = if (isBn) {
                    "অনলাইন এআই উত্তর দিতে পারেনি। অফলাইন মোড সহায়ক চালু আছে।"
                } else {
                    "Online AI could not complete the reply. Offline Mode is ready."
                }
                _hybridStatus.update {
                    it.copy(lastStatusBanner = msg)
                }
                msg
            }
        }
    }

    private fun handleOnlineFailureFallback(
        input: String,
        language: AppLanguage,
        error: OnlineAiFailureException,
        isBn: Boolean
    ): AiAssistantResponse {
        val banner = recordOnlineFailure(error, isBn)
        val offlineRes = OfflineAssistantCore.handleOfflineConversationOrFallback(input, language, banner)
        return offlineRes.copy(
            usedOfflineFallback = true,
            quotaExceeded = error.reason == OnlineFailureReason.QUOTA_EXCEEDED
        )
    }

    private fun offlineReasonBanner(isBn: Boolean): String {
        val status = _hybridStatus.value
        return when {
            status.operatingMode == OperatingMode.QUOTA_COOLDOWN -> if (isBn) {
                "ফ্রি API কোটা সাময়িকভাবে শেষ — অফলাইন মোড চলছে।"
            } else {
                "Free API quota limit active — running in Offline Mode."
            }
            status.manualOfflineOverride -> if (isBn) {
                "ব্যবহারকারীর নির্ধারিত অফলাইন মোড চালু আছে।"
            } else {
                "Offline Mode is manually enabled."
            }
            !status.isInternetAvailable -> if (isBn) {
                "ইন্টারনেট সংযোগ নেই — স্বয়ংক্রিয় অফলাইন মোড।"
            } else {
                "No internet connection — automatic Offline Mode."
            }
            else -> if (isBn) "অফলাইন মোড চালু আছে।" else "Offline Mode is active."
        }
    }
}

object ZiyaServiceLocator {
    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var repositoryInstance: ZiyaPreferencesRepository? = null

    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var connectivityInstance: AndroidConnectivityMonitor? = null

    @SuppressLint("StaticFieldLeak")
    @Volatile
    private var hybridEngineInstance: HybridAiAssistantEngine? = null

    fun repository(context: Context): ZiyaPreferencesRepository {
        return repositoryInstance ?: synchronized(this) {
            repositoryInstance ?: ZiyaPreferencesRepository(context.applicationContext).also {
                repositoryInstance = it
            }
        }
    }

    fun connectivityMonitor(context: Context): ConnectivityMonitor {
        return connectivityInstance ?: synchronized(this) {
            connectivityInstance ?: AndroidConnectivityMonitor(context.applicationContext).also {
                connectivityInstance = it
            }
        }
    }

    fun hybridAiEngine(application: Application): HybridAiAssistantEngine {
        return hybridEngineInstance ?: synchronized(this) {
            hybridEngineInstance ?: HybridAiAssistantEngine(
                repository = repository(application),
                connectivityMonitor = connectivityMonitor(application)
            ).also {
                hybridEngineInstance = it
            }
        }
    }

    @VisibleForTesting
    internal fun resetForTests() {
        synchronized(this) {
            hybridEngineInstance?.shutdown()
            hybridEngineInstance = null
            connectivityInstance?.release()
            connectivityInstance = null
            repositoryInstance = null
        }
    }
}
