package com.example.core.ai

import com.example.core.i18n.AppLanguage
import com.example.core.i18n.ZiyaStrings
import com.example.core.privacy.MemoryItem
import com.example.core.privacy.PlannerTask
import com.example.core.voice.VoiceCommandAction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OfflineContextSnapshot(
    val isOnline: Boolean = false,
    val memories: List<MemoryItem> = emptyList(),
    val tasks: List<PlannerTask> = emptyList(),
    val onSaveNote: (suspend (String) -> Boolean)? = null
)

object OfflineAssistantCore {

    private val enToBnDictionary = mapOf(
        "hello" to "হ্যালো / নমস্কার / আসসালামু আলাইকুম",
        "hi" to "হ্যালো!",
        "good morning" to "শুভ সকাল",
        "good afternoon" to "শুভ অপরাহ্ন",
        "good evening" to "শুভ সন্ধ্যা",
        "good night" to "শুভ রাত্রি",
        "thank you" to "ধন্যবাদ",
        "thanks" to "ধন্যবাদ",
        "how are you" to "আপনি কেমন আছেন?",
        "i am fine" to "আমি ভালো আছি",
        "yes" to "হ্যাঁ",
        "no" to "না",
        "please" to "অনুগ্রহ করে",
        "sorry" to "দুঃখিত",
        "welcome" to "স্বাগতম",
        "water" to "পানি / জল",
        "food" to "খাবার",
        "help" to "সাহায্য",
        "friend" to "বন্ধু",
        "good" to "ভালো",
        "love" to "ভালোবাসা"
    )

    private val bnToEnDictionary = mapOf(
        "হ্যালো" to "Hello",
        "সালাম" to "Peace / Greetings",
        "আসসালামু আলাইকুম" to "Peace be upon you (Greetings)",
        "ধন্যবাদ" to "Thank you",
        "শুভ সকাল" to "Good morning",
        "শুভ সন্ধ্যা" to "Good evening",
        "শুভ রাত্রি" to "Good night",
        "কেমন আছেন" to "How are you?",
        "কেমন আছো" to "How are you?",
        "ভালো আছি" to "I am fine",
        "হ্যাঁ" to "Yes",
        "না" to "No",
        "দুঃখিত" to "Sorry",
        "সাহায্য" to "Help",
        "বন্ধু" to "Friend",
        "পানি" to "Water",
        "খাবার" to "Food",
        "ভালো" to "Good"
    )

