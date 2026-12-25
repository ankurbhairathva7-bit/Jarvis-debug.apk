package com.jarvis.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.tools.PendingConfirmation
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

enum class AppRoute(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    CHAT("Chat", Icons.Rounded.ChatBubbleOutline),
    VOICE("Voice", Icons.Rounded.GraphicEq),
    IMAGE("Image", Icons.Rounded.Image),
    VIDEO("Video", Icons.Rounded.Videocam),
    CODE("Code", Icons.Rounded.Code),
    SETTINGS("Settings", Icons.Rounded.Settings),
    PERMISSIONS("Permissions", Icons.Rounded.AutoAwesome)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalJarvisPalette.current
    val shape = RoundedCornerShape(20.dp)
    val base = modifier
        .clip(shape)
        .background(palette.surfaceGlass)
        .border(1.dp, palette.surfaceBorder, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(16.dp)
    Column(modifier = base, content = content)
}

@Composable
fun JarvisBottomBar(
    current: AppRoute,
    onSelect: (AppRoute) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val items = listOf(AppRoute.HOME, AppRoute.CHAT, AppRoute.VOICE, AppRoute.IMAGE, AppRoute.CODE, AppRoute.SETTINGS)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.backgroundAlt.copy(alpha = 0.94f))
                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { route ->
                val selected = current == route
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (selected) Brush.linearGradient(
                                listOf(palette.accentCyan.copy(alpha = 0.22f), palette.accentViolet.copy(alpha = 0.22f))
                            ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { onSelect(route) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = route.icon,
                        contentDescription = route.label,
                        tint = if (selected) palette.accentCyan else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = route.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) palette.accentCyan else palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmationDialog(
    confirmation: PendingConfirmation,
    onApprove: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = palette.backgroundAlt,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        title = { Text(confirmation.title, fontWeight = FontWeight.Bold) },
        text = { Text(confirmation.message) },
        confirmButton = {
            Button(
                onClick = onApprove,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentCyan, contentColor = Color(0xFF040712))
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
