package com.example.core.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.core.i18n.AppLanguage
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val name: String,
    val localeTag: String,
    val isOffline: Boolean,
    val displayLabel: String
)

data class VoiceCapabilityInfo(
    val hasOfflineBengaliTts: Boolean = false,
    val selectedVoiceName: String? = null,
    val availableVoicesForLang: List<VoiceOption> = emptyList()
)

class VoiceHardwareManager(
    context: Context,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onPartialResult: (String) -> Unit,
    private val onFinalResult: (String) -> Unit,
    private val onErrorMessage: (String) -> Unit,
    private val onCapabilitiesUpdated: (VoiceCapabilityInfo) -> Unit = {}
) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var currentLanguage: AppLanguage = AppLanguage.EN
    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f
    private var preferredVoiceName: String? = null
    private var pendingSpeak: Pair<String, AppLanguage>? = null

    init {
        initTextToSpeech()
    }

    fun setVoiceParams(rate: Float, pitch: Float) {
        speechRate = rate.coerceIn(0.6f, 1.6f)
        speechPitch = pitch.coerceIn(0.7f, 1.4f)
        if (ttsReady) {
            textToSpeech?.setSpeechRate(speechRate)
            textToSpeech?.setPitch(speechPitch)
        }
    }

    fun setPreferredVoiceName(voiceName: String?) {
        preferredVoiceName = voiceName
        if (ttsReady) {
            applyTtsLocaleAndBestVoice(currentLanguage)
        }
    }

    private fun initTextToSpeech() {
        try {
            textToSpeech = TextToSpeech(appContext) { status ->
                ttsReady = status == TextToSpeech.SUCCESS
                if (ttsReady) {
                    applyTtsLocaleAndBestVoice(currentLanguage)
                    textToSpeech?.setSpeechRate(speechRate)
                    textToSpeech?.setPitch(speechPitch)
                    textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onSpeakingChanged(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            onSpeakingChanged(false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            onSpeakingChanged(false)
                        }
                    })
                    pendingSpeak?.let { (text, lang) ->
                        pendingSpeak = null
                        speak(text, lang)
                    }
                }
            }
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    fun setLanguage(language: AppLanguage) {
        currentLanguage = language
        if (ttsReady) {
            applyTtsLocaleAndBestVoice(language)
        }
    }

    private fun applyTtsLocaleAndBestVoice(language: AppLanguage) {
        val tts = textToSpeech ?: return
        val targetLocale = if (language == AppLanguage.BN) {
            Locale.forLanguageTag("bn-BD")
        } else {
            Locale.US
        }
        val result = tts.setLanguage(targetLocale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (language == AppLanguage.BN) {
                val fallbackBn = tts.setLanguage(Locale.forLanguageTag("bn-IN"))
                if (fallbackBn == TextToSpeech.LANG_MISSING_DATA || fallbackBn == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.US)
                }
            } else {
                tts.setLanguage(Locale.US)
            }
        }

        val allVoices = try {
            tts.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        val hasOfflineBengali = allVoices.any { voice ->
            voice.locale?.language?.equals("bn", ignoreCase = true) == true &&
                !voice.isNetworkConnectionRequired
        }

        val langCode = if (language == AppLanguage.BN) "bn" else "en"
        val matchingVoices = allVoices.filter { voice ->
            voice.locale?.language?.equals(langCode, ignoreCase = true) == true
        }.sortedWith(
            compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                .thenByDescending { it.quality }
        )

        val voiceOptions = matchingVoices.take(8).mapIndexed { index, voice ->
            val tag = voice.locale?.toLanguageTag() ?: langCode
            val modeTag = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
            VoiceOption(
                name = voice.name,
                localeTag = tag,
                isOffline = !voice.isNetworkConnectionRequired,
                displayLabel = "V${index + 1} $tag ($modeTag)"
            )
        }

        val preferredVoice = pickPreferredVoice(allVoices, matchingVoices, language)
        if (preferredVoice != null) {
            try {
                tts.voice = preferredVoice
            } catch (_: Exception) {
            }
        }

        onCapabilitiesUpdated(
            VoiceCapabilityInfo(
                hasOfflineBengaliTts = hasOfflineBengali,
                selectedVoiceName = preferredVoice?.name ?: tts.voice?.name,
                availableVoicesForLang = voiceOptions
            )
        )
    }

    private fun pickPreferredVoice(
        allVoices: List<Voice>,
        matchingVoices: List<Voice>,
        language: AppLanguage
    ): Voice? {
        val explicit = preferredVoiceName?.let { target ->
            matchingVoices.firstOrNull { it.name == target }
                ?: allVoices.firstOrNull { it.name == target }
        }
        if (explicit != null) return explicit
        if (matchingVoices.isEmpty()) return null

        val femaleHints = listOf("female", "woman", "girl", "f00", "-f-", "_f_", "sfg", "ban-x-bn", "bdn", "bn-bd-x", "en-us-x-sfg", "tpf", "iob")
        val maleHints = listOf("male", "man", "m00", "-m-", "_m_", "iom", "tpd", "iol")

        return matchingVoices.maxByOrNull { voice ->
            val nameLower = voice.name.lowercase()
            var score = 0
            if (!voice.isNetworkConnectionRequired) score += 20
            if (language == AppLanguage.BN && voice.locale?.country.equals("BD", ignoreCase = true)) score += 10
            if (language == AppLanguage.EN && voice.locale?.country.equals("US", ignoreCase = true)) score += 5
            if (femaleHints.any { it in nameLower }) score += 30
            if (maleHints.any { it in nameLower }) score -= 25
            if (voice.quality >= Voice.QUALITY_HIGH) score += 5
            score
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Exception) {
            false
        }
    }

    fun startListening(language: AppLanguage, preferOffline: Boolean = false) {
        currentLanguage = language
        if (!isSpeechRecognitionAvailable()) {
            val msg = if (language == AppLanguage.BN) {
                "এই ডিভাইসে স্পিচ রিকগনিশন উপলব্ধ নয়। নিচের কমান্ড বক্স ব্যবহার করুন।"
            } else {
                "Speech recognition service is unavailable on this device. Use a command chip or type below."
            }
            onListeningChanged(false)
            onErrorMessage(msg)
            return
        }

        stopListeningInternal()
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onListeningChanged(true)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    onListeningChanged(false)
                }

                override fun onError(error: Int) {
                    onListeningChanged(false)
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            if (language == AppLanguage.BN) "স্পষ্ট কিছু শোনা যায়নি। আবার চেষ্টা করুন।"
                            else "Didn't catch that. Tap to speak again."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            if (language == AppLanguage.BN) "মাইক্রোফোন অনুমতি প্রয়োজন।"
                            else "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            if (language == AppLanguage.BN) "অফলাইন ভয়েস প্যাক না থাকায় নেটওয়ার্ক প্রয়োজন, অথবা নিচের কমান্ড ব্যবহার করুন।"
                            else "Network needed unless an offline speech pack is installed. You can also type commands below."
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                            if (language == AppLanguage.BN) {
                                "এই ভাষার অফলাইন ভয়েস প্যাক ডিভাইসে ডাউনলোড করা নেই। নিচে লিখে কমান্ড দিন বা অনলাইন চালু করুন।"
                            } else {
                                "Offline speech pack for this language is not installed on this device. Type a command below or connect online."
                            }
                        else ->
                            if (language == AppLanguage.BN) "ভয়েস ইনপুট সম্পন্ন হয়েছে।"
                            else "Voice input unavailable right now. You can tap a command below."
                    }
                    onErrorMessage(message)
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull().orEmpty()
                    if (best.isNotBlank()) {
                        onFinalResult(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        onPartialResult(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val localeTag = if (language == AppLanguage.BN) "bn-BD" else "en-US"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            speechRecognizer = recognizer
            onListeningChanged(true)
            recognizer.startListening(intent)
        } catch (_: Exception) {
            onListeningChanged(false)
            onErrorMessage(
                if (language == AppLanguage.BN) "মাইক্রোফোন চালু করা যায়নি।"
                else "Unable to start microphone recognizer."
            )
        }
    }

    fun stopListening() {
        stopListeningInternal()
        onListeningChanged(false)
    }

    private fun stopListeningInternal() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    fun speak(text: String, language: AppLanguage) {
        if (text.isBlank()) return
        if (!ttsReady) {
            pendingSpeak = text to language
            return
        }
        applyTtsLocaleAndBestVoice(language)
        textToSpeech?.setSpeechRate(speechRate)
        textToSpeech?.setPitch(speechPitch)
        try {
            val utteranceId = UUID.randomUUID().toString()
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            onSpeakingChanged(true)
        } catch (_: Exception) {
            onSpeakingChanged(false)
        }
    }

    fun stopSpeaking() {
        pendingSpeak = null
        try {
            textToSpeech?.stop()
        } catch (_: Exception) {
        } finally {
            onSpeakingChanged(false)
        }
    }

    fun emergencyStop() {
        stopListening()
        stopSpeaking()
    }

    fun release() {
        emergencyStop()
        try {
            textToSpeech?.shutdown()
        } catch (_: Exception) {
        } finally {
            textToSpeech = null
        }
    }
}
