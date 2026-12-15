package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import com.example.core.ai.OperatingMode
import com.example.core.ai.ZiyaServiceLocator
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private val isolationRule = ZiyaTestIsolationRule()
    private val composeTestRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(isolationRule).around(composeTestRule)

    @Test
    fun read_app_name_from_context() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Ziya AI", appName)
    }

    @Test
    fun home_screen_displays_all_core_sections_and_tabs() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_hybrid_status_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_online_offline_indicator").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_ai_connection_status").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_operating_mode_label").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_free_usage_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_voice_shortcut_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("hero_assistant_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("mic_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_shortcut_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_stop_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_action_camera").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_action_calculator").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("smart_feature_phone_control").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("smart_feature_daily_planner").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_message").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_voice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tools").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_my").assertIsDisplayed()
    }

    @Test
    fun language_toggle_switches_between_english_and_bengali() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Quick Actions").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_toggle_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("দ্রুত অ্যাকশন").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_toggle_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Quick Actions").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun emergency_stop_pauses_and_resumes_assistant() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("emergency_stop_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_activity_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("banner_resume_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hardware_activity_banner").assertDoesNotExist()
    }

    @Test
    fun chat_shortcut_navigates_to_message_tab_and_returns_home() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_shortcut_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("message_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hero_assistant_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun home_mode_switch_and_voice_shortcut_work() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_mode_switch_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_operating_mode_label").performScrollTo().assertTextContains("Offline", substring = true)

        // Restore online mode before navigating
        composeTestRule.onNodeWithTag("home_mode_switch_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_operating_mode_label").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_voice_shortcut_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_screen").assertIsDisplayed()
    }

    @Test
    fun message_page_supports_sending_command_and_new_chat() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_message").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("message_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_voice_input_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_history_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_new_chat_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("message_send_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("message_feedback_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Please enter a message before sending.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("message_input_field").performTextInput("Open Settings")
        composeTestRule.onNodeWithTag("message_send_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("user_message_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithTag("message_new_chat_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("user_message_bubble").assertDoesNotExist()
    }

    @Test
    fun voice_page_displays_avatar_wave_controls_and_mute_toggle() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_voice").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("voice_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_avatar_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_sound_wave").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_page_mic_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_page_stop_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_permission_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("voice_page_mute_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Unmute").assertIsDisplayed()

        composeTestRule.onNodeWithTag("voice_language_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_command_input").performScrollTo().performTextInput("কয়টা বাজে")
        composeTestRule.onNodeWithTag("voice_command_send_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_reply_text")
            .performScrollTo()
            .assertTextContains("স্থানীয় সময় ও তারিখ", substring = true)

        // Restore English so persisted DataStore state remains deterministic across tests
        composeTestRule.onNodeWithTag("voice_language_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun tools_page_displays_all_ten_tools_and_filters_search() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tools").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tools_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_camera").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_gallery").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_file_manager").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_calculator").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_translator").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_youtube").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_google_search").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_study_helper").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_ai_writer").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_daily_planner").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("tool_card_google_search").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_search_dialog").assertIsDisplayed()
    }

    @Test
    fun tools_page_search_filters_matching_tools_only() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tools").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tools_search_input").performTextInput("Google")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tool_card_google_search").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tool_card_camera").assertDoesNotExist()
    }

    @Test
    fun my_profile_page_displays_profile_settings_and_updates_name() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_my").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_photo_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_user_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_user_email").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_test_voice_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_tts_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_theme_purple").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("profile_autospeak_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("profile_session_badge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_app_version").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_edit_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_profile_name_input").performTextReplacement("Nadia Rahman")
        composeTestRule.onNodeWithTag("edit_profile_save_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_user_name").assertTextContains("Nadia Rahman")
    }

    @Test
    fun ai_image_and_study_helper_sheets_expose_interactive_ai_controls() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("smart_feature_ai_image").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_image_prompt_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ai_image_run_button").performScrollTo().assertIsDisplayed()
        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("smart_feature_study_helper").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("study_topic_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("study_ask_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun vision_screen_shows_error_when_empty_and_navigates_back() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("smart_feature_ai_image").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vision_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ai_image_run_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vision_error_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("vision_chip_bn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ai_image_prompt_input").performScrollTo().assertTextContains("বাংলায়", substring = true)

        composeTestRule.onNodeWithTag("vision_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_assistant_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun study_screen_supports_modes_quiz_disclaimer_and_offline_math_steps() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = ZiyaServiceLocator.repository(app)
        val engine = ZiyaServiceLocator.hybridAiEngine(app)
        composeTestRule.waitForIdle()

        // Force deterministic Offline Mode (persisted + in-memory) so math steps run locally without network calls
        runBlocking { repo.setManualOfflineOverride(true) }
        engine.setManualOfflineMode(true)
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            engine.hybridStatus.value.operatingMode == OperatingMode.OFFLINE_LOCAL &&
                engine.hybridStatus.value.manualOfflineOverride
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("smart_feature_study_helper").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("study_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("study_mode_quiz").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("study_quiz_disclaimer").assertExists()

        composeTestRule.onNodeWithTag("study_mode_math").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("study_topic_input").performScrollTo().performTextInput("12 * 5 + 3")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("study_ask_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 4_000L) {
            composeTestRule.onAllNodesWithTag("study_result_text").fetchSemanticsNodes().isNotEmpty() ||
                composeTestRule.onAllNodesWithTag("study_error_card").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("study_result_text").performScrollTo().assertTextContains("63", substring = true)

        // Restore online mode state cleanly
        engine.setManualOfflineMode(false)
        composeTestRule.onNodeWithTag("study_back_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun story_library_screen_supports_chapters_and_favorite_persistence() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_action_stories").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_library_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("story_title_text").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_next_chapter_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_chapter_indicator").performScrollTo().assertTextContains("2 / 3")

        composeTestRule.onNodeWithTag("story_favorite_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("story_tab_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_favorite_card_0").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("story_delete_favorite_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("story_favorites_empty").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun voice_screen_exposes_repeat_stop_speed_and_voice_picker_controls() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_voice").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("voice_playback_controls_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_page_repeat_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_stop_speaking_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("voice_speed_chip_125").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_speed_chip_100").performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun smart_memory_supports_save_edit_and_delete() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = ZiyaServiceLocator.repository(app)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("smart_feature_smart_memory").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // 1. Save a memory item
        composeTestRule.onNodeWithTag("smart_memory_input").performTextInput("Exam on Friday")
        composeTestRule.onNodeWithTag("smart_memory_save_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_memory_item_text_0").assertTextContains("Exam on Friday")

        // 2. Edit the saved memory item
        composeTestRule.onNodeWithTag("smart_memory_edit_button_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_memory_edit_input").performTextReplacement("Exam on Sunday")
        composeTestRule.onNodeWithTag("smart_memory_edit_confirm_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_memory_item_text_0").assertTextContains("Exam on Sunday")

        // Verify edited memory persisted in DataStore
        runBlocking {
            TestIsolationHelper.awaitCondition(failureMessage = "Edited memory did not persist") {
                repo.settingsFlow.first().memories.any { it.content == "Exam on Sunday" }
            }
        }

        // 3. Delete the memory item
        composeTestRule.onNodeWithTag("smart_memory_delete_button_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_memory_item_text_0").assertDoesNotExist()
        runBlocking {
            TestIsolationHelper.awaitCondition(failureMessage = "Deleted memory still present") {
                repo.settingsFlow.first().memories.isEmpty()
            }
        }
    }
}
