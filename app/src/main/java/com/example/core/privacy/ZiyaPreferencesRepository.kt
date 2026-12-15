package com.example.core.privacy

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.ai.GeneratedStory
import com.example.core.ai.StoryCategory
import com.example.core.ai.StoryChapter
import com.example.core.i18n.AppLanguage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.ziyaDataStore: DataStore<Preferences> by preferencesDataStore(name = "ziya_preferences")

enum class NeonAccentTheme(val key: String) {
    CYAN("cyan"),
    PURPLE("purple"),
    BLUE("blue")
}

data class MemoryItem(
    val id: String,
    val content: String
)

data class PlannerTask(
    val id: String,
    val title: String,
    val isDone: Boolean
)

data class ChatMessage(
    val id: String,
    val isFromUser: Boolean,
    val text: String,
    val timestampMillis: Long,
    val isSampleNotice: Boolean = false
)

data class ChatSession(
    val id: String,
    val title: String,
    val updatedAtMillis: Long,
    val messages: List<ChatMessage>
)

data class ZiyaPersistedSettings(
    val language: AppLanguage = AppLanguage.EN,
    val micAllowed: Boolean = true,
    val cameraAllowed: Boolean = true,
    val memoryEnabled: Boolean = true,
    val memories: List<MemoryItem> = emptyList(),
    val tasks: List<PlannerTask> = emptyList(),
    val userName: String = "Ziya Explorer",
    val userEmail: String = "explorer@ziya.ai",
    val profilePhotoUri: String? = null,
    val voiceSpeechRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val autoSpeakReplies: Boolean = true,
    val selectedVoiceName: String? = null,
    val accentTheme: NeonAccentTheme = NeonAccentTheme.CYAN,
    val notificationsEnabled: Boolean = true,
    val freeTierRequestsToday: Int = 0,
    val freeTierUsageDate: String = "",
    val manualOfflineOverride: Boolean = false
)

class ZiyaPreferencesRepository(context: Context) {
    private val appContext: Context = context.applicationContext

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val MIC_ALLOWED = booleanPreferencesKey("mic_allowed")
        val CAMERA_ALLOWED = booleanPreferencesKey("camera_allowed")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val MEMORIES = stringPreferencesKey("memories_serialized")
        val TASKS = stringPreferencesKey("tasks_serialized")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val PROFILE_PHOTO_URI = stringPreferencesKey("profile_photo_uri")
        val VOICE_SPEECH_RATE = floatPreferencesKey("voice_speech_rate")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val ACCENT_THEME = stringPreferencesKey("accent_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val FREE_TIER_REQUESTS_TODAY = androidx.datastore.preferences.core.intPreferencesKey("free_tier_requests_today")
        val FREE_TIER_USAGE_DATE = stringPreferencesKey("free_tier_usage_date")
        val MANUAL_OFFLINE_OVERRIDE = booleanPreferencesKey("manual_offline_override")
    }

    private val chatHistoryFile: File
        get() = File(appContext.filesDir, "ziya_chat_history.json")

    private val favoriteStoriesFile: File
        get() = File(appContext.filesDir, "ziya_favorite_stories.json")

