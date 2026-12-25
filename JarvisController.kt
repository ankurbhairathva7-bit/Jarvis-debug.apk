package com.jarvis.assistant.service

import android.content.Context
import com.jarvis.assistant.ai.GeminiApiClient
import com.jarvis.assistant.audio.MicRecorder
import com.jarvis.assistant.audio.PcmPlayer
import com.jarvis.assistant.audio.SpeechRecognizerManager
import com.jarvis.assistant.audio.TtsManager
import com.jarvis.assistant.data.ChatMessage
import com.jarvis.assistant.data.ConversationStore
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.data.JarvisPreferences
import com.jarvis.assistant.live.GeminiLiveClient
import com.jarvis.assistant.live.PromptBuilder
import com.jarvis.assistant.live.ToolCallRequest
import com.jarvis.assistant.tools.DeviceTools
import com.jarvis.assistant.tools.PendingConfirmation
import com.jarvis.assistant.tools.ScreenInspector
import com.jarvis.assistant.tools.ToolDispatcher
import com.jarvis.assistant.wake.WakeWordEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrbState {
    IDLE, CONNECTING, LISTENING, THINKING, SPEAKING, ERROR
}

data class JarvisUiState(
    val orbState: OrbState = OrbState.IDLE,
    val amplitude: Float = 0f,
    val statusText: String = "Tap mic to speak with JARVIS",
    val liveTranscript: String = "",
    val lastAssistantLine: String = "Hello, I am JARVIS. How can I help you today?",
    val isLiveSessionActive: Boolean = false,
    val isChatBusy: Boolean = false,
    val wakeStatus: String = "Off",
    val batterySummary: String = "",
    val pendingConfirmation: PendingConfirmation? = null
)

