package com.jarvis.assistant.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.ai.GeminiApiClient
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.data.JarvisPreferences
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.data.JarvisThemeMode
import com.jarvis.assistant.data.MemoryItem
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: JarvisSettingsState,
    prefs: JarvisPreferences,
    apiClient: GeminiApiClient,
    memories: List<MemoryItem>,
    wakeStatus: String,
    onToggleWakeWord: (Boolean) -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearMemories: () -> Unit,
    onClearChats: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val scope = rememberCoroutineScope()

    var apiKeyInput by remember { mutableStateOf("") }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var userNameInput by remember(settings.userName) { mutableStateOf(settings.userName) }
    var newMemory by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        // API Configuration (encrypted storage)
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("API Configuration (Encrypted)", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Text("Current Gemini key: ${settings.maskedApiKey}", color = palette.textSecondary, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("Enter Gemini API Key") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    prefs.setApiKey(apiKeyInput)
                    apiKeyInput = ""
                    testStatus = "Key saved securely with AES-256 encryption."
                }, enabled = apiKeyInput.isNotBlank()) {
                    Text("Save Key")
                }
                OutlinedButton(onClick = {
                    testStatus = "Testing connection..."
                    scope.launch {
                        testStatus = apiClient.testConnection(prefs.getApiKey(), settings.chatModel)
                            .getOrElse { "Failed: ${it.message}" }
                    }
                }) {
                    Text("Test")
                }
            }
            testStatus?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, color = palette.textSecondary, fontSize = 12.sp)
            }
        }

        // Profile & Personality
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Profile & AI Personality", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = userNameInput,
                    onValueChange = { userNameInput = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { prefs.setUserName(userNameInput) }) { Text("Save") }
            }
            Spacer(Modifier.height(8.dp))
            Text("Personality", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisConstants.PERSONALITIES.forEach { p ->
                    FilterChip(
                        selected = settings.personality == p.id,
                        onClick = { prefs.setPersonality(p.id) },
                        label = { Text(p.label, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Language", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisConstants.LANGUAGES.forEach { lang ->
                    FilterChip(
                        selected = settings.language == lang.code,
                        onClick = { prefs.setLanguage(lang.code) },
                        label = { Text(lang.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        // Voice & Wake Word
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Voice & Speech", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Live Voice (8 preserved voices)", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisConstants.VOICES.forEach { v ->
                    FilterChip(
                        selected = settings.voice == v.name,
                        onClick = { prefs.setVoice(v.name) },
                        label = { Text("${v.name}${if (v.isFemale) " ♀" else " ♂"}", fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Speech Speed: ${"%.1f".format(settings.speechSpeed)}x", color = palette.textSecondary, fontSize = 12.sp)
            Slider(value = settings.speechSpeed, onValueChange = { prefs.setSpeechSpeed(it) }, valueRange = 0.6f..1.6f)
            Text("Speech Pitch: ${"%.1f".format(settings.speechPitch)}x", color = palette.textSecondary, fontSize = 12.sp)
            Slider(value = settings.speechPitch, onValueChange = { prefs.setSpeechPitch(it) }, valueRange = 0.6f..1.4f)

            SettingSwitch("Prefer Female Voice (TTS)", settings.preferFemaleVoice) { prefs.setPreferFemaleVoice(it) }
            SettingSwitch("Wake Word (\"Hey JARVIS\")", settings.wakeWordEnabled, onToggleWakeWord)
            Text("Wake status: $wakeStatus", color = palette.textSecondary, fontSize = 11.sp)
            SettingSwitch("Continuous Conversation Mode", settings.continuousMode) { prefs.setContinuousMode(it) }
        }

        // Models
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("AI Models", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Chat Model", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisConstants.CHAT_MODELS.forEach { m ->
                    FilterChip(selected = settings.chatModel == m, onClick = { prefs.setChatModel(m) }, label = { Text(m, fontSize = 11.sp) })
                }
            }
            Text("Image Model", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisConstants.IMAGE_MODELS.forEach { m ->
                    FilterChip(selected = settings.imageModel == m, onClick = { prefs.setImageModel(m) }, label = { Text(m, fontSize = 11.sp) })
                }
            }
        }

        // Long-term Memory
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Long-Term Memory (User Consent)", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            SettingSwitch("Enable Memory", settings.memoryEnabled) { prefs.setMemoryEnabled(it) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newMemory,
                    onValueChange = { newMemory = it },
                    label = { Text("Add fact/preference") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onAddMemory(newMemory); newMemory = "" }, enabled = newMemory.isNotBlank()) {
                    Text("Add")
                }
            }
            Spacer(Modifier.height(6.dp))
            memories.forEach { mem ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("• ${mem.content}", color = palette.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onDeleteMemory(mem.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Delete memory", tint = palette.textSecondary)
                    }
                }
            }
            if (memories.isNotEmpty()) {
                OutlinedButton(onClick = onClearMemories) { Text("Clear All Memories") }
            }
        }

        // Theme
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Theme", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JarvisThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { prefs.setThemeMode(mode) },
                        label = { Text(mode.label, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Permissions & Privacy
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Permissions & Privacy", color = palette.accentCyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenPermissions, modifier = Modifier.weight(1f)) {
                    Text("Permission Manager")
                }
                OutlinedButton(onClick = onClearChats, modifier = Modifier.weight(1f)) {
                    Text("Clear Chats")
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalJarvisPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
