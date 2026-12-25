package com.jarvis.assistant.ui.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jarvis.assistant.ai.GeminiApiClient
import com.jarvis.assistant.data.JarvisSettingsState
import com.jarvis.assistant.ui.components.GlassCard
import com.jarvis.assistant.ui.theme.LocalJarvisPalette
import com.jarvis.assistant.utils.MediaStoreHelper
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ImageGeneratorScreen(
    apiClient: GeminiApiClient,
    apiKey: String,
    settings: JarvisSettingsState
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("1:1") }
    var style by remember { mutableStateOf("Photorealistic") }
    var sourceUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var generatedFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        sourceUri = uri
    }

    val styles = listOf("Photorealistic", "Wallpaper 4K", "Logo Minimal", "Cyberpunk", "3D Render", "Anime")
    val ratios = listOf("1:1", "9:16", "16:9", "4:3")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI Image Studio", color = palette.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Model: ${settings.imageModel} • Create wallpapers, logos, or edit photos",
            color = palette.accentCyan,
            fontSize = 12.sp
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Describe your image or edit...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(Modifier.height(10.dp))
            Text("Style", color = palette.textSecondary, fontSize = 12.sp)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                styles.forEach { s ->
                    FilterChip(selected = style == s, onClick = { style = s }, label = { Text(s, fontSize = 12.sp) })
                }
            }

            Spacer(Modifier.height(6.dp))
            Text("Aspect Ratio", color = palette.textSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ratios.forEach { r ->
                    FilterChip(selected = aspectRatio == r, onClick = { aspectRatio = r }, label = { Text(r, fontSize = 12.sp) })
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                    Text(if (sourceUri == null) "  Edit Photo (Optional)" else "  Change Photo")
                }
                if (sourceUri != null) {
                    IconButton(onClick = { sourceUri = null }) {
                        Icon(Icons.Rounded.Close, "Clear photo", tint = palette.textSecondary)
                    }
                }
            }

            sourceUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Source image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    val finalPrompt = "$prompt. Style: $style."
                    loading = true
                    status = "Generating image..."
                    scope.launch {
                        apiClient.generateImage(
                            apiKey = apiKey,
                            model = settings.imageModel,
                            prompt = finalPrompt,
                            aspectRatio = aspectRatio,
                            referenceImageUri = sourceUri
                        ).fold(
                            onSuccess = { file ->
                                generatedFile = file
                                status = "Image generated successfully."
                            },
                            onFailure = { err ->
                                status = err.message ?: "Generation failed."
                            }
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
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Text("  Generate Image", fontWeight = FontWeight.Bold)
                }
            }
        }

        status?.let {
            Text(it, color = palette.textSecondary, fontSize = 12.sp)
        }

        generatedFile?.let { file ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                AsyncImage(
                    model = file,
                    contentDescription = "Generated image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, palette.surfaceBorder, RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            status = MediaStoreHelper.saveImageToGallery(context, file).getOrElse { it.message ?: "Save failed" }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Text("  Save")
                    }
                    OutlinedButton(
                        onClick = { MediaStoreHelper.shareFile(context, file, "image/png") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                        Text("  Share")
                    }
                }
            }
        }

        Text(
            "Note: Image generation uses Google Imagen 3 or Gemini image-generation API via your API key. Billing/tier access may be required by Google AI.",
            color = palette.textSecondary,
            fontSize = 11.sp
        )
    }
}
