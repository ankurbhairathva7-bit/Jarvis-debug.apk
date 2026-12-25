package com.jarvis.assistant.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jarvis.assistant.service.JarvisAccessibilityService
import com.jarvis.assistant.service.JarvisNotificationListener
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette

@Composable
fun PermissionManagerScreen(onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    var refreshTick by remember { mutableStateOf(0) }

    val accessibilityConnected by JarvisAccessibilityService.connected.collectAsState()
    val notifListenerConnected by JarvisNotificationListener.isConnected.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    fun granted(permission: String): Boolean {
        refreshTick // depend on tick
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun openAppSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
            }
            Text("Permission Manager", color = palette.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            "Each permission is requested individually only when needed. JARVIS never bypasses Android security.",
            color = palette.textSecondary,
            fontSize = 12.sp
        )

        PermRow(
            title = "Microphone",
            reason = "Needed for voice commands, live Gemini conversation, and wake word.",
            isGranted = granted(Manifest.permission.RECORD_AUDIO),
            onEnable = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
            onManage = { openAppSettings() }
        )
        PermRow(
            title = "Camera",
            reason = "Optional: take photos directly for vision chat or image editing.",
            isGranted = granted(Manifest.permission.CAMERA),
            onEnable = { launcher.launch(Manifest.permission.CAMERA) },
            onManage = { openAppSettings() }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermRow(
                title = "Notifications",
                reason = "Needed to show JARVIS foreground voice service & reminders.",
                isGranted = granted(Manifest.permission.POST_NOTIFICATIONS),
                onEnable = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                onManage = { openAppSettings() }
            )
        }
        PermRow(
            title = "Contacts",
            reason = "Look up contact names before confirming calls or preparing drafts.",
            isGranted = granted(Manifest.permission.READ_CONTACTS),
            onEnable = { launcher.launch(Manifest.permission.READ_CONTACTS) },
            onManage = { openAppSettings() }
        )
        PermRow(
            title = "Phone Calls",
            reason = "Optional: place calls only after you tap Confirm on screen.",
            isGranted = granted(Manifest.permission.CALL_PHONE),
            onEnable = { launcher.launch(Manifest.permission.CALL_PHONE) },
            onManage = { openAppSettings() }
        )
        val mediaPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        PermRow(
            title = "Files & Media",
            reason = "Attach photos to AI chat or edit images from your gallery.",
            isGranted = granted(mediaPerm),
            onEnable = { launcher.launch(mediaPerm) },
            onManage = { openAppSettings() }
        )
        PermRow(
            title = "Location (Approximate)",
            reason = "Optional: help Maps or weather queries when you ask.",
            isGranted = granted(Manifest.permission.ACCESS_COARSE_LOCATION),
            onEnable = { launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onManage = { openAppSettings() }
        )
        PermRow(
            title = "Accessibility Service (Phone Control)",
            reason = "Explicit opt-in: lets JARVIS read visible screen labels and tap/scroll/type. Banking & payment apps are blocked.",
            isGranted = accessibilityConnected,
            onEnable = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            onManage = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        )
        PermRow(
            title = "Notification Access Listener",
            reason = "Explicit opt-in: lets JARVIS read recent non-financial notifications when you ask.",
            isGranted = notifListenerConnected,
            onEnable = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            onManage = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        )
    }
}

@Composable
private fun PermRow(
    title: String,
    reason: String,
    isGranted: Boolean,
    onEnable: () -> Unit,
    onManage: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                text = if (isGranted) "Allowed" else "Off",
                color = if (isGranted) palette.success else palette.danger,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(reason, color = palette.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
        Spacer(Modifier.height(8.dp))
        if (isGranted) {
            OutlinedButton(onClick = onManage) { Text("Manage") }
        } else {
            Button(onClick = onEnable) { Text("Enable") }
        }
    }
}
