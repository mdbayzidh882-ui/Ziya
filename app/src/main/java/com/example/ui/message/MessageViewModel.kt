package com.example.ui.message

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiAssistantEngine
import com.example.core.ai.HybridAiStatus
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.privacy.ChatMessage
import com.example.core.privacy.ChatSession
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCommandAction
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessageUiState(
    val language: AppLanguage = AppLanguage.EN,
    val activeSessionId: String = UUID.randomUUID().toString(),
    val messages: List<ChatMessage> = emptyList(),
    val sessions: List<ChatSession> = emptyList(),
    val inputText: String = "",
    val isTyping: Boolean = false,
    val streamingReplyText: String = "",
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingMessageId: String? = null,
    val micAllowed: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val showHistorySheet: Boolean = false,
    val feedbackBanner: String? = null,
    val hybridStatus: HybridAiStatus = HybridAiStatus()
)

sealed interface MessageEffect {
    data class ExecuteDeviceCommand(val action: VoiceCommandAction) : MessageEffect
    data class SpeakMessage(val messageId: String, val text: String, val language: AppLanguage) : MessageEffect
    data object StopSpeaking : MessageEffect
    data class CopyText(val text: String) : MessageEffect
}

class MessageViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ZiyaPreferencesRepository = ZiyaServiceLocator.repository(application),
    private val aiEngine: AiAssistantEngine = ZiyaServiceLocator.hybridAiEngine(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MessageUiState())
    val uiState: StateFlow<MessageUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<MessageEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<MessageEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { saved ->
                _uiState.update {
                    it.copy(
                        language = saved.language,
                        micAllowed = saved.micAllowed,
                        autoSpeakReplies = saved.autoSpeakReplies,
                        voiceSpeechRate = saved.voiceSpeechRate,
                        voicePitch = saved.voicePitch
                    )
                }
            }
        }
        viewModelScope.launch {
            val loaded = repository.loadChatSessions()
            if (loaded.isNotEmpty()) {
                val latest = loaded.first()
                _uiState.update {
                    it.copy(
                        sessions = loaded,
                        activeSessionId = latest.id,
                        messages = latest.messages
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

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text, feedbackBanner = null) }
    }

    fun setListening(listening: Boolean) {
        _uiState.update { it.copy(isListening = listening) }
    }

    fun setSpeaking(speaking: Boolean) {
        _uiState.update {
            it.copy(
                isSpeaking = speaking,
                speakingMessageId = if (!speaking) null else it.speakingMessageId
            )
        }
    }

    fun toggleHistorySheet(show: Boolean) {
        _uiState.update { it.copy(showHistorySheet = show) }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(feedbackBanner = message) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackBanner = null) }
    }

    fun startNewChat() {
        _effects.tryEmit(MessageEffect.StopSpeaking)
        _uiState.update {
            it.copy(
                activeSessionId = UUID.randomUUID().toString(),
                messages = emptyList(),
                inputText = "",
                isTyping = false,
                speakingMessageId = null,
                showHistorySheet = false,
                feedbackBanner = null
            )
        }
    }

    fun selectSession(session: ChatSession) {
        _effects.tryEmit(MessageEffect.StopSpeaking)
        _uiState.update {
            it.copy(
                activeSessionId = session.id,
                messages = session.messages,
                showHistorySheet = false,
                speakingMessageId = null
            )
        }
    }

    fun deleteSession(sessionId: String) {
        val remaining = _uiState.value.sessions.filterNot { it.id == sessionId }
        val deletingActive = _uiState.value.activeSessionId == sessionId
        _uiState.update {
            it.copy(
                sessions = remaining,
                activeSessionId = if (deletingActive) UUID.randomUUID().toString() else it.activeSessionId,
                messages = if (deletingActive) emptyList() else it.messages
            )
        }
        viewModelScope.launch { repository.saveChatSessions(remaining) }
    }

    fun sendMessage(rawText: String = _uiState.value.inputText) {
        if (_uiState.value.isTyping) return
        val text = rawText.trim()
        if (text.isEmpty()) {
            val strings = ZiyaStrings.forLanguage(_uiState.value.language)
            showFeedback(strings.emptyMessageError)
            return
        }

        val now = System.currentTimeMillis()
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            isFromUser = true,
            text = text,
            timestampMillis = now
        )

        val currentMessages = _uiState.value.messages + userMessage
        _uiState.update {
            it.copy(
                messages = currentMessages,
                inputText = "",
                isTyping = true,
                streamingReplyText = "",
                feedbackBanner = null
            )
        }
        persistActiveSession(currentMessages)

        viewModelScope.launch {
            val lang = _uiState.value.language
            val reply = aiEngine.chatReplyStream(
                userMessage = text,
                history = currentMessages,
                language = lang,
                onStreamingChunk = { partial ->
                    _uiState.update { it.copy(streamingReplyText = partial) }
                }
            )
            val botMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                isFromUser = false,
                text = reply.replyText,
                timestampMillis = System.currentTimeMillis(),
                isSampleNotice = reply.isError
            )
            val updatedMessages = _uiState.value.messages + botMessage
            _uiState.update {
                it.copy(
                    messages = updatedMessages,
                    isTyping = false,
                    streamingReplyText = ""
                )
            }
            persistActiveSession(updatedMessages)

            reply.action?.let { action ->
                if (action !is VoiceCommandAction.Unknown && action !is VoiceCommandAction.StartConversation) {
                    _effects.tryEmit(MessageEffect.ExecuteDeviceCommand(action))
                }
            }

            if (!reply.isError && _uiState.value.autoSpeakReplies && reply.speakText != null) {
                _effects.tryEmit(MessageEffect.SpeakMessage(botMessage.id, reply.speakText, lang))
            }
        }
    }

    fun speakMessage(message: ChatMessage) {
        val currentSpeakingId = _uiState.value.speakingMessageId
        if (_uiState.value.isSpeaking && currentSpeakingId == message.id) {
            _effects.tryEmit(MessageEffect.StopSpeaking)
            setSpeaking(false)
        } else {
            _uiState.update { it.copy(speakingMessageId = message.id) }
            _effects.tryEmit(MessageEffect.SpeakMessage(message.id, message.text, _uiState.value.language))
        }
    }

    fun copyMessage(message: ChatMessage) {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        _effects.tryEmit(MessageEffect.CopyText(message.text))
        showFeedback(strings.copiedToast)
    }

    private fun persistActiveSession(messages: List<ChatMessage>) {
        val sessionId = _uiState.value.activeSessionId
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        val firstUserText = messages.firstOrNull { it.isFromUser }?.text
        val title = firstUserText?.take(36)?.let {
            if (firstUserText.length > 36) "$it…" else it
        } ?: strings.untitledChat

        val updatedSession = ChatSession(
            id = sessionId,
            title = title,
            updatedAtMillis = System.currentTimeMillis(),
            messages = messages
        )
        val updatedList = (listOf(updatedSession) + _uiState.value.sessions.filterNot { it.id == sessionId })
            .sortedByDescending { it.updatedAtMillis }

        _uiState.update { it.copy(sessions = updatedList) }
        viewModelScope.launch { repository.saveChatSessions(updatedList) }
    }
}
