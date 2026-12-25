package com.jarvis.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.jarvis.assistant.service.JarvisController
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.chat.ChatScreen
import com.jarvis.assistant.ui.components.AppRoute
import com.jarvis.assistant.ui.components.ConfirmationDialog
import com.jarvis.assistant.ui.components.JarvisBottomBar
import com.jarvis.assistant.ui.home.HomeScreen
import com.jarvis.assistant.ui.settings.PermissionManagerScreen
import com.jarvis.assistant.ui.settings.SettingsScreen
import com.jarvis.assistant.ui.theme.JarvisTheme
import com.jarvis.assistant.ui.tools.CodingAssistantScreen
import com.jarvis.assistant.ui.tools.ImageGeneratorScreen
import com.jarvis.assistant.ui.tools.VideoGeneratorScreen
import com.jarvis.assistant.ui.voice.VoiceAssistantScreen

class MainActivity : ComponentActivity() {

    private lateinit var controller: JarvisController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        controller = JarvisController(this)

        setContent {
            val settings by controller.prefs.state.collectAsState()
            JarvisTheme(mode = settings.themeMode) {
                JarvisRoot(controller = controller)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::controller.isInitialized) controller.refreshBattery()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::controller.isInitialized) controller.destroy()
    }
}

@Composable
private fun JarvisRoot(controller: JarvisController) {
    val settings by controller.prefs.state.collectAsState()
    val uiState by controller.uiState.collectAsState()
    val conversations by controller.store.conversations.collectAsState()
    val activeConversationId by controller.store.activeConversationId.collectAsState()
    val memories by controller.store.memories.collectAsState()

    var route by remember { mutableStateOf(AppRoute.HOME) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingMicAction?.invoke()
        }
        pendingMicAction = null
    }

    fun withMicPermission(context: android.content.Context, action: () -> Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            action()
        } else {
            pendingMicAction = action
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val ctx = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        if (settings.wakeWordEnabled &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            controller.toggleWakeWord(true)
        }
    }

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        when (route) {
            AppRoute.HOME -> HomeScreen(
                uiState = uiState,
                settings = settings,
                onMicClick = {
                    val active = uiState.isLiveSessionActive ||
                        uiState.orbState == OrbState.LISTENING ||
                        uiState.orbState == OrbState.SPEAKING
                    if (active) {
                        controller.stopLiveSession()
                    } else {
                        withMicPermission(ctx) { controller.startVoiceAssistant(useLiveIfAvailable = true) }
                    }
                },
                onNavigate = { route = it }
            )

            AppRoute.CHAT -> ChatScreen(
                conversations = conversations,
                activeConversationId = activeConversationId,
                settings = settings,
                isBusy = uiState.isChatBusy,
                onSend = { text, img -> controller.sendChatMessage(text, img) },
                onNewChat = { controller.store.createConversation() },
                onSelectConversation = { controller.store.selectConversation(it) },
                onDeleteConversation = { controller.store.deleteConversation(it) },
                onRegenerate = { controller.regenerateLastReply() },
                onSpeakText = { text ->
                    controller.tts.speak(
                        text,
                        settings.language,
                        settings.speechSpeed,
                        settings.speechPitch,
                        settings.preferFemaleVoice
                    )
                },
                onOpenVoice = { route = AppRoute.VOICE }
            )

            AppRoute.VOICE -> VoiceAssistantScreen(
                uiState = uiState,
                settings = settings,
                onStartLive = { withMicPermission(ctx) { controller.startVoiceAssistant(useLiveIfAvailable = true) } },
                onStartSttTts = { withMicPermission(ctx) { controller.startVoiceAssistant(useLiveIfAvailable = false) } },
                onInterrupt = { controller.interruptSpeech() },
                onStop = { controller.stopLiveSession() },
                onLanguageChange = { controller.prefs.setLanguage(it) },
                onSwitchToChat = { route = AppRoute.CHAT }
            )

            AppRoute.IMAGE -> ImageGeneratorScreen(
                apiClient = controller.apiClient,
                apiKey = controller.prefs.getApiKey(),
                settings = settings
            )

            AppRoute.VIDEO -> VideoGeneratorScreen(
                apiClient = controller.apiClient,
                apiKey = controller.prefs.getApiKey(),
                settings = settings
            )

            AppRoute.CODE -> CodingAssistantScreen(
                apiClient = controller.apiClient,
                apiKey = controller.prefs.getApiKey(),
                settings = settings
            )

            AppRoute.SETTINGS -> SettingsScreen(
                settings = settings,
                prefs = controller.prefs,
                apiClient = controller.apiClient,
                memories = memories,
                wakeStatus = uiState.wakeStatus,
                onToggleWakeWord = { enable ->
                    if (enable) withMicPermission(ctx) { controller.toggleWakeWord(true) }
                    else controller.toggleWakeWord(false)
                },
                onAddMemory = { controller.store.addMemory(it) },
                onDeleteMemory = { controller.store.deleteMemory(it) },
                onClearMemories = { controller.store.clearMemories() },
                onClearChats = { controller.store.clearAllConversations() },
                onOpenPermissions = { route = AppRoute.PERMISSIONS }
            )

            AppRoute.PERMISSIONS -> PermissionManagerScreen(onBack = { route = AppRoute.SETTINGS })
        }

        if (route != AppRoute.PERMISSIONS) {
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                JarvisBottomBar(current = route, onSelect = { route = it })
            }
        }

        uiState.pendingConfirmation?.let { pending ->
            ConfirmationDialog(
                confirmation = pending,
                onApprove = { controller.resolveConfirmation(true) },
                onCancel = { controller.resolveConfirmation(false) }
            )
        }
    }
}
