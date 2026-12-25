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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.service.JarvisUiState
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.components.JarvisOrb
import com.jarvis.assistant.ui.components.VoiceWaveBars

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
    var liveMode by remember { mutableStateOf(true) }
    val active = uiState.isLiveSessionActive ||
        uiState.orbState == OrbState.LISTENING ||
        uiState.orbState == OrbState.SPEAKING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF050411),
                        0.45f to Color(0xFF140B33),
                        0.75f to Color(0xFF0A071E),
                        1.0f to Color(0xFF04030D)
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .padding(bottom = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header matching Images 2 & 3
        Text(
            text = "AI Assistant",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Always here to help you • ${settings.voice}",
            color = Color(0xFF94A3B8),
            fontSize = 11.sp
        )

        Spacer(Modifier.height(10.dp))

        // Top assistant reply preview toast card (Images 2 & 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0x331E1B4B))
                .border(1.dp, Color(0x458B5CF6), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0x338B5CF6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = uiState.lastAssistantLine.ifBlank { "Hello, I am JARVIS. Ready to help." },
                color = Color(0xFFE2E8F0),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (active) "live" else "ready",
                color = Color(0xFFA78BFA),
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        // Compact mode & language bar
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeChip("Live", liveMode) { liveMode = true }
            ModeChip("STT", !liveMode) { liveMode = false }
            Spacer(Modifier.width(6.dp))
            JarvisConstants.LANGUAGES.forEach { lang ->
                val sel = settings.language == lang.code
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (sel) Color(0x448B5CF6) else Color(0x221E293B))
                        .border(1.dp, if (sel) Color(0xFFA855F7) else Color(0x3394A3B8), RoundedCornerShape(50))
                        .clickable { onLanguageChange(lang.code) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = lang.code.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                        color = if (sel) Color(0xFFE9D5FF) else Color(0xFF94A3B8)
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Vivid pink-violet-cyan plasma Orb centerpiece (Images 2 & 3)
        JarvisOrb(
            state = uiState.orbState,
            amplitude = uiState.amplitude,
            size = 235.dp,
            plasmaViolet = true
        )

        // Subtle waveform flanking status label
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VoiceWaveBars(state = uiState.orbState, amplitude = uiState.amplitude, barCount = 8)
            Text(
                text = uiState.statusText.take(20),
                color = Color(0xFFC4B5FD),
                fontSize = 12.sp
            )
            VoiceWaveBars(state = uiState.orbState, amplitude = uiState.amplitude, barCount = 8)
        }

        Spacer(Modifier.height(14.dp))

        // Large clean spoken transcript
        Text(
            text = uiState.liveTranscript.ifBlank { "Tap the mic and speak in Hindi, Gujarati, or English" },
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 25.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp)
        )

        Spacer(Modifier.height(10.dp))

        // 3 dot indicator matching Image 3
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0x558B5CF6)))
            Box(Modifier.size(8.dp, 6.dp).clip(CircleShape).background(Color(0xFFA855F7)))
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0x558B5CF6)))
        }

        Spacer(Modifier.weight(1f))

        // Bottom control deck: Keyboard | Luminous Mic | Cancel/Interrupt
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LabeledCircleControl(
                icon = Icons.Rounded.Keyboard,
                label = "Keyboard",
                onClick = onSwitchToChat
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .shadow(22.dp, CircleShape, ambientColor = Color(0xFF8B5CF6), spotColor = Color(0xFF38BDF8))
                        .clip(CircleShape)
                        .background(Color(0xFF0B0A1F))
                        .border(
                            width = 3.dp,
                            brush = Brush.sweepGradient(
                                if (active) listOf(Color(0xFFFB7185), Color(0xFFA855F7), Color(0xFFFB7185))
                                else listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFF38BDF8))
                            ),
                            shape = CircleShape
                        )
                        .clickable {
                            if (active) onStop()
                            else if (liveMode) onStartLive()
                            else onStartSttTts()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    if (active) listOf(Color(0x66FB7185), Color(0x337C3AED))
                                    else listOf(Color(0x558B5CF6), Color(0x330F172A))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (active) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "Speak",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (active) "Tap to stop" else "Tap to speak",
                    color = Color(0xFFC4B5FD),
                    fontSize = 11.sp
                )
            }

            if (uiState.orbState == OrbState.SPEAKING) {
                LabeledCircleControl(
                    icon = Icons.Rounded.Pause,
                    label = "Pause",
                    tint = Color(0xFF7DD3FC),
                    onClick = onInterrupt
                )
            } else {
                LabeledCircleControl(
                    icon = Icons.Rounded.Close,
                    label = "Cancel",
                    onClick = onStop
                )
            }
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) Brush.horizontalGradient(listOf(Color(0xFF6366F1), Color(0xFFEC4899)))
                else Brush.horizontalGradient(listOf(Color(0x221E293B), Color(0x221E293B)))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else Color(0xFF94A3B8)
        )
    }
}

@Composable
private fun LabeledCircleControl(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color(0x281E1B4B))
                .border(1.dp, Color(0x458B5CF6), CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color(0xFF94A3B8), fontSize = 11.sp)
    }
}
