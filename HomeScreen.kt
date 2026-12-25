package com.jarvis.assistant.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.service.JarvisUiState
import com.jarvis.assistant.service.OrbState
import com.jarvis.assistant.ui.components.AppRoute
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.components.JarvisOrb
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun HomeScreen(
    uiState: JarvisUiState,
    settings: JarvisSettingsState,
    onMicClick: () -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val helloName = if (settings.userName.isNotBlank()) "Hello ${settings.userName}" else "Hello, I am JARVIS"
    val isActive = uiState.isLiveSessionActive ||
        uiState.orbState == OrbState.LISTENING ||
        uiState.orbState == OrbState.SPEAKING

    var selectedTab by remember { mutableStateOf("All") }
    val tabs = listOf("All", "Chat", "Voice", "Create", "Code")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF000000),
                        0.38f to Color(0xFF020714),
                        0.68f to Color(0xFF061A3D),
                        1.0f to Color(0xFF0F2D63)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal futuristic top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (settings.hasApiKey) Color(0xFF34D399) else palette.danger)
                    )
                    Text(
                        text = "JARVIS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.5.sp,
                        color = Color(0xFF93C5FD)
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x281E3A8A))
                        .border(1.dp, Color(0x4560A5FA), RoundedCornerShape(50))
                        .clickable { onNavigate(AppRoute.PERMISSIONS) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Security, null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(14.dp))
                    Text("Permissions", fontSize = 11.sp, color = Color(0xFFE2E8F0))
                }
            }

            Spacer(Modifier.height(14.dp))

            // Siri-style floating glowing orb (Image 1 hero)
            JarvisOrb(
                state = uiState.orbState,
                amplitude = uiState.amplitude,
                size = 210.dp,
                plasmaViolet = false
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = helloName,
                fontSize = 14.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "How can I help\nyou today?",
                fontSize = 29.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (settings.hasApiKey) "${uiState.statusText} • ${settings.chatModel}"
                else "Add your Gemini API key in Settings",
                fontSize = 12.sp,
                color = if (settings.hasApiKey) Color(0xFF93C5FD) else palette.danger,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(22.dp))

            // Frosted luminous blue "Ask anything..." pill (Image 1 bottom bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(20.dp, RoundedCornerShape(32.dp), ambientColor = Color(0xFF3B82F6), spotColor = Color(0xFF60A5FA))
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0x554E7CC9), Color(0x777AA6F5), Color(0x555E8EE8))
                        )
                    )
                    .border(
                        1.2.dp,
                        Brush.horizontalGradient(listOf(Color(0x99BFDBFE), Color(0x5560A5FA), Color(0x99E0F2FE))),
                        RoundedCornerShape(32.dp)
                    )
                    .clickable { onNavigate(AppRoute.CHAT) }
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ask anything...",
                    color = Color(0xFFEFF6FF),
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) Brush.linearGradient(listOf(palette.danger, Color(0xFF8B5CF6)))
                            else Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x3338BDF8)))
                        )
                        .clickable(onClick = onMicClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                        contentDescription = if (isActive) "Stop" else "Speak",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            // Dashboard category pills (Image 4 style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEach { tab ->
                    val selected = selectedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(Color(0xFF6366F1), Color(0xFF06B6D4)))
                                else Brush.horizontalGradient(listOf(Color(0x281E293B), Color(0x281E293B)))
                            )
                            .border(
                                1.dp,
                                if (selected) Color.Transparent else Color(0x3894A3B8),
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                selectedTab = tab
                                when (tab) {
                                    "Chat" -> onNavigate(AppRoute.CHAT)
                                    "Voice" -> onNavigate(AppRoute.VOICE)
                                    "Create" -> onNavigate(AppRoute.IMAGE)
                                    "Code" -> onNavigate(AppRoute.CODE)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tab,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) Color.White else Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Wide Hero Card: Image Generation (Image 4 bento layout)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0x441E3A8A), Color(0x333B0764), Color(0x440F172A))
                        )
                    )
                    .border(1.dp, Color(0x4560A5FA), RoundedCornerShape(22.dp))
                    .clickable { onNavigate(AppRoute.IMAGE) }
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF7DD3FC), modifier = Modifier.size(16.dp))
                            Text(
                                "Image Generation",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create HD wallpapers, logos & edit photos from any prompt.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x3000E5FF))
                            .border(1.dp, Color(0x557DD3FC), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Image, null, tint = Color(0xFFE0F2FE), modifier = Modifier.size(28.dp))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Side-by-side Bento Tiles (Image 4 style)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoFeatureCard(
                    title = "Voice Assistant",
                    subtitle = "Live natural speech",
                    icon = Icons.Rounded.Mic,
                    accent = Color(0xFFEC4899),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(AppRoute.VOICE) }

                BentoFeatureCard(
                    title = "Code Studio",
                    subtitle = "Generate & preview",
                    icon = Icons.Rounded.Code,
                    accent = Color(0xFF38BDF8),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(AppRoute.CODE) }
            }

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoFeatureCard(
                    title = "AI Chat",
                    subtitle = "History & vision",
                    icon = Icons.Rounded.ChatBubbleOutline,
                    accent = Color(0xFF8B5CF6),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(AppRoute.CHAT) }

                BentoFeatureCard(
                    title = "Video Studio",
                    subtitle = "Veo clip maker",
                    icon = Icons.Rounded.Videocam,
                    accent = Color(0xFF22D3EE),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(AppRoute.VIDEO) }
            }

            Spacer(Modifier.height(12.dp))

            // Compact device battery bar
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(0xFF34D399), modifier = Modifier.size(18.dp))
                        Text(
                            text = uiState.batterySummary.ifBlank { "Device ready" },
                            fontSize = 12.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Icon(
                        Icons.Rounded.ChevronRight,
                        null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(94.dp))
        }
    }
}

@Composable
private fun BentoFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(accent.copy(alpha = 0.22f), Color(0x330F172A))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(subtitle, color = Color(0xFFCBD5E1), fontSize = 11.sp)
    }
}