    val settingsFlow: Flow<ZiyaPersistedSettings> = appContext.ziyaDataStore.data.map { prefs ->
        val lang = if (prefs[Keys.LANGUAGE] == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN
        val accent = when (prefs[Keys.ACCENT_THEME]) {
            NeonAccentTheme.PURPLE.key -> NeonAccentTheme.PURPLE
            NeonAccentTheme.BLUE.key -> NeonAccentTheme.BLUE
            else -> NeonAccentTheme.CYAN
        }
        val today = currentDateKey()
        val storedDate = prefs[Keys.FREE_TIER_USAGE_DATE].orEmpty()
        val todayCount = if (storedDate == today) prefs[Keys.FREE_TIER_REQUESTS_TODAY] ?: 0 else 0

        ZiyaPersistedSettings(
            language = lang,
            micAllowed = prefs[Keys.MIC_ALLOWED] ?: true,
            cameraAllowed = prefs[Keys.CAMERA_ALLOWED] ?: true,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            memories = decodeMemories(prefs[Keys.MEMORIES].orEmpty()),
            tasks = decodeTasks(prefs[Keys.TASKS].orEmpty()),
            userName = prefs[Keys.USER_NAME] ?: "Ziya Explorer",
            userEmail = prefs[Keys.USER_EMAIL] ?: "explorer@ziya.ai",
            profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI],
            voiceSpeechRate = prefs[Keys.VOICE_SPEECH_RATE] ?: 1.0f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.0f,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: true,
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME],
            accentTheme = accent,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            freeTierRequestsToday = todayCount,
            freeTierUsageDate = today,
            manualOfflineOverride = prefs[Keys.MANUAL_OFFLINE_OVERRIDE] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        appContext.ziyaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setMicAllowed(allowed: Boolean) {
        appContext.ziyaDataStore.edit { it[Keys.MIC_ALLOWED] = allowed }
    }

    suspend fun setCameraAllowed(allowed: Boolean) {
        appContext.ziyaDataStore.edit { it[Keys.CAMERA_ALLOWED] = allowed }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        appContext.ziyaDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun saveMemories(memories: List<MemoryItem>) {
        appContext.ziyaDataStore.edit {
            it[Keys.MEMORIES] = encodeMemories(memories)
        }
    }

    suspend fun saveTasks(tasks: List<PlannerTask>) {
        appContext.ziyaDataStore.edit {
            it[Keys.TASKS] = encodeTasks(tasks)
        }
    }

    suspend fun updateProfile(name: String, email: String) {
        appContext.ziyaDataStore.edit {
            it[Keys.USER_NAME] = name.trim().ifBlank { "Ziya Explorer" }
            it[Keys.USER_EMAIL] = email.trim().ifBlank { "explorer@ziya.ai" }
        }
    }

    suspend fun setProfilePhotoUri(uri: String?) {
        appContext.ziyaDataStore.edit {
            if (uri == null) it.remove(Keys.PROFILE_PHOTO_URI)
            else it[Keys.PROFILE_PHOTO_URI] = uri
        }
    }

    suspend fun resetProfile() {
        appContext.ziyaDataStore.edit {
            it.remove(Keys.USER_NAME)
            it.remove(Keys.USER_EMAIL)
            it.remove(Keys.PROFILE_PHOTO_URI)
        }
    }

    suspend fun setVoiceParams(speechRate: Float, pitch: Float, autoSpeak: Boolean) {
        appContext.ziyaDataStore.edit {
            it[Keys.VOICE_SPEECH_RATE] = speechRate
            it[Keys.VOICE_PITCH] = pitch
            it[Keys.AUTO_SPEAK_REPLIES] = autoSpeak
        }
    }

    suspend fun setSelectedVoiceName(voiceName: String?) {
        appContext.ziyaDataStore.edit {
            if (voiceName.isNullOrBlank()) it.remove(Keys.SELECTED_VOICE_NAME)
            else it[Keys.SELECTED_VOICE_NAME] = voiceName
        }
    }

    suspend fun setAccentTheme(theme: NeonAccentTheme) {
        appContext.ziyaDataStore.edit { it[Keys.ACCENT_THEME] = theme.key }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        appContext.ziyaDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setManualOfflineOverride(offline: Boolean) {
        appContext.ziyaDataStore.edit { it[Keys.MANUAL_OFFLINE_OVERRIDE] = offline }
    }

    suspend fun incrementFreeTierUsage() {
        val today = currentDateKey()
        appContext.ziyaDataStore.edit { prefs ->
            val current = if (prefs[Keys.FREE_TIER_USAGE_DATE] == today) {
                prefs[Keys.FREE_TIER_REQUESTS_TODAY] ?: 0
            } else {
                0
            }
            prefs[Keys.FREE_TIER_USAGE_DATE] = today
            prefs[Keys.FREE_TIER_REQUESTS_TODAY] = current + 1
        }
    }

    suspend fun clearMemoryAndTasks() {
        appContext.ziyaDataStore.edit {
            it.remove(Keys.MEMORIES)
            it.remove(Keys.TASKS)
        }
    }

    suspend fun resetAllForTests() {
        appContext.ziyaDataStore.edit { it.clear() }
        withContext(Dispatchers.IO) {
            runCatching { chatHistoryFile.delete() }
            runCatching { favoriteStoriesFile.delete() }
        }
    }

    private fun currentDateKey(): String {
        val cal = java.util.Calendar.getInstance()
        return "${cal.get(java.util.Calendar.YEAR)}-${cal.get(java.util.Calendar.MONTH) + 1}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
    }

    suspend fun loadChatSessions(): List<ChatSession> = withContext(Dispatchers.IO) {
        try {
            val file = chatHistoryFile
            if (!file.exists()) return@withContext emptyList()
            val raw = file.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val array = JSONArray(raw)
            val sessions = mutableListOf<ChatSession>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val msgsArray = obj.optJSONArray("messages") ?: JSONArray()
                val msgs = mutableListOf<ChatMessage>()
                for (j in 0 until msgsArray.length()) {
                    val m = msgsArray.getJSONObject(j)
                    msgs.add(
                        ChatMessage(
                            id = m.getString("id"),
                            isFromUser = m.getBoolean("isFromUser"),
                            text = m.getString("text"),
                            timestampMillis = m.optLong("timestampMillis", 0L),
                            isSampleNotice = m.optBoolean("isSampleNotice", false)
                        )
                    )
                }
                sessions.add(
                    ChatSession(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        updatedAtMillis = obj.optLong("updatedAtMillis", 0L),
                        messages = msgs
                    )
                )
            }
            sessions.sortedByDescending { it.updatedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveChatSessions(sessions: List<ChatSession>) = withContext(Dispatchers.IO) {
        try {
            val root = JSONArray()
            sessions.take(30).forEach { session ->
                val obj = JSONObject()
                obj.put("id", session.id)
                obj.put("title", session.title)
                obj.put("updatedAtMillis", session.updatedAtMillis)
                val msgsArray = JSONArray()
                session.messages.forEach { msg ->
                    val m = JSONObject()
                    m.put("id", msg.id)
                    m.put("isFromUser", msg.isFromUser)
                    m.put("text", msg.text)
                    m.put("timestampMillis", msg.timestampMillis)
                    m.put("isSampleNotice", msg.isSampleNotice)
                    msgsArray.put(m)
                }
                obj.put("messages", msgsArray)
                root.put(obj)
            }
            chatHistoryFile.writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    suspend fun loadFavoriteStories(): List<GeneratedStory> = withContext(Dispatchers.IO) {
        try {
            val file = favoriteStoriesFile
            if (!file.exists()) return@withContext emptyList()
            val raw = file.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val array = JSONArray(raw)
            val list = mutableListOf<GeneratedStory>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catKey = obj.optString("category", StoryCategory.MORAL.key)
                val category = StoryCategory.entries.firstOrNull { it.key == catKey } ?: StoryCategory.MORAL
                val langCode = obj.optString("language", AppLanguage.EN.code)
                val language = if (langCode == AppLanguage.BN.code) AppLanguage.BN else AppLanguage.EN
                val chaptersJson = obj.optJSONArray("chapters") ?: JSONArray()
                val chapters = mutableListOf<StoryChapter>()
                for (j in 0 until chaptersJson.length()) {
                    val ch = chaptersJson.getJSONObject(j)
                    chapters.add(
                        StoryChapter(
                            number = ch.optInt("number", j + 1),
                            title = ch.optString("title"),
                            content = ch.optString("content")
                        )
                    )
                }
                if (chapters.isNotEmpty()) {
                    list.add(
                        GeneratedStory(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            description = obj.optString("description"),
                            category = category,
                            language = language,
                            chapters = chapters,
                            isOfflineSample = obj.optBoolean("isOfflineSample", false),
                            savedAtMillis = obj.optLong("savedAtMillis", 0L)
                        )
                    )
                }
            }
            list.sortedByDescending { it.savedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveFavoriteStories(stories: List<GeneratedStory>) = withContext(Dispatchers.IO) {
        try {
            val root = JSONArray()
            stories.take(40).forEach { story ->
                val obj = JSONObject()
                obj.put("id", story.id)
                obj.put("title", story.title)
                obj.put("description", story.description)
                obj.put("category", story.category.key)
                obj.put("language", story.language.code)
                obj.put("isOfflineSample", story.isOfflineSample)
                obj.put("savedAtMillis", story.savedAtMillis)
                val chaptersArr = JSONArray()
                story.chapters.forEach { ch ->
                    val c = JSONObject()
                    c.put("number", ch.number)
                    c.put("title", ch.title)
                    c.put("content", ch.content)
                    chaptersArr.put(c)
                }
                obj.put("chapters", chaptersArr)
                root.put(obj)
            }
            favoriteStoriesFile.writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    private fun encodeMemories(items: List<MemoryItem>): String =
        items.joinToString("\n") { item ->
            "${item.id.replace("|", "")}|${item.content.replace("\n", " ").replace("|", "/")}"
        }

    private fun decodeMemories(raw: String): List<MemoryItem> =
        raw.lines()
            .filter { it.contains("|") }
            .mapNotNull { line ->
                val idx = line.indexOf('|')
                if (idx <= 0) null else MemoryItem(
                    id = line.substring(0, idx),
                    content = line.substring(idx + 1)
                )
            }

    private fun encodeTasks(tasks: List<PlannerTask>): String =
        tasks.joinToString("\n") { task ->
            "${task.id.replace("|", "")}|${if (task.isDone) "1" else "0"}|${task.title.replace("\n", " ").replace("|", "/")}"
        }

    private fun decodeTasks(raw: String): List<PlannerTask> =
        raw.lines()
            .filter { it.count { ch -> ch == '|' } >= 2 }
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                if (parts.size < 3) null else PlannerTask(
                    id = parts[0],
                    isDone = parts[1] == "1",
                    title = parts[2]
                )
            }
}
