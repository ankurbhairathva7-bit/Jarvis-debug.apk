package com.jarvis.assistant.ui.chat

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jarvis.assistant.data.ChatMessage
import com.jarvis.assistant.data.Conversation
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import com.jarvis.assistant.utils.MediaStoreHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversations: List<Conversation>,
    activeConversationId: String,
    settings: JarvisSettingsState,
    isBusy: Boolean,
    onSend: (String, String?) -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onRegenerate: () -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenVoice: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val active = conversations.firstOrNull { it.id == activeConversationId }
    val messages = active?.messages.orEmpty()
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showHistory by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> attachedImageUri = uri }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(bottom = 82.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.backgroundAlt.copy(alpha = 0.85f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { showHistory = true }) {
                Icon(Icons.Rounded.History, "History", tint = palette.textPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = active?.title?.take(26) ?: "JARVIS Chat",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = "${settings.chatModel} • ${settings.language.uppercase()}",
                    color = palette.accentCyan,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onNewChat) {
                Icon(Icons.Rounded.AddComment, "New Chat", tint = palette.accentCyan)
            }
        }

        // Messages
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "JARVIS AI Chat",
                        color = palette.accentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Ask anything in Hindi, Gujarati, or English. Attach an image to analyze, or ask me to open apps, check battery, set alarms, or prepare WhatsApp/SMS drafts.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(Modifier.height(6.dp)) }
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        isLastModel = msg.role == "model" && msg.id == messages.lastOrNull()?.id,
                        onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                        onShare = { MediaStoreHelper.shareText(context, msg.text) },
                        onSpeak = { onSpeakText(msg.text) },
                        onRegenerate = onRegenerate
                    )
                }
                if (isBusy) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = palette.accentCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("JARVIS is thinking...", color = palette.textSecondary, fontSize = 12.sp)
                        }
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }

        // Attached image preview
        attachedImageUri?.let { uri ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Attachment",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, palette.accentCyan, RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(8.dp))
                Text("Image attached", color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                IconButton(onClick = { attachedImageUri = null }) {
                    Icon(Icons.Rounded.Close, "Remove", tint = palette.textSecondary)
                }
            }
        }

        // Bottom input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(palette.backgroundAlt)
                .border(1.dp, palette.surfaceBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Rounded.Image, "Attach image", tint = palette.textSecondary)
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message JARVIS...", color = palette.textSecondary, fontSize = 14.sp) },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                )
            )
            IconButton(onClick = onOpenVoice) {
                Icon(Icons.Rounded.Mic, "Voice", tint = palette.accentCyan)
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(palette.accentCyan, palette.accentBlue))
                    )
                    .clickable(enabled = !isBusy && (input.isNotBlank() || attachedImageUri != null)) {
                        val txt = input
                        val img = attachedImageUri?.toString()
                        input = ""
                        attachedImageUri = null
                        onSend(txt, img)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Send, "Send", tint = Color(0xFF040712), modifier = Modifier.size(19.dp))
            }
        }
    }

    if (showHistory) {
        ModalBottomSheet(
            onDismissRequest = { showHistory = false },
            containerColor = palette.backgroundAlt
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text("Chat History", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(10.dp))
                conversations.forEach { conv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (conv.id == activeConversationId) palette.surfaceGlass else Color.Transparent)
                            .clickable {
                                onSelectConversation(conv.id)
                                showHistory = false
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.title, color = palette.textPrimary, fontSize = 14.sp, maxLines = 1)
                            Text("${conv.messages.size} messages", color = palette.textSecondary, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onDeleteConversation(conv.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    isLastModel: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSpeak: () -> Unit,
    onRegenerate: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    val isUser = message.role == "user"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .background(
                    when {
                        message.isError -> palette.danger.copy(alpha = 0.2f)
                        isUser -> palette.accentBlue.copy(alpha = 0.32f)
                        else -> palette.surfaceGlass
                    }
                )
                .border(
                    1.dp,
                    if (message.isError) palette.danger.copy(alpha = 0.5f) else palette.surfaceBorder,
                    RoundedCornerShape(
                        topStart = 18.dp, topEnd = 18.dp,
                        bottomStart = if (isUser) 18.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 18.dp
                    )
                )
                .padding(12.dp)
        ) {
            if (!message.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(message.imageUri),
                    contentDescription = "Uploaded image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.height(6.dp))
            }

            if (message.text.contains("```")) {
                FormattedCodeAwareText(message.text, palette.textPrimary, palette.accentCyan)
            } else {
                Text(
                    text = message.text,
                    color = if (message.isError) palette.danger else palette.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }

            if (!isUser && !message.isError) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SmallAction(Icons.Rounded.ContentCopy, "Copy", onCopy)
                    SmallAction(Icons.Rounded.VolumeUp, "Speak", onSpeak)
                    SmallAction(Icons.Rounded.Share, "Share", onShare)
                    if (isLastModel) SmallAction(Icons.Rounded.Refresh, "Retry", onRegenerate)
                }
            }
        }
    }
}

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    val palette = LocalJarvisPalette.current
    Icon(
        imageVector = icon,
        contentDescription = desc,
        tint = palette.textSecondary,
        modifier = Modifier
            .size(16.dp)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun FormattedCodeAwareText(raw: String, textColor: Color, accent: Color) {
    val segments = raw.split("```")
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEachIndexed { idx, seg ->
            if (seg.isBlank()) return@forEachIndexed
            if (idx % 2 == 1) {
                val lines = seg.lines()
                val code = if (lines.firstOrNull()?.matches(Regex("""^[a-zA-Z0-9_+#-]{1,18}$""")) == true) {
                    lines.drop(1).joinToString("\n")
                } else seg
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF020617))
                        .padding(10.dp)
                ) {
                    Text(
                        text = code.trim(),
                        color = accent,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            } else {
                Text(text = seg.trim(), color = textColor, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}
