package com.jarvis.assistant.ui.voice

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.service.JarvisUiState
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.components.JarvisOrb
import com.jarvis.assistant.ui.components.VoiceWaveBars
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun VoiceAssistantScreen(
    uiState: JarvisUiState,
    settings: JarvisSettingsState,
    onStartLive: () -> Unit,
    onStartSttTts: () -> Unit,
    onInterrupt: () -> Unit,
    onStop: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onSwitchToChat: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    var liveMode by remember { mutableStateOf(true) }
    val active = uiState.isLiveSessionActive || uiState.orbState == OrbState.LISTENING || uiState.orbState == OrbState.SPEAKING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.background, palette.backgroundAlt, palette.background)
                )
            )
            .padding(horizontal = 20.dp, vertical = 20.dp)
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Voice Assistant", color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "${settings.voice} • Speed ${"%.1f".format(settings.speechSpeed)}x",
            color = palette.accentCyan,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(10.dp))

        // Mode switcher: Real-time Gemini Live vs STT + TTS
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = liveMode,
                onClick = { liveMode = true },
                label = { Text("Gemini Live", fontSize = 12.sp) }
            )
            FilterChip(
                selected = !liveMode,
                onClick = { liveMode = false },
                label = { Text("STT + TTS", fontSize = 12.sp) }
            )
        }

        // Language quick selector
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            JarvisConstants.LANGUAGES.forEach { lang ->
                val sel = settings.language == lang.code
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) palette.accentCyan.copy(alpha = 0.22f) else palette.surfaceGlass)
                        .border(1.dp, if (sel) palette.accentCyan else palette.surfaceBorder, RoundedCornerShape(50))
                        .clickable { onLanguageChange(lang.code) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = lang.code.uppercase(),
                        fontSize = 11.sp,
                        color = if (sel) palette.accentCyan else palette.textSecondary
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        JarvisOrb(state = uiState.orbState, amplitude = uiState.amplitude, size = 240.dp)
        VoiceWaveBars(state = uiState.orbState, amplitude = uiState.amplitude)

        Spacer(Modifier.height(14.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = uiState.statusText,
                color = palette.accentCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = uiState.liveTranscript.ifBlank { uiState.lastAssistantLine },
                color = palette.textPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.weight(1f))

        // Controls row: Keyboard | Mic/Stop | Interrupt/Cancel
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleControl(Icons.Rounded.Keyboard, "Keyboard", palette.surfaceGlass, palette.textPrimary, onSwitchToChat)

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (active) listOf(palette.danger, palette.accentViolet)
                            else listOf(palette.accentCyan, palette.accentBlue, palette.accentViolet)
                        )
                    )
                    .clickable {
                        if (active) onStop()
                        else if (liveMode) onStartLive()
                        else onStartSttTts()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (active) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Speak",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            if (uiState.orbState == OrbState.SPEAKING) {
                CircleControl(Icons.Rounded.Pause, "Interrupt", palette.accentViolet.copy(alpha = 0.25f), palette.accentCyan, onInterrupt)
            } else {
                CircleControl(Icons.Rounded.Close, "Stop", palette.surfaceGlass, palette.textPrimary, onStop)
            }
        }
    }
}

@Composable
private fun CircleControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    bg: Color,
    tint: Color,
    onClick: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, palette.surfaceBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = tint, modifier = Modifier.size(24.dp))
    }
}
