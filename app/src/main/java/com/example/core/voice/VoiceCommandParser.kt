package com.example.core.voice

sealed class VoiceCommandAction {
    data object OpenCamera : VoiceCommandAction()
    data object TakePicture : VoiceCommandAction()
    data object OpenGallery : VoiceCommandAction()
    data object OpenYouTube : VoiceCommandAction()
    data object OpenSettings : VoiceCommandAction()
    data object TellStory : VoiceCommandAction()
    data object StartConversation : VoiceCommandAction()
    data class OpenTranslate(val query: String? = null) : VoiceCommandAction()
    data object OpenCalculator : VoiceCommandAction()
    data class CalculateExpression(val expression: String) : VoiceCommandAction()
    data class OpenGoogleSearch(val query: String) : VoiceCommandAction()
    data object GetDateTime : VoiceCommandAction()
    data object ShowNotesAndTasks : VoiceCommandAction()
    data class SaveLocalNote(val note: String) : VoiceCommandAction()
    data object OfflineHelp : VoiceCommandAction()
    data object EmergencyStop : VoiceCommandAction()
    data class Unknown(val rawTranscript: String) : VoiceCommandAction()
}

object VoiceCommandParser {

    private val ARITHMETIC_REGEX = Regex(
        """^\s*(?:(?:calculate|calc|compute|what\s+is|হিসাব\s*করো|হিসাব)\s+)?([-+]?\d+(?:\.\d+)?(?:\s*[+\-*/×÷]\s*[-+]?\d+(?:\.\d+)?)+)\s*\??\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val GOOGLE_SEARCH_PREFIXES = listOf(
        "search google for ",
        "google search for ",
        "google search ",
        "search the web for ",
        "search for ",
        "google ",
        "search ",
        "গুগলে খুঁজো ",
        "গুগলে সার্চ করো ",
        "সার্চ করো ",
        "খুঁজো "
    )

    private val NOTE_PREFIXES = listOf(
        "save note ",
        "add note ",
        "note: ",
        "note ",
        "remember that ",
        "remember ",
        "নোট সেভ করো ",
        "নোট রাখো ",
        "মনে রাখো "
    )

    fun parse(transcript: String): VoiceCommandAction {
        val raw = transcript.trim()
        val normalized = raw.lowercase()
        if (normalized.isEmpty()) return VoiceCommandAction.Unknown(transcript)

        // Check arithmetic expression before generic calculator/search
        ARITHMETIC_REGEX.find(raw)?.let { match ->
            val expr = match.groupValues[1].trim()
            return VoiceCommandAction.CalculateExpression(expr)
        }

        // Note saving prefixes
        NOTE_PREFIXES.firstOrNull { normalized.startsWith(it) }?.let { prefix ->
            val noteBody = raw.substring(prefix.length).trim()
            if (noteBody.isNotEmpty()) {
                return VoiceCommandAction.SaveLocalNote(noteBody)
            }
        }

        // Google Search explicit queries
        GOOGLE_SEARCH_PREFIXES.firstOrNull { normalized.startsWith(it) }?.let { prefix ->
            val query = raw.substring(prefix.length).trim()
            if (query.isNotEmpty()) {
                return VoiceCommandAction.OpenGoogleSearch(query)
            }
        }

        return when {
            containsAny(
                normalized,
                "emergency stop", "stop listening", "stop ziya", "জরুরি স্টপ", "থামো", "বন্ধ করো"
            ) -> VoiceCommandAction.EmergencyStop

            containsAny(
                normalized,
                "take a picture", "take picture", "take a photo", "take photo", "snap photo",
                "ছবি তোলো", "ছবি তোল", "ফটো তোলো"
            ) -> VoiceCommandAction.TakePicture

            containsAny(
                normalized,
                "open camera", "launch camera", "camera", "ক্যামেরা খোলো", "ক্যামেরা"
            ) -> VoiceCommandAction.OpenCamera

            containsAny(
                normalized,
                "open gallery", "open photos", "gallery", "গ্যালারি খোলো", "গ্যালারি"
            ) -> VoiceCommandAction.OpenGallery

            containsAny(
                normalized,
                "open youtube", "launch youtube", "youtube", "ইউটিউব খোলো", "ইউটিউব"
            ) -> VoiceCommandAction.OpenYouTube

            containsAny(
                normalized,
                "open settings", "device settings", "settings", "সেটিংস খোলো", "সেটিংস"
            ) -> VoiceCommandAction.OpenSettings

            containsAny(
                normalized,
                "tell me a story", "tell a story", "story", "গল্প বলো", "একটা গল্প", "গল্প"
            ) -> VoiceCommandAction.TellStory

            containsAny(
                normalized,
                "start a conversation", "start conversation", "let's chat", "open chat",
                "conversation", "কথা শুরু করো", "কথা বলো", "চ্যাট"
            ) -> VoiceCommandAction.StartConversation

            containsAny(
                normalized,
                "what time", "current time", "today's date", "what is the date", "what day",
                "date and time", "কয়টা বাজে", "সময় কত", "আজকের তারিখ", "কী বার", "তারিখ কত"
            ) -> VoiceCommandAction.GetDateTime

            containsAny(
                normalized,
                "show notes", "my notes", "local notes", "show memories", "my memories",
                "show tasks", "my tasks", "daily planner", "নোট দেখাও", "আমার নোট", "আজকের কাজ"
            ) -> VoiceCommandAction.ShowNotesAndTasks

            containsAny(
                normalized,
                "open calculator", "calculator", "ক্যালকুলেটর"
            ) -> VoiceCommandAction.OpenCalculator

            containsAny(
                normalized,
                "translate", "অনুবাদ"
            ) -> VoiceCommandAction.OpenTranslate(transcript)

            containsAny(
                normalized,
                "offline help", "help me", "what can you do", "help",
                "সাহায্য", "তুমি কী করতে পারো", "তুমি কী কী করতে পারো"
            ) -> VoiceCommandAction.OfflineHelp

            else -> VoiceCommandAction.Unknown(transcript)
        }
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean {
        return phrases.any { phrase -> text.contains(phrase) }
    }
}
