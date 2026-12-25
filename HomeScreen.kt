package com.jarvis.assistant.ui.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.service.JarvisUiState
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.components.AppRoute
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.components.JarvisOrb
import com.jarvis.assistant.ui.components.VoiceWaveBars
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun HomeScreen(
    uiState: JarvisUiState,
    settings: JarvisSettingsState,
    onMicClick: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val greeting = if (settings.userName.isNotBlank()) "Hello, ${settings.userName}" else "Hello, I am JARVIS"
    val isActive = uiState.isLiveSessionActive || uiState.orbState == OrbState.LISTENING || uiState.orbState == OrbState.SPEAKING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.background, palette.backgroundAlt, palette.background)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top status header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "JARVIS AI",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp,
                    color = palette.accentCyan
                )
                Text(
                    text = if (settings.hasApiKey) "Online • ${settings.voice}" else "Setup API key in Settings",
                    fontSize = 12.sp,
                    color = if (settings.hasApiKey) palette.textSecondary else palette.danger
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.surfaceGlass)
                    .border(1.dp, palette.surfaceBorder, RoundedCornerShape(50))
                    .clickable { onNavigate(AppRoute.PERMISSIONS) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Security, null, tint = palette.accentCyan, modifier = Modifier.size(15.dp))
                    Text("Permissions", fontSize = 11.sp, color = palette.textPrimary)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Siri-inspired Orb centerpiece
        JarvisOrb(
            state = uiState.orbState,
            amplitude = uiState.amplitude,
            size = 215.dp
        )

        VoiceWaveBars(state = uiState.orbState, amplitude = uiState.amplitude)

        Spacer(Modifier.height(10.dp))

        Text(
            text = greeting,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = uiState.statusText,
            fontSize = 14.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(18.dp))

        // Central glowing mic button
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(18.dp, CircleShape, ambientColor = palette.accentCyan, spotColor = palette.accentBlue)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (isActive) listOf(palette.danger, palette.accentViolet)
                        else listOf(palette.accentCyan, palette.accentBlue, palette.accentViolet)
                    )
                )
                .clickable(onClick = onMicClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isActive) "Stop" else "Speak",
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(Modifier.height(18.dp))

        // "Ask anything..." pill shortcut to ChatGPT-style screen
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onNavigate(AppRoute.CHAT) }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ask anything in Hindi, Gujarati, or English...",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ChatBubbleOutline, null, tint = palette.accentCyan, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(14.dp))

        // Quick Action Dashboard cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("AI Chat", "History & Vision", Icons.Rounded.ChatBubbleOutline, Modifier.weight(1f)) {
                onNavigate(AppRoute.CHAT)
            }
            QuickTile("Image Studio", "Create & Edit", Icons.Rounded.Image, Modifier.weight(1f)) {
                onNavigate(AppRoute.IMAGE)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Video Studio", "Veo API", Icons.Rounded.Videocam, Modifier.weight(1f)) {
                onNavigate(AppRoute.VIDEO)
            }
            QuickTile("Code Studio", "Build & Debug", Icons.Rounded.Code, Modifier.weight(1f)) {
                onNavigate(AppRoute.CODE)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Compact battery & status bar
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, null, tint = palette.success, modifier = Modifier.size(18.dp))
                Text(
                    text = uiState.batterySummary.ifBlank { "Device status ready" },
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
            }
        }

        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    GlassCard(modifier = modifier, onClick = onClick) {
        Icon(icon, null, tint = palette.accentCyan, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(subtitle, color = palette.textSecondary, fontSize = 11.sp)
    }
}
