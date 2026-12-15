package com.example.ui.voice

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ai.AiAssistantEngine
import com.example.core.ai.HybridAiStatus
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.privacy.ZiyaPreferencesRepository
import com.example.core.voice.VoiceCapabilityInfo
import com.example.core.voice.VoiceCommandAction
import com.example.core.voice.VoiceOption
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class VoiceSessionPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

data class VoiceUiState(
    val language: AppLanguage = AppLanguage.EN,
    val phase: VoiceSessionPhase = VoiceSessionPhase.IDLE,
    val isMuted: Boolean = false,
    val micAllowed: Boolean = true,
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val selectedVoiceName: String? = null,
    val availableVoices: List<VoiceOption> = emptyList(),
    val partialTranscript: String = "",
    val lastUserTranscript: String = "",
    val lastAssistantReply: String = "",
    val commandInput: String = "",
    val feedbackMessage: String? = null,
    val hybridStatus: HybridAiStatus = HybridAiStatus(),
    val hasOfflineBengaliTts: Boolean = false
)

sealed interface VoiceEffect {
    data class SpeakText(val text: String, val language: AppLanguage) : VoiceEffect
    data object StopAllAudioAndMic : VoiceEffect
    data object StopSpeakingOnly : VoiceEffect
    data class ExecuteCommand(val action: VoiceCommandAction) : VoiceEffect
}

class VoiceViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ZiyaPreferencesRepository = ZiyaServiceLocator.repository(application),
    private val aiEngine: AiAssistantEngine = ZiyaServiceLocator.hybridAiEngine(application)
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(VoiceUiState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<VoiceEffect>(extraBufferCapacity = 16)
    val effects: SharedFlow<VoiceEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.settingsFlow.collect { saved ->
                _uiState.update {
                    it.copy(
                        language = saved.language,
                        micAllowed = saved.micAllowed,
                        voiceSpeechRate = saved.voiceSpeechRate,
                        voicePitch = saved.voicePitch,
                        autoSpeakReplies = saved.autoSpeakReplies,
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
    }

    fun onCapabilitiesUpdated(info: VoiceCapabilityInfo) {
        _uiState.update {
            it.copy(
                hasOfflineBengaliTts = info.hasOfflineBengaliTts,
                availableVoices = info.availableVoicesForLang
            )
        }
    }

    fun setSpeechSpeed(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.6f)
        val current = _uiState.value
        _uiState.update { it.copy(voiceSpeechRate = clamped) }
        viewModelScope.launch {
            repository.setVoiceParams(clamped, current.voicePitch, current.autoSpeakReplies)
        }
    }

    fun selectVoice(voiceName: String?) {
        _uiState.update { it.copy(selectedVoiceName = voiceName) }
        viewModelScope.launch {
            repository.setSelectedVoiceName(voiceName)
        }
    }

    fun repeatLastReply() {
        val state = _uiState.value
        val text = state.lastAssistantReply.ifBlank { state.feedbackMessage.orEmpty() }.trim()
        if (text.isEmpty()) return
        if (state.isMuted) {
            _uiState.update { it.copy(isMuted = false) }
        }
        _effects.tryEmit(VoiceEffect.SpeakText(text, state.language))
    }

    fun toggleManualOfflineMode() {
        val currentlyOffline = _uiState.value.hybridStatus.manualOfflineOverride
        aiEngine.setManualOfflineMode(!currentlyOffline)
    }

    fun retryOnlineMode() {
        aiEngine.retryOnlineMode()
    }

    fun updateCommandInput(text: String) {
        _uiState.update { it.copy(commandInput = text) }
    }

    fun onListeningChanged(listening: Boolean) {
        _uiState.update { state ->
            val nextPhase = when {
                listening -> VoiceSessionPhase.LISTENING
                state.phase == VoiceSessionPhase.LISTENING -> VoiceSessionPhase.IDLE
                else -> state.phase
            }
            state.copy(
                phase = nextPhase,
                partialTranscript = if (!listening) "" else state.partialTranscript
            )
        }
    }

    fun onSpeakingChanged(speaking: Boolean) {
        _uiState.update { state ->
            val nextPhase = when {
                speaking -> VoiceSessionPhase.SPEAKING
                state.phase == VoiceSessionPhase.SPEAKING -> VoiceSessionPhase.IDLE
                else -> state.phase
            }
            state.copy(phase = nextPhase)
        }
    }

    fun onPartialTranscript(partial: String) {
        _uiState.update { it.copy(partialTranscript = partial) }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(feedbackMessage = message) }
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        if (nextMuted) {
            _effects.tryEmit(VoiceEffect.StopSpeakingOnly)
            if (_uiState.value.phase == VoiceSessionPhase.SPEAKING) {
                _uiState.update { it.copy(phase = VoiceSessionPhase.IDLE) }
            }
        }
    }

    fun stopAll() {
        _effects.tryEmit(VoiceEffect.StopAllAudioAndMic)
        _uiState.update {
            it.copy(
                phase = VoiceSessionPhase.IDLE,
                partialTranscript = "",
                feedbackMessage = null
            )
        }
    }

    fun processSpokenOrTypedInput(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        _uiState.update {
            it.copy(
                phase = VoiceSessionPhase.THINKING,
                lastUserTranscript = trimmed,
                partialTranscript = "",
                commandInput = "",
                feedbackMessage = null
            )
        }

        viewModelScope.launch {
            val lang = _uiState.value.language
            val response = aiEngine.processCommandOrPrompt(trimmed, lang)

            if (response.action == VoiceCommandAction.EmergencyStop) {
                stopAll()
                return@launch
            }

            _uiState.update {
                it.copy(
                    phase = VoiceSessionPhase.IDLE,
                    lastAssistantReply = response.replyText
                )
            }

            response.action?.let { action ->
                if (action !is VoiceCommandAction.Unknown) {
                    _effects.tryEmit(VoiceEffect.ExecuteCommand(action))
                }
            }

            if (!response.isError && !_uiState.value.isMuted && response.speakText != null) {
                _effects.tryEmit(VoiceEffect.SpeakText(response.speakText, lang))
            }
        }
    }

    fun setMicAllowed(allowed: Boolean) {
        if (!allowed) stopAll()
        viewModelScope.launch { repository.setMicAllowed(allowed) }
    }

    fun notifyMicLocked() {
        val strings = ZiyaStrings.forLanguage(_uiState.value.language)
        showFeedback(strings.privacyLockedMic)
    }
}
