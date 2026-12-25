package com.jarvis.assistant.data

data class VoiceOption(
    val name: String,
    val label: String,
    val isFemale: Boolean,
    val style: String
)

data class LanguageOption(
    val code: String,
    val label: String,
    val localeTag: String
)

data class PersonalityOption(
    val id: String,
    val label: String,
    val description: String,
    val systemTone: String
)

enum class JarvisThemeMode(val id: String, val label: String) {
    DEEP_NAVY("deep_navy", "Deep Navy (Neon)"),
    PURE_DARK("pure_dark", "AMOLED Black"),
    MIDNIGHT_VIOLET("midnight_violet", "Midnight Violet"),
    LIGHT("light", "Clean Light")
}

object JarvisConstants {
    const val APP_NAME = "JARVIS"

    // Preserved real-time voice endpoint from Jarvis v1.0
    const val GEMINI_LIVE_WS_BASE =
        "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    const val GEMINI_REST_BASE =
        "https://generativelanguage.googleapis.com/v1beta"

    const val DEFAULT_LIVE_MODEL = "models/gemini-3.1-flash-live-preview"
    const val DEFAULT_CHAT_MODEL = "gemini-3.5-flash-lite"
    const val DEFAULT_IMAGE_MODEL = "imagen-3.0-generate-002"
    const val DEFAULT_VIDEO_MODEL = "veo-2.0-generate-001"

    val LIVE_MODELS = listOf(
        "models/gemini-3.1-flash-live-preview",
        "models/gemini-2.0-flash-live-001"
    )

    val CHAT_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.8-flash",
        "gemini-4-neon"
    )

    val IMAGE_MODELS = listOf(
        "imagen-3.0-generate-002",
        "gemini-2.0-flash-exp-image-generation"
    )

    val VIDEO_MODELS = listOf(
        "veo-2.0-generate-001"
    )

    // Preserved all 8 voices from Jarvis v1.0
    val VOICES = listOf(
        VoiceOption("Aoede", "Aoede (Natural Female)", true, "Warm & expressive"),
        VoiceOption("Kore", "Kore (Calm Female)", true, "Clear & polite"),
        VoiceOption("Leda", "Leda (Soft Female)", true, "Gentle & friendly"),
        VoiceOption("Zephyr", "Zephyr (Bright Female)", true, "Energetic & crisp"),
        VoiceOption("Puck", "Puck (Neutral Male)", false, "Upbeat & casual"),
        VoiceOption("Charon", "Charon (Deep Male)", false, "Steady & formal"),
        VoiceOption("Fenrir", "Fenrir (Bold Male)", false, "Confident & direct"),
        VoiceOption("Orus", "Orus (Classic Male)", false, "Calm & professional")
    )
    const val DEFAULT_VOICE = "Aoede"

    val LANGUAGES = listOf(
        LanguageOption("auto", "Auto (Detect)", "en-IN"),
        LanguageOption("en", "English", "en-IN"),
        LanguageOption("hi", "हिन्दी (Hindi)", "hi-IN"),
        LanguageOption("gu", "ગુજરાતી (Gujarati)", "gu-IN")
    )

    val PERSONALITIES = listOf(
        PersonalityOption(
            id = "jarvis",
            label = "JARVIS Classic",
            description = "Smart, polite, futuristic & concise",
            systemTone = "You are JARVIS, a smart, polite, calm, and highly capable personal AI assistant. Balance warmth with precision."
        ),
        PersonalityOption(
            id = "friendly",
            label = "Friendly Companion",
            description = "Warm, conversational & encouraging",
            systemTone = "You are JARVIS in Friendly mode: warm, empathetic, approachable, and natural like a trusted companion."
        ),
        PersonalityOption(
            id = "coder",
            label = "Pro Engineer",
            description = "Technical, accurate & code-focused",
            systemTone = "You are JARVIS in Pro Engineer mode: precise, analytical, writing clean production-grade code with concise explanations."
        ),
        PersonalityOption(
            id = "concise",
            label = "Ultra Concise",
            description = "Short, fast, direct answers",
            systemTone = "You are JARVIS in Concise mode: answer directly in as few words as needed while remaining accurate and helpful."
        )
    )

    // Preserved wake-word settings from Jarvis v1.0
    val WAKE_PHRASES = listOf("hey jarvis", "ok jarvis", "jarvis")
    const val WAKE_GRAMMAR_JSON = """["hey jarvis","ok jarvis","jarvis","[unk]"]"""

    const val SAMPLE_RATE_MIC = 16000
    const val SAMPLE_RATE_PLAYBACK = 24000
    const val MIC_FRAME_BYTES = 1280
    const val SILENCE_TIMEOUT_MS = 25000L
    const val TOOL_TIMEOUT_MS = 7000L
    const val MAX_RECONNECT_RETRIES = 3

    const val PLAIN_PREFS_NAME = "jarvis_prefs"
    const val SECRET_PREFS_NAME = "jarvis_secret_prefs"
}