    suspend fun handleAction(
        action: VoiceCommandAction,
        language: AppLanguage,
        snapshot: OfflineContextSnapshot = OfflineContextSnapshot()
    ): AiAssistantResponse {
        val isBn = language == AppLanguage.BN
        return when (action) {
            VoiceCommandAction.OpenCamera -> {
                val msg = if (isBn) "আপনার অনুরোধে ক্যামেরা প্রস্তুত করা হচ্ছে।" else "Preparing to open your camera."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.TakePicture -> {
                val msg = if (isBn) "ছবি তোলার জন্য ক্যামেরা চালু করছি।" else "Launching camera to take a picture."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.OpenGallery -> {
                val msg = if (isBn) "আপনার গ্যালারি থেকে ছবি বাছাই করার পিকার খুলছি।" else "Opening your photo gallery picker."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.OpenYouTube -> {
                val msg = if (isBn) {
                    if (snapshot.isOnline) "ইউটিউব খুলছি।" else "ইউটিউব অ্যাপ খুলছি (ভিডিও চালাতে ইন্টারনেট প্রয়োজন)।"
                } else {
                    if (snapshot.isOnline) "Opening YouTube for you." else "Opening YouTube app (internet needed to stream)."
                }
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.OpenSettings -> {
                val msg = if (isBn) "অ্যান্ড্রয়েড সেটিংস খুলছি।" else "Opening Android Settings."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.TellStory -> {
                val strings = if (isBn) ZiyaStrings.bengali else ZiyaStrings.english
                val story = "${strings.storyTitle}\n\n${strings.storyBody}"
                AiAssistantResponse(replyText = story, speakText = story, action = action)
            }
            VoiceCommandAction.StartConversation -> {
                val msg = if (isBn) "মেসেজ পেজে কথোপকথন খুলছি।" else "Opening conversation mode in Messages."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.OpenCalculator -> {
                val msg = if (isBn) "ক্যালকুলেটর খুলছি।" else "Opening Calculator."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            is VoiceCommandAction.CalculateExpression -> {
                val evaluated = evaluateArithmetic(action.expression)
                val msg = if (evaluated != null) {
                    if (isBn) {
                        "হিসাবের ফলাফল: ${action.expression} = ${toBengaliDigits(evaluated)}"
                    } else {
                        "Calculation result: ${action.expression} = $evaluated"
                    }
                } else {
                    if (isBn) {
                        "দুঃখিত, এই গাণিতিক হিসাবটি করা যায়নি। প্রিসিশন ক্যালকুলেটর ব্যবহার করুন।"
                    } else {
                        "Couldn't evaluate that expression. Try opening Calculator for full controls."
                    }
                }
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            is VoiceCommandAction.OpenGoogleSearch -> {
                if (snapshot.isOnline) {
                    val msg = if (isBn) {
                        "ব্রাউজারে গুগল সার্চ খোলা হচ্ছে: \"${action.query}\""
                    } else {
                        "Searching Google in browser for \"${action.query}\"."
                    }
                    AiAssistantResponse(replyText = msg, speakText = msg, action = action)
                } else {
                    val msg = if (isBn) {
                        "ইন্টারনেট সংযোগ নেই, তাই গুগল সার্চ খোলা যাচ্ছে না। আপনি অফলাইন কমান্ড, নোট বা ক্যালকুলেটর ব্যবহার করতে পারেন।"
                    } else {
                        "No internet connection for Google Search. You can still use offline commands, notes, or Calculator."
                    }
                    AiAssistantResponse(replyText = msg, speakText = msg, usedOfflineFallback = true)
                }
            }
            VoiceCommandAction.GetDateTime -> {
                val msg = formattedLocalDateTime(isBn)
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.ShowNotesAndTasks -> {
                val msg = buildNotesAndTasksSummary(isBn, snapshot.memories, snapshot.tasks)
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            is VoiceCommandAction.SaveLocalNote -> {
                val saved = snapshot.onSaveNote?.invoke(action.note) ?: false
                val msg = if (saved) {
                    if (isBn) "আপনার স্থানীয় নোটে সংরক্ষণ করা হয়েছে: \"${action.note}\""
                    else "Saved to your local notes: \"${action.note}\""
                } else {
                    if (isBn) "স্মার্ট মেমরি প্রাইভেসি সেটিংসে বন্ধ আছে। নোট সংরক্ষণ করতে আগে এটি চালু করুন।"
                    else "Smart Memory is disabled in Privacy Controls. Enable it to save local notes."
                }
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.OfflineHelp -> {
                val msg = buildOfflineHelp(isBn)
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            is VoiceCommandAction.OpenTranslate -> {
                val msg = if (isBn) "দ্রুত অনুবাদক টুল খুলছি।" else "Opening quick translator."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            VoiceCommandAction.EmergencyStop -> {
                val msg = if (isBn) "জরুরি স্টপ সক্রিয় হয়েছে। সব অডিও ও মাইক বন্ধ।"
                else "Emergency stop activated. Audio and mic halted."
                AiAssistantResponse(replyText = msg, speakText = msg, action = action)
            }
            is VoiceCommandAction.Unknown -> {
                handleOfflineConversationOrFallback(action.rawTranscript, language, reasonBanner = null)
            }
        }
    }

    fun handleOfflineConversationOrFallback(
        rawInput: String,
        language: AppLanguage,
        reasonBanner: String?
    ): AiAssistantResponse {
        val text = rawInput.trim()
        val lower = text.lowercase()
        val isBn = language == AppLanguage.BN || text.any { it in '\u0980'..'\u09FF' }

        // Basic predefined offline greetings & identity responses (honestly marked as Offline Mode)
        val matchedPredefined = when {
            containsAny(lower, "hello", "hi", "hey", "salam", "assalamu", "হ্যালো", "নমস্কার", "আসসালামু") -> {
                if (isBn) {
                    "হ্যালো! আমি জিয়া, এখন অফলাইন মোডে আছি। ইন্টারনেট ছাড়াই আপনি সময়, তারিখ, ক্যালকুলেটর, নোট, ক্যামেরা ও ডিভাইস কমান্ড ব্যবহার করতে পারবেন।"
                } else {
                    "Hello! I'm Ziya in Offline Mode. Without internet, I can still tell the time, do calculations, manage local notes, open Camera/Settings, or tell a story."
                }
            }
            containsAny(lower, "how are you", "কেমন আছো", "কেমন আছেন") -> {
                if (isBn) {
                    "আমি ভালো আছি! এখন অফলাইন মোডে কাজ করছি। কোনো স্থানীয় কমান্ড লাগলে বলুন।"
                } else {
                    "I'm running smoothly in Offline Mode! Let me know if you need time, notes, math, or device shortcuts."
                }
            }
            containsAny(lower, "who are you", "your name", "তুমি কে", "তোমার নাম") -> {
                if (isBn) {
                    "আমি জিয়া এআই, আপনার ব্যক্তিগত দ্বিভাষিক সহায়ক। অনলাইনে আমি ফ্রি Gemini এআই ব্যবহার করি এবং অফলাইনে স্থানীয় কমান্ড ও নোট চালাই।"
                } else {
                    "I am Ziya AI, your bilingual assistant. Online I use the Gemini Free Tier, and offline I handle local device commands, notes, time, and utilities."
                }
            }
            containsAny(lower, "thank", "ধন্যবাদ", "শুকরিয়া") -> {
                if (isBn) "স্বাগতম! আরও কোনো স্থানীয় সাহায্য লাগলে বলুন।"
                else "You're welcome! Ask anytime if you need another command or note."
            }
            else -> null
        }

        if (matchedPredefined != null) {
            val reply = if (reasonBanner.isNullOrBlank()) matchedPredefined else "$reasonBanner\n\n$matchedPredefined"
            return AiAssistantResponse(
                replyText = reply,
                speakText = matchedPredefined,
                usedOfflineFallback = true
            )
        }

        // Honest, non-deceptive response for open-ended generative prompts while offline
        val honestOfflineNotice = if (isBn) {
            buildString {
                if (!reasonBanner.isNullOrBlank()) {
                    append(reasonBanner)
                    append("\n\n")
                }
                append("অফলাইন মোড সক্রিয়: এটি একটি স্থানীয় কমান্ড সিস্টেম, পূর্ণ জেনারেটিভ এআই মডেল নয়। আপনার প্রশ্নটির বিস্তারিত উত্তর দিতে ইন্টারনেট এবং Gemini ফ্রি এআই সংযোগ প্রয়োজন।\n\n")
                append("অফলাইনে এখনই যা করতে পারেন: \"কয়টা বাজে\", \"হিসাব ২৫ + ১৫\", \"নোট দেখাও\", \"নোট রাখো ...\", \"ক্যামেরা খোলো\", \"গল্প বলো\" অথবা \"সাহায্য\"।")
            }
        } else {
            buildString {
                if (!reasonBanner.isNullOrBlank()) {
                    append(reasonBanner)
                    append("\n\n")
                }
                append("Offline Mode Active: Offline mode runs local commands rather than a generative AI model, so answering open-ended questions requires an internet connection and available Free Tier AI.\n\n")
                append("Available offline right now: \"What time is it?\", \"Calculate 24 * 5\", \"Show notes\", \"Note: ...\", \"Open Camera\", \"Tell me a story\", or \"Help\".")
            }
        }

        return AiAssistantResponse(
            replyText = honestOfflineNotice,
            speakText = if (isBn) "অফলাইন মোড চালু আছে। স্থানীয় কমান্ড, সময়, নোট বা ক্যালকুলেটর ব্যবহার করতে পারেন।"
            else "Offline Mode is active. You can use local commands, time, notes, or Calculator.",
            usedOfflineFallback = true
        )
    }

    fun translateOfflinePhrase(phrase: String, targetLanguageHint: AppLanguage): String {
        val clean = phrase.trim()
        val lower = clean.lowercase()
        val hasBengali = clean.any { it in '\u0980'..'\u09FF' }

        if (hasBengali) {
            bnToEnDictionary[clean]?.let { return it }
            bnToEnDictionary.entries.firstOrNull { clean.contains(it.key) }?.let { return it.value }
            return "Offline dictionary match not found for \"$clean\". Connect to internet for full Gemini AI translation."
        }

        enToBnDictionary[lower]?.let { return it }
        enToBnDictionary.entries.firstOrNull { lower.contains(it.key) }?.let { return it.value }
        return if (targetLanguageHint == AppLanguage.BN) {
            "\"$clean\"-এর অফলাইন শব্দার্থ পাওয়া যায়নি। পূর্ণ এআই অনুবাদের জন্য ইন্টারনেট চালু করুন।"
        } else {
            "No offline dictionary match for \"$clean\". Reconnect to internet for full Gemini AI translation."
        }
    }

    fun formattedLocalDateTime(isBn: Boolean, nowMillis: Long = System.currentTimeMillis()): String {
        val date = Date(nowMillis)
        return if (isBn) {
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.US).format(date)
            val dateFmt = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.forLanguageTag("bn-BD")).format(date)
            "স্থানীয় সময় ও তারিখ: ${toBengaliDigits(timeFmt)} • ${toBengaliDigits(dateFmt)}"
        } else {
            val fmt = SimpleDateFormat("hh:mm a • EEEE, MMM dd, yyyy", Locale.US).format(date)
            "Local Date & Time: $fmt"
        }
    }

    private fun buildNotesAndTasksSummary(
        isBn: Boolean,
        memories: List<MemoryItem>,
        tasks: List<PlannerTask>
    ): String = buildString {
        if (isBn) {
            append("স্থানীয় নোট ও দৈনিক পরিকল্পনা:\n")
            if (memories.isEmpty()) append("• কোনো সংরক্ষিত নোট নেই।\n")
            else memories.take(5).forEach { append("• নোট: ${it.content}\n") }
            if (tasks.isEmpty()) append("• কোনো দৈনিক কাজ যোগ করা হয়নি।")
            else tasks.take(5).forEach {
                val mark = if (it.isDone) "✓" else "○"
                append("$mark ${it.title}\n")
            }
        } else {
            append("Local Notes & Planner:\n")
            if (memories.isEmpty()) append("• No local notes saved yet.\n")
            else memories.take(5).forEach { append("• Note: ${it.content}\n") }
            if (tasks.isEmpty()) append("• No planner tasks added yet.")
            else tasks.take(5).forEach {
                val mark = if (it.isDone) "[Done]" else "[Todo]"
                append("• $mark ${it.title}\n")
            }
        }
    }.trim()

    private fun buildOfflineHelp(isBn: Boolean): String = if (isBn) {
        "অফলাইন কমান্ড তালিকা:\n" +
            "• \"ক্যামেরা খোলো\" / \"ছবি তোলো\"\n" +
            "• \"সেটিংস খোলো\" / \"ইউটিউব খোলো\"\n" +
            "• \"ক্যালকুলেটর\" বা \"হিসাব ২৫ + ১৫\"\n" +
            "• \"কয়টা বাজে\" / \"আজকের তারিখ\"\n" +
            "• \"নোট দেখাও\" / \"নোট রাখো ...\"\n" +
            "• \"গল্প বলো\" / \"জরুরি স্টপ\""
    } else {
        "Available Offline Commands:\n" +
            "• \"Open Camera\" / \"Take a picture\"\n" +
            "• \"Open Settings\" / \"Open YouTube\"\n" +
            "• \"Open Calculator\" or \"Calculate 24 * 5\"\n" +
            "• \"What time is it?\" / \"Today's date\"\n" +
            "• \"Show notes\" / \"Note: Buy books\"\n" +
            "• \"Tell me a story\" / \"Emergency Stop\""
    }

    fun evaluateArithmetic(expression: String): String? {
        val cleaned = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null

        return try {
            val tokens = mutableListOf<String>()
            var index = 0
            while (index < cleaned.length) {
                val ch = cleaned[index]
                if ((ch.isDigit() || ch == '.') ||
                    ((ch == '+' || ch == '-') && (index == 0 || cleaned[index - 1] in charArrayOf('+', '-', '*', '/')))
                ) {
                    val start = index
                    index++
                    while (index < cleaned.length && (cleaned[index].isDigit() || cleaned[index] == '.')) {
                        index++
                    }
                    tokens.add(cleaned.substring(start, index))
                } else if (ch in charArrayOf('+', '-', '*', '/')) {
                    tokens.add(ch.toString())
                    index++
                } else {
                    return null
                }
            }

            if (tokens.isEmpty() || tokens.size % 2 == 0) return null
            val values = mutableListOf<Double>()
            val ops = mutableListOf<String>()
            values.add(tokens[0].toDouble())
            var i = 1
            while (i < tokens.size) {
                val op = tokens[i]
                val rhs = tokens[i + 1].toDouble()
                if (op == "*" || op == "/") {
                    val lhs = values.removeAt(values.lastIndex)
                    if (op == "/" && rhs == 0.0) return null
                    values.add(if (op == "*") lhs * rhs else lhs / rhs)
                } else {
                    ops.add(op)
                    values.add(rhs)
                }
                i += 2
            }

            var total = values[0]
            for (j in ops.indices) {
                total = if (ops[j] == "+") total + values[j + 1] else total - values[j + 1]
            }

            if (total % 1.0 == 0.0) total.toLong().toString() else String.format(Locale.US, "%.4f", total).trimEnd('0').trimEnd('.')
        } catch (_: Exception) {
            null
        }
    }

    private fun toBengaliDigits(input: String): String {
        val map = mapOf(
            '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
            '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
        )
        return buildString(input.length) {
            input.forEach { ch -> append(map[ch] ?: ch) }
        }
    }

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }
}
