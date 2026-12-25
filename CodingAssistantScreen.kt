package com.jarvis.assistant.ui.tools

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarvis.assistant.ai.GeminiApiClient
import com.jarvis.assistant.data.ChatMessage
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.live.PromptBuilder
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import com.jarvis.assistant.utils.MediaStoreHelper
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodingAssistantScreen(
    apiClient: GeminiApiClient,
    apiKey: String,
    settings: JarvisSettingsState
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val languages = listOf("HTML/CSS/JS", "Kotlin", "Python", "Java", "JavaScript", "C++", "SQL")
    val modes = listOf("Generate", "Explain", "Debug", "Improve")

    var selectedLang by remember { mutableStateOf("HTML/CSS/JS") }
    var selectedMode by remember { mutableStateOf("Generate") }
    var prompt by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

    val extractedHtml = remember(output) {
        val m = Regex("""```(?:html|htm)?\s*([\s\S]*?)```""", RegexOption.IGNORE_CASE).find(output)
        m?.groupValues?.getOrNull(1)?.trim()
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
        Text("Coding Workspace", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Generate, explain, debug & preview code", color = palette.accentCyan, fontSize = 12.sp)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Language", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                languages.forEach { lang ->
                    FilterChip(selected = selectedLang == lang, onClick = { selectedLang = lang }, label = { Text(lang, fontSize = 12.sp) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Task", color = palette.textSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                modes.forEach { mode ->
                    FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode, fontSize = 12.sp) })
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe the feature or paste code/error...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    loading = true
                    showPreview = false
                    scope.launch {
                        val sys = PromptBuilder.buildCodingSystemPrompt(selectedLang, selectedMode)
                        val res = apiClient.generateChatReply(
                            apiKey = apiKey,
                            model = settings.chatModel,
                            systemPrompt = sys,
                            history = listOf(ChatMessage(role = "user", text = prompt)),
                            enableTools = false
                        )
                        output = res.fold(
                            onSuccess = { it.text },
                            onFailure = { "Error: ${it.message}" }
                        )
                        loading = false
                    }
                },
                enabled = !loading && prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentCyan, contentColor = Color(0xFF040712))
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFF040712))
                } else {
                    Icon(Icons.Rounded.Code, null, modifier = Modifier.size(18.dp))
                    Text("  Run Coding Assistant", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (output.isNotBlank()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { clipboard.setText(AnnotatedString(output)) }) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                        Text("  Copy")
                    }
                    OutlinedButton(onClick = { MediaStoreHelper.shareText(context, output) }) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(15.dp))
                        Text("  Share")
                    }
                    if (!extractedHtml.isNullOrBlank()) {
                        Button(onClick = { showPreview = !showPreview }) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(15.dp))
                            Text(if (showPreview) "  Hide" else "  Preview")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (showPreview && !extractedHtml.isNullOrBlank()) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                this.getSettings().apply {
                                    javaScriptEnabled = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                }
                                loadDataWithBaseURL(null, extractedHtml, "text/html", "UTF-8", null)
                            }
                        },
                        update = { view ->
                            view.loadDataWithBaseURL(null, extractedHtml, "text/html", "UTF-8", null)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF020617))
                        .padding(12.dp)
                ) {
                    Text(
                        text = output,
                        color = Color(0xFFE2E8F0),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
