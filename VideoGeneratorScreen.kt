package com.jarvis.assistant.ui.tools

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarvis.assistant.ai.GeminiApiClient
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import com.jarvis.assistant.utils.MediaStoreHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun VideoGeneratorScreen(
    apiClient: GeminiApiClient,
    apiKey: String,
    settings: JarvisSettingsState
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("16:9") }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready to submit to ${settings.videoModel}.") }
    var videoFile by remember { mutableStateOf<File?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI Video Studio", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("Model: ${settings.videoModel} (Veo API)", color = palette.accentCyan, fontSize = 12.sp)

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe the video scene...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("16:9", "9:16").forEach { r ->
                    FilterChip(selected = aspectRatio == r, onClick = { aspectRatio = r }, label = { Text(r) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    loading = true
                    videoFile = null
                    scope.launch {
                        apiClient.generateVideo(
                            apiKey = apiKey,
                            model = settings.videoModel,
                            prompt = prompt,
                            aspectRatio = aspectRatio,
                            onProgress = { msg -> status = msg }
                        ).fold(
                            onSuccess = { f ->
                                videoFile = f
                                status = "Video ready!"
                            },
                            onFailure = { err ->
                                status = err.message ?: "Video generation failed."
                            }
                        )
                        loading = false
                    }
                },
                enabled = !loading && prompt.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accentViolet, contentColor = Color.White)
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(18.dp))
                    Text("  Generate Video", fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(status, color = palette.textSecondary, fontSize = 12.sp)
        }

        videoFile?.let { file ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                            setVideoURI(Uri.fromFile(file))
                            setOnPreparedListener { it.isLooping = true; start() }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            status = MediaStoreHelper.saveVideoToGallery(context, file).getOrElse { it.message ?: "Save failed" }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Text("  Save")
                    }
                    OutlinedButton(
                        onClick = { MediaStoreHelper.shareFile(context, file, "video/mp4") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                        Text("  Share")
                    }
                }
            }
        }

        Text(
            "API Requirement: Video generation uses Google Veo (`predictLongRunning`). Your Gemini API key must have Veo access & billing enabled; otherwise the API error message will be shown honestly above.",
            color = palette.textSecondary,
            fontSize = 11.sp
        )
    }
}
