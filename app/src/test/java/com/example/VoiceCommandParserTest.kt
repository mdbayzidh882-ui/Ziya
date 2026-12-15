package com.example

import com.example.core.voice.VoiceCommandAction
import com.example.core.voice.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun parses_english_voice_commands() {
        assertEquals(VoiceCommandAction.OpenCamera, VoiceCommandParser.parse("Open Camera"))
        assertEquals(VoiceCommandAction.OpenGallery, VoiceCommandParser.parse("Open Gallery"))
        assertEquals(VoiceCommandAction.TakePicture, VoiceCommandParser.parse("Please take a picture"))
        assertEquals(VoiceCommandAction.OpenYouTube, VoiceCommandParser.parse("Open YouTube"))
        assertEquals(VoiceCommandAction.OpenSettings, VoiceCommandParser.parse("Open Settings"))
        assertEquals(VoiceCommandAction.TellStory, VoiceCommandParser.parse("Tell me a story"))
        assertEquals(VoiceCommandAction.StartConversation, VoiceCommandParser.parse("Start a conversation"))
        assertEquals(VoiceCommandAction.EmergencyStop, VoiceCommandParser.parse("Emergency stop"))
    }

    @Test
    fun parses_bengali_voice_commands() {
        assertEquals(VoiceCommandAction.OpenCamera, VoiceCommandParser.parse("ক্যামেরা খোলো"))
        assertEquals(VoiceCommandAction.OpenGallery, VoiceCommandParser.parse("গ্যালারি খোলো"))
        assertEquals(VoiceCommandAction.TakePicture, VoiceCommandParser.parse("ছবি তোলো"))
        assertEquals(VoiceCommandAction.OpenYouTube, VoiceCommandParser.parse("ইউটিউব খোলো"))
        assertEquals(VoiceCommandAction.OpenSettings, VoiceCommandParser.parse("সেটিংস খোলো"))
        assertEquals(VoiceCommandAction.TellStory, VoiceCommandParser.parse("গল্প বলো"))
        assertEquals(VoiceCommandAction.StartConversation, VoiceCommandParser.parse("কথা শুরু করো"))
        assertEquals(VoiceCommandAction.EmergencyStop, VoiceCommandParser.parse("জরুরি স্টপ"))
    }

    @Test
    fun parses_hybrid_search_time_notes_math_and_help_commands() {
        assertEquals(VoiceCommandAction.OpenGoogleSearch("Kotlin coroutines"), VoiceCommandParser.parse("Google search Kotlin coroutines"))
        assertEquals(VoiceCommandAction.OpenGoogleSearch("আবহাওয়া"), VoiceCommandParser.parse("গুগলে খুঁজো আবহাওয়া"))
        assertEquals(VoiceCommandAction.GetDateTime, VoiceCommandParser.parse("What time is it?"))
        assertEquals(VoiceCommandAction.GetDateTime, VoiceCommandParser.parse("কয়টা বাজে"))
        assertEquals(VoiceCommandAction.ShowNotesAndTasks, VoiceCommandParser.parse("Show notes"))
        assertEquals(VoiceCommandAction.SaveLocalNote("Meeting at 5 PM"), VoiceCommandParser.parse("Note: Meeting at 5 PM"))
        assertEquals(VoiceCommandAction.CalculateExpression("25 + 15"), VoiceCommandParser.parse("Calculate 25 + 15"))
        assertEquals(VoiceCommandAction.OfflineHelp, VoiceCommandParser.parse("সাহায্য"))
    }

    @Test
    fun returns_unknown_for_unrecognized_commands() {
        val result = VoiceCommandParser.parse("What is the weather on Mars?")
        assertTrue(result is VoiceCommandAction.Unknown)
    }
}