class JarvisController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val prefs = JarvisPreferences(appContext)
    val store = ConversationStore(appContext)
    val apiClient = GeminiApiClient(appContext)
    val deviceTools = DeviceTools(appContext)
    private val screenInspector = ScreenInspector()

    val tts = TtsManager(appContext)
    val stt = SpeechRecognizerManager(appContext)

    private val _uiState = MutableStateFlow(
        JarvisUiState(batterySummary = deviceTools.getBatteryInfo())
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    val toolDispatcher = ToolDispatcher(
        deviceTools = deviceTools,
        screenInspector = screenInspector,
        conversationStore = store,
        onConfirmationNeeded = { confirmation ->
            _uiState.update { it.copy(pendingConfirmation = confirmation) }
        }
    )

    private var liveClient: GeminiLiveClient? = null
    private var micRecorder: MicRecorder? = null
    private var pcmPlayer: PcmPlayer? = null

    private val wakeEngine = WakeWordEngine(
        context = appContext,
        onWakeDetected = {
            scope.launch {
                _uiState.update { it.copy(statusText = "Wake word detected!") }
                if (!_uiState.value.isLiveSessionActive) {
                    startVoiceAssistant(useLiveIfAvailable = true)
                }
            }
        },
        onStatus = { status ->
            _uiState.update { it.copy(wakeStatus = status) }
        }
    )

    init {
        tts.onDone = {
            scope.launch {
                if (_uiState.value.orbState == OrbState.SPEAKING && !_uiState.value.isLiveSessionActive) {
                    _uiState.update { it.copy(orbState = OrbState.IDLE, statusText = "Ready") }
                    if (prefs.state.value.continuousMode) {
                        // Gentle pause handled on UI trigger or explicit restart
                    }
                }
            }
        }
    }

    fun refreshBattery() {
        _uiState.update { it.copy(batterySummary = deviceTools.getBatteryInfo()) }
    }

    fun toggleWakeWord(enable: Boolean) {
        prefs.setWakeWordEnabled(enable)
        if (enable) {
            wakeEngine.start()
            JarvisForegroundService.start(appContext, "Listening for Hey JARVIS")
        } else {
            wakeEngine.stop()
            _uiState.update { it.copy(wakeStatus = "Off") }
            if (!_uiState.value.isLiveSessionActive) JarvisForegroundService.stop(appContext)
        }
    }

    fun startVoiceAssistant(useLiveIfAvailable: Boolean = true) {
        val settings = prefs.state.value
        val key = prefs.getApiKey()
        if (key.isEmpty()) {
            _uiState.update {
                it.copy(
                    orbState = OrbState.ERROR,
                    statusText = "Add your Gemini API key in Settings first."
                )
            }
            return
        }
        interruptSpeech()
        if (useLiveIfAvailable) {
            startLiveVoiceSession(key)
        } else {
            startSttTtsTurn()
        }
    }

    private fun startLiveVoiceSession(apiKey: String) {
        stopLiveSession()
        val settings = prefs.state.value
        val systemPrompt = PromptBuilder.buildSystemPrompt(settings, store.memories.value, isVoiceMode = true)
        _uiState.update {
            it.copy(
                orbState = OrbState.CONNECTING,
                isLiveSessionActive = true,
                statusText = "Connecting to JARVIS Live...",
                liveTranscript = ""
            )
        }
        JarvisForegroundService.start(appContext, "Live voice conversation active")

        val player = PcmPlayer { amp ->
            _uiState.update {
                it.copy(
                    amplitude = amp,
                    orbState = if (amp > 0.02f) OrbState.SPEAKING else it.orbState
                )
            }
        }.also { it.start() }
        pcmPlayer = player

        val client = GeminiLiveClient(
            apiKey = apiKey,
            model = settings.liveModel,
            voiceName = settings.voice,
            systemPrompt = systemPrompt,
            listener = object : GeminiLiveClient.Listener {
                override fun onOpen() {
                    scope.launch {
                        _uiState.update { it.copy(orbState = OrbState.LISTENING, statusText = "Listening...") }
                        val recorder = MicRecorder(
                            onPcmFrame = { frame -> liveClient?.sendAudioPcm(frame) },
                            onAmplitude = { amp ->
                                if (_uiState.value.orbState != OrbState.SPEAKING) {
                                    _uiState.update { it.copy(amplitude = amp) }
                                }
                            }
                        )
                        recorder.start().onFailure { err ->
                            _uiState.update {
                                it.copy(orbState = OrbState.ERROR, statusText = err.message ?: "Mic error")
                            }
                        }
                        micRecorder = recorder
                    }
                }

                override fun onAudioPcm(pcm: ByteArray) {
                    player.enqueue(pcm)
                    _uiState.update { it.copy(orbState = OrbState.SPEAKING, statusText = "JARVIS speaking...") }
                }

                override fun onText(text: String) {
                    _uiState.update {
                        it.copy(
                            lastAssistantLine = if (it.orbState == OrbState.SPEAKING) it.lastAssistantLine + text else text
                        )
                    }
                }

                override fun onToolCall(calls: List<ToolCallRequest>) {
                    scope.launch {
                        for (c in calls) {
                            _uiState.update { it.copy(orbState = OrbState.THINKING, statusText = "Running ${c.name}...") }
                            val result = toolDispatcher.dispatch(c.name, c.args)
                            liveClient?.sendToolResponse(c.id, c.name, result)
                        }
                    }
                }

                override fun onTurnComplete() {
                    _uiState.update { it.copy(orbState = OrbState.LISTENING, statusText = "Listening...") }
                }

                override fun onError(message: String) {
                    scope.launch {
                        _uiState.update {
                            it.copy(
                                orbState = OrbState.ERROR,
                                isLiveSessionActive = false,
                                statusText = message
                            )
                        }
                        stopLiveSession(preserveStatus = true)
                    }
                }

                override fun onClosed() {
                    scope.launch {
                        if (_uiState.value.isLiveSessionActive) {
                            stopLiveSession()
                        }
                    }
                }
            }
        )
        liveClient = client
        client.connect()
    }

    fun startSttTtsTurn() {
        val settings = prefs.state.value
        val langTag = JarvisConstants.LANGUAGES.firstOrNull { it.code == settings.language }?.localeTag ?: "en-IN"
        _uiState.update { it.copy(orbState = OrbState.LISTENING, statusText = "Listening ($langTag)...") }
        stt.startListening(
            languageTag = langTag,
            onPartial = { p -> _uiState.update { it.copy(liveTranscript = p) } },
            onFinal = { text ->
                _uiState.update { it.copy(liveTranscript = text, orbState = OrbState.THINKING, statusText = "Thinking...") }
                scope.launch {
                    val convId = store.activeConversationId.value
                    val reply = sendChatMessageInternal(convId, text, imageUri = null, speakReply = true)
                    _uiState.update { it.copy(lastAssistantLine = reply) }
                }
            },
            onError = { err ->
                _uiState.update { it.copy(orbState = OrbState.IDLE, statusText = err) }
            }
        )
    }

    fun stopLiveSession(preserveStatus: Boolean = false) {
        micRecorder?.stop()
        micRecorder = null
        pcmPlayer?.stop()
        pcmPlayer = null
        liveClient?.close()
        liveClient = null
        stt.stop()
        _uiState.update {
            it.copy(
                isLiveSessionActive = false,
                amplitude = 0f,
                orbState = if (preserveStatus) it.orbState else OrbState.IDLE,
                statusText = if (preserveStatus) it.statusText else "Tap mic to speak with JARVIS"
            )
        }
        if (!prefs.state.value.wakeWordEnabled) {
            JarvisForegroundService.stop(appContext)
        }
    }

    fun interruptSpeech() {
        pcmPlayer?.interrupt()
        tts.stop()
        if (_uiState.value.isLiveSessionActive) {
            _uiState.update { it.copy(orbState = OrbState.LISTENING, statusText = "Listening...") }
        } else {
            _uiState.update { it.copy(orbState = OrbState.IDLE, statusText = "Ready") }
        }
    }

    fun sendChatMessage(text: String, imageUri: String? = null) {
        val convId = store.activeConversationId.value
        scope.launch {
            sendChatMessageInternal(convId, text, imageUri, speakReply = false)
        }
    }

    fun regenerateLastReply() {
        val convId = store.activeConversationId.value
        val remaining = store.removeLastModelMessage(convId)
        val lastUser = remaining.lastOrNull { it.role == "user" } ?: return
        scope.launch {
            requestModelReply(convId, remaining, speakReply = false, userPromptFallback = lastUser.text)
        }
    }

    private suspend fun sendChatMessageInternal(
        convId: String,
        text: String,
        imageUri: String?,
        speakReply: Boolean
    ): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && imageUri.isNullOrBlank()) return ""
        val userMsg = ChatMessage(role = "user", text = trimmed, imageUri = imageUri)
        store.appendMessage(convId, userMsg)
        val history = store.conversations.value.firstOrNull { it.id == convId }?.messages ?: listOf(userMsg)
        return requestModelReply(convId, history, speakReply, trimmed)
    }

    private suspend fun requestModelReply(
        convId: String,
        history: List<ChatMessage>,
        speakReply: Boolean,
        userPromptFallback: String
    ): String {
        val settings = prefs.state.value
        val systemPrompt = PromptBuilder.buildSystemPrompt(settings, store.memories.value, isVoiceMode = speakReply)
        _uiState.update { it.copy(isChatBusy = true, orbState = OrbState.THINKING, statusText = "Thinking...") }

        val res = apiClient.generateChatReply(
            apiKey = prefs.getApiKey(),
            model = settings.chatModel,
            systemPrompt = systemPrompt,
            history = history,
            enableTools = true
        )

        val finalText = res.fold(
            onSuccess = { ai ->
                if (ai.toolCalls.isNotEmpty()) {
                    val toolLogs = ai.toolCalls.map { (name, args) ->
                        val result = toolDispatcher.dispatch(name, args)
                        "• **$name**: $result"
                    }
                    val combined = buildString {
                        if (ai.text.isNotBlank()) appendLine(ai.text)
                        append(toolLogs.joinToString("\n"))
                    }
                    store.appendMessage(convId, ChatMessage(role = "model", text = combined))
                    combined
                } else {
                    val out = ai.text.ifBlank { "(Empty response)" }
                    store.appendMessage(convId, ChatMessage(role = "model", text = out))
                    out
                }
            },
            onFailure = { err ->
                val msg = err.message ?: "Request failed."
                store.appendMessage(convId, ChatMessage(role = "model", text = msg, isError = true))
                msg
            }
        )

        _uiState.update {
            it.copy(
                isChatBusy = false,
                orbState = if (speakReply && res.isSuccess) OrbState.SPEAKING else OrbState.IDLE,
                statusText = if (res.isSuccess) "Ready" else "Error",
                lastAssistantLine = finalText
            )
        }

        if (speakReply && res.isSuccess) {
            tts.speak(
                text = finalText,
                languageCode = settings.language,
                speed = settings.speechSpeed,
                pitch = settings.speechPitch,
                preferFemale = settings.preferFemaleVoice
            )
        }
        return finalText
    }

    fun resolveConfirmation(approved: Boolean) {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }
        if (approved) {
            scope.launch {
                val result = pending.onConfirm()
                _uiState.update { it.copy(statusText = result, lastAssistantLine = result) }
            }
        } else {
            _uiState.update { it.copy(statusText = "Action cancelled.") }
        }
    }

    fun destroy() {
        stopLiveSession()
        wakeEngine.stop()
        tts.shutdown()
    }
}
