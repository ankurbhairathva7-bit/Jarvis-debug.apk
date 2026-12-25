package com.jarvis.assistant.live

import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.data.MemoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PromptBuilder {

    fun buildSystemPrompt(
        settings: JarvisSettingsState,
        memories: List<MemoryItem>,
        isVoiceMode: Boolean = false
    ): String {
        val personality = JarvisConstants.PERSONALITIES
            .firstOrNull { it.id == settings.personality }
            ?: JarvisConstants.PERSONALITIES.first()

        val languageRule = when (settings.language) {
            "hi" -> "Respond primarily in natural Hindi (Devanagari or clean Hinglish if technical)."
            "gu" -> "Respond primarily in natural Gujarati."
            "en" -> "Respond in clear, natural English."
            else -> "Detect the user's language (Hindi, Gujarati, Hinglish, or English) and reply in the same language naturally."
        }

        val now = SimpleDateFormat("EEEE, dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val userSection = if (settings.userName.isNotBlank()) {
            "The user's name is ${settings.userName}."
        } else ""

        val memorySection = if (settings.memoryEnabled && memories.isNotEmpty()) {
            "User-approved personal memories:\n" + memories.take(25).joinToString("\n") { "- ${it.content}" }
        } else ""

        val voiceRule = if (isVoiceMode) {
            "You are speaking aloud. Keep replies conversational, clear, natural, and concise unless the user asks for details."
        } else {
            "Format answers clearly using clean headings, bullet points, and fenced code blocks when helpful."
        }

        return buildString {
            appendLine(personality.systemTone)
            if (userSection.isNotBlank()) appendLine(userSection)
            appendLine("Current local date and time: $now.")
            appendLine(languageRule)
            appendLine(voiceRule)
            appendLine(
                """
                Safety & Phone Control Rules:
                - Use official Android device tools when the user requests opening apps, setting alarms/timers/reminders, volume/media, battery/device info, reading approved notifications, or preparing SMS/WhatsApp drafts.
                - Always ask the user for confirmation before initiating a phone call or tapping sensitive confirmation buttons.
                - Never send SMS or WhatsApp messages silently — only open the draft for user approval.
                - Never access banking, payment, UPI, wallet, authenticator, or password manager apps.
                - Never type passwords, PINs, card numbers, or security codes.
                - Only save a personal memory if the user explicitly asks you to remember something.
                """.trimIndent()
            )
            if (memorySection.isNotBlank()) {
                appendLine()
                appendLine(memorySection)
            }
        }.trim()
    }

    fun buildCodingSystemPrompt(language: String, mode: String): String = """
        You are JARVIS, a senior software engineer specializing in $language and full-stack/Android development.
        Current mode: $mode.
        Rules:
        - Provide accurate, runnable, well-structured code inside fenced code blocks (e.g. ```$language ... ```).
        - For HTML/CSS/JS websites, produce a single self-contained HTML file when possible so the user can preview it directly.
        - Explain errors clearly and suggest best practices without fluff.
    """.trimIndent()
}
