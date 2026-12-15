package com.example.core.ai

import com.example.core.i18n.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

enum class StudyFocusMode(val key: String) {
    EXPLAIN("explain"),
    MATH_STEPS("math"),
    SHORT_NOTES("notes"),
    PRACTICE_QUIZ("quiz")
}

data class StudyQuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

enum class StoryCategory(val key: String) {
    MORAL("moral"),
    ADVENTURE("adventure"),
    MYSTERY("mystery"),
    EDUCATIONAL("educational")
}

data class StoryChapter(
    val number: Int,
    val title: String,
    val content: String
)

data class GeneratedStory(
    val id: String,
    val title: String,
    val description: String,
    val category: StoryCategory,
    val language: AppLanguage,
    val chapters: List<StoryChapter>,
    val isOfflineSample: Boolean = false,
    val savedAtMillis: Long = System.currentTimeMillis()
) {
    fun fullNarrationText(): String = buildString {
        append(title)
        if (description.isNotBlank()) {
            append(". ")
            append(description)
        }
        chapters.forEach { ch ->
            append(". ")
            append(ch.title)
            append(". ")
            append(ch.content)
        }
    }
}

object ZiyaStructuredContentParser {

    fun parseQuizJson(rawJson: String): List<StudyQuizQuestion> {
        return try {
            val root = JSONObject(rawJson)
            val array = root.optJSONArray("questions") ?: return emptyList()
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val q = obj.optString("question").trim()
                    val optsJson = obj.optJSONArray("options") ?: JSONArray()
                    val opts = (0 until optsJson.length())
                        .map { idx -> optsJson.optString(idx).trim() }
                        .filter { it.isNotEmpty() }
                    val correctIdx = obj.optInt("correctIndex", 0)
                        .coerceIn(0, (opts.size - 1).coerceAtLeast(0))
                    val explanation = obj.optString("explanation").trim()
                    if (q.isNotEmpty() && opts.size >= 2) {
                        add(
                            StudyQuizQuestion(
                                question = q,
                                options = opts,
                                correctIndex = correctIdx,
                                explanation = explanation
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseStoryJson(
        id: String,
        rawJson: String,
        category: StoryCategory,
        language: AppLanguage
    ): GeneratedStory? {
        return try {
            val root = JSONObject(rawJson)
            val title = root.optString("title").trim()
            val description = root.optString("description").trim()
            val chaptersArray = root.optJSONArray("chapters") ?: return null
            val chapters = buildList {
                for (i in 0 until chaptersArray.length()) {
                    val item = chaptersArray.optJSONObject(i) ?: continue
                    val chTitle = item.optString("chapterTitle").trim()
                    val chContent = item.optString("content").trim()
                    if (chContent.isNotEmpty()) {
                        add(
                            StoryChapter(
                                number = size + 1,
                                title = chTitle.ifEmpty {
                                    if (language == AppLanguage.BN) "অধ্যায় ${size + 1}" else "Chapter ${size + 1}"
                                },
                                content = chContent
                            )
                        )
                    }
                }
            }
            if (title.isEmpty() || chapters.isEmpty()) null
            else GeneratedStory(
                id = id,
                title = title,
                description = description,
                category = category,
                language = language,
                chapters = chapters,
                isOfflineSample = false
            )
        } catch (_: Exception) {
            null
        }
    }

    fun defaultOfflineStories(): List<GeneratedStory> = listOf(
        GeneratedStory(
            id = "offline_story_en_1",
            title = "The Lantern of Neo-Dhaka",
            description = "A gentle futuristic moral story about curiosity, kindness, and teamwork.",
            category = StoryCategory.MORAL,
            language = AppLanguage.EN,
            isOfflineSample = true,
            chapters = listOf(
                StoryChapter(
                    number = 1,
                    title = "Chapter 1: Starlight Over Rooftops",
                    content = "High above the neon skyline of Neo-Dhaka, a small solar satellite named Ziya watched over quiet rooftops. Whenever evening fog covered the river bridges, her sensors spotted travelers searching for home."
                ),
                StoryChapter(
                    number = 2,
                    title = "Chapter 2: The Lost Notebook",
                    content = "One rainy night, a young student dropped her science notebook near the ferry pier. Ziya gently lowered a tiny drone beacon to illuminate the dry path and guided the student straight back to her family."
                ),
                StoryChapter(
                    number = 3,
                    title = "Chapter 3: A Shared Light",
                    content = "The next morning, neighbors placed small solar lanterns on every balcony. They learned that technology shines brightest when paired with human care and kindness."
                )
            )
        ),
        GeneratedStory(
            id = "offline_story_bn_1",
            title = "নব-ঢাকার আলোকবর্তিকা",
            description = "দয়া, বুদ্ধিমত্তা ও দলগত চেষ্টার ওপর একটি ছোট্ট শিশুতোষ নৈতিক গল্প।",
            category = StoryCategory.MORAL,
            language = AppLanguage.BN,
            isOfflineSample = true,
            chapters = listOf(
                StoryChapter(
                    number = 1,
                    title = "অধ্যায় ১: ছাদের ওপরে তারার আলো",
                    content = "ভবিষ্যতের ঝলমলে নব-ঢাকা শহরের আকাশে ছোট্ট এক সোলার স্যাটেলাইট 'জিয়া' নীরব ছাদগুলো পাহারা দিত। সন্ধ্যায় নদীর সেতুতে কুয়াশা নামলে সে পথিকদের নিরাপদ পথ দেখাত।"
                ),
                StoryChapter(
                    number = 2,
                    title = "অধ্যায় ২: হারিয়ে যাওয়া খাতা",
                    content = "এক বৃষ্টির সন্ধ্যায় ছোট্ট রাহা তার বিজ্ঞানের খাতাটি ঘাটের পাশে হারিয়ে ফেলে। জিয়া আলো ফেলে নিরাপদ পথ দেখিয়ে রাহাকে খাতা খুঁজে পেতে এবং বাড়ি ফিরতে সাহায্য করে।"
                ),
                StoryChapter(
                    number = 3,
                    title = "অধ্যায় ৩: সম্মিলিত আলো",
                    content = "পরদিন পাড়ার সবাই বারান্দায় ছোট ছোট সৌরলণ্ঠন জ্বালিয়ে রাখল। সবাই বুঝল—প্রযুক্তি তখনই সবচেয়ে সুন্দর হয়, যখন তা মানুষের ভালোবাসা ও সাহায্যে কাজে লাগে।"
                )
            )
        ),
        GeneratedStory(
            id = "offline_story_en_2",
            title = "The Secret of the Sunlit Observatory",
            description = "An educational science mystery for curious young minds.",
            category = StoryCategory.EDUCATIONAL,
            language = AppLanguage.EN,
            isOfflineSample = true,
            chapters = listOf(
                StoryChapter(
                    number = 1,
                    title = "Chapter 1: The Whispering Sundial",
                    content = "At the old hilltop observatory, the bronze sundial cast no shadow at noon. Maya wondered how ancient astronomers measured time without digital clocks."
                ),
                StoryChapter(
                    number = 2,
                    title = "Chapter 2: The Angle of Light",
                    content = "By tilting a mirror toward the zenith, she realized the sun passes nearly straight overhead on the solstice, teaching her how Earth's axial tilt shapes our seasons."
                )
            )
        ),
        GeneratedStory(
            id = "offline_story_en_3",
            title = "Voyage Across the Sundarbans Mist",
            description = "An adventure tale of young explorers navigating the emerald mangrove rivers.",
            category = StoryCategory.ADVENTURE,
            language = AppLanguage.EN,
            isOfflineSample = true,
            chapters = listOf(
                StoryChapter(
                    number = 1,
                    title = "Chapter 1: The Wooden Compass",
                    content = "Araf and Nila boarded a quiet solar boat at dawn as golden light shimmered across the mangrove creeks."
                ),
                StoryChapter(
                    number = 2,
                    title = "Chapter 2: Footprints by the Creek",
                    content = "Spotting deer tracks near the mudbank, they logged their wildlife observations safely from the boat and returned before sunset."
                )
            )
        ),
        GeneratedStory(
            id = "offline_story_bn_2",
            title = "পুরনো লাইব্রেরির রহস্যময় চিঠি",
            description = "বইয়ের পাতায় লুকানো সংকেত নিয়ে একটি রোমাঞ্চকর রহস্য গল্প।",
            category = StoryCategory.MYSTERY,
            language = AppLanguage.BN,
            isOfflineSample = true,
            chapters = listOf(
                StoryChapter(
                    number = 1,
                    title = "অধ্যায় ১: ধুলোমাখা খাম",
                    content = "স্কুল লাইব্রেরির পুরনো বিশ্বকোষের ভেতর তানহা একটি ভাঁজ করা কাগজ পেল, যেখানে লেখা ছিল—'দুপুর বারোটায় ছায়ার দিকে তাকাও'।"
                ),
                StoryChapter(
                    number = 2,
                    title = "অধ্যায় ২: লুকানো ফলক",
                    content = "লাইব্রেরির জানালার রোদ ঠিক দুপুর বারোটায় একটি তামার ফলকে গিয়ে পড়ল, যেখানে স্কুলের প্রতিষ্ঠাতাদের লেখা অনুপ্রেরণামূলক বার্তা খোদাই করা ছিল।"
                )
            )
        )
    )
}
