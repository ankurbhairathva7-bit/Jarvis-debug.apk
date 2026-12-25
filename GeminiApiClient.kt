package com.jarvis.assistant.ai

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jarvis.assistant.data.ChatMessage
import com.jarvis.assistant.data.JarvisConstants
import com.jarvis.assistant.live.ToolDeclarations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AiChatResult(
    val text: String,
    val toolCalls: List<Pair<String, JsonObject>> = emptyList()
)

class GeminiApiClient(private val context: Context) {

    private val gson = Gson()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun testConnection(apiKey: String, model: String = JarvisConstants.DEFAULT_CHAT_MODEL): Result<String> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) return@withContext Result.failure(IllegalArgumentException("API key is empty."))
            runCatching {
                val url = "${JarvisConstants.GEMINI_REST_BASE}/models/$model?key=$apiKey"
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${extractApiError(body)}")
                    "Connected to $model successfully."
                }
            }
        }

    suspend fun generateChatReply(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatMessage>,
        enableTools: Boolean = true
    ): Result<AiChatResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(
            IllegalStateException("Add your Gemini API key in Settings first.")
        )
        runCatching {
            val contents = JsonArray()
            for (msg in history.takeLast(24)) {
                if (msg.isError) continue
                val parts = JsonArray()
                if (!msg.imageUri.isNullOrBlank()) {
                    readUriAsBase64(Uri.parse(msg.imageUri))?.let { (mime, b64) ->
                        parts.add(JsonObject().apply {
                            add("inlineData", JsonObject().apply {
                                addProperty("mimeType", mime)
                                addProperty("data", b64)
                            })
                        })
                    }
                }
                if (msg.text.isNotBlank()) {
                    parts.add(JsonObject().apply { addProperty("text", msg.text) })
                }
                if (parts.size() > 0) {
                    contents.add(JsonObject().apply {
                        addProperty("role", if (msg.role == "model") "model" else "user")
                        add("parts", parts)
                    })
                }
            }

            val payload = JsonObject().apply {
                add("systemInstruction", JsonObject().apply {
                    add("parts", JsonArray().apply {
                        add(JsonObject().apply { addProperty("text", systemPrompt) })
                    })
                })
                add("contents", contents)
                if (enableTools) {
                    add("tools", JsonArray().apply {
                        add(JsonObject().apply {
                            add("functionDeclarations", ToolDeclarations.buildGeminiFunctionDeclarations())
                        })
                    })
                }
            }

            val url = "${JarvisConstants.GEMINI_REST_BASE}/models/$model:generateContent?key=$apiKey"
            val req = Request.Builder()
                .url(url)
                .post(gson.toJson(payload).toRequestBody(jsonMedia))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${extractApiError(body)}")
                val root = JsonParser.parseString(body).asJsonObject
                val candidate = root.getAsJsonArray("candidates")?.firstOrNull()?.asJsonObject
                    ?: throw IllegalStateException("No response candidate returned.")
                val parts = candidate.getAsJsonObject("content")?.getAsJsonArray("parts") ?: JsonArray()
                val textSb = StringBuilder()
                val calls = mutableListOf<Pair<String, JsonObject>>()
                for (el in parts) {
                    val p = el.asJsonObject
                    if (p.has("text")) textSb.append(p.get("text").asString)
                    if (p.has("functionCall")) {
                        val fc = p.getAsJsonObject("functionCall")
                        val name = fc.get("name")?.asString.orEmpty()
                        val args = fc.getAsJsonObject("args") ?: JsonObject()
                        if (name.isNotBlank()) calls += name to args
                    }
                }
                AiChatResult(textSb.toString().trim(), calls)
            }
        }
    }

    /**
     * Generates an image via Imagen 3 API or Gemini image-generation model.
     * Saves the PNG inside filesDir/generated/ and returns the File.
     */
    suspend fun generateImage(
        apiKey: String,
        model: String,
        prompt: String,
        aspectRatio: String = "1:1",
        referenceImageUri: Uri? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(
            IllegalStateException("Add your Gemini API key in Settings first.")
        )
        runCatching {
            val bytes: ByteArray = if (model.startsWith("imagen-") && referenceImageUri == null) {
                val payload = JsonObject().apply {
                    add("instances", JsonArray().apply {
                        add(JsonObject().apply { addProperty("prompt", prompt) })
                    })
                    add("parameters", JsonObject().apply {
                        addProperty("sampleCount", 1)
                        addProperty("aspectRatio", aspectRatio)
                    })
                }
                val url = "${JarvisConstants.GEMINI_REST_BASE}/models/$model:predict?key=$apiKey"
                val req = Request.Builder()
                    .url(url)
                    .post(gson.toJson(payload).toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${extractApiError(body)}")
                    val obj = JsonParser.parseString(body).asJsonObject
                    val b64 = obj.getAsJsonArray("predictions")
                        ?.firstOrNull()?.asJsonObject
                        ?.get("bytesBase64Encoded")?.asString
                        ?: throw IllegalStateException("No image returned. Check Imagen API billing/access.")
                    Base64.decode(b64, Base64.DEFAULT)
                }
            } else {
                // Gemini multimodal generation / image editing fallback
                val effectiveModel = if (model.startsWith("imagen-")) "gemini-2.0-flash-exp-image-generation" else model
                val parts = JsonArray()
                referenceImageUri?.let { uri ->
                    readUriAsBase64(uri)?.let { (mime, b64) ->
                        parts.add(JsonObject().apply {
                            add("inlineData", JsonObject().apply {
                                addProperty("mimeType", mime)
                                addProperty("data", b64)
                            })
                        })
                    }
                }
                parts.add(JsonObject().apply { addProperty("text", prompt) })

                val payload = JsonObject().apply {
                    add("contents", JsonArray().apply {
                        add(JsonObject().apply {
                            addProperty("role", "user")
                            add("parts", parts)
                        })
                    })
                    add("generationConfig", JsonObject().apply {
                        add("responseModalities", JsonArray().apply {
                            add("TEXT")
                            add("IMAGE")
                        })
                    })
                }
                val url = "${JarvisConstants.GEMINI_REST_BASE}/models/$effectiveModel:generateContent?key=$apiKey"
                val req = Request.Builder()
                    .url(url)
                    .post(gson.toJson(payload).toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${extractApiError(body)}")
                    val root = JsonParser.parseString(body).asJsonObject
                    val cParts = root.getAsJsonArray("candidates")
                        ?.firstOrNull()?.asJsonObject
                        ?.getAsJsonObject("content")?.getAsJsonArray("parts")
                        ?: throw IllegalStateException("No image data returned.")
                    val imgB64 = cParts.firstOrNull {
                        it.asJsonObject.has("inlineData")
                    }?.asJsonObject?.getAsJsonObject("inlineData")?.get("data")?.asString
                        ?: throw IllegalStateException("Model did not return an image. Check model access.")
                    Base64.decode(imgB64, Base64.DEFAULT)
                }
            }

            val dir = File(context.filesDir, "generated").apply { mkdirs() }
            val file = File(dir, "jarvis_img_${UUID.randomUUID().toString().take(8)}.png")
            file.writeBytes(bytes)
            file
        }
    }

    /**
     * Generates a video via Veo API (predictLongRunning + polling).
     * Requires a Gemini API key with Veo billing/access enabled.
     */
    suspend fun generateVideo(
        apiKey: String,
        model: String,
        prompt: String,
        aspectRatio: String = "16:9",
        onProgress: (String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(
            IllegalStateException("Add your Gemini API key in Settings first.")
        )
        runCatching {
            onProgress("Submitting video job to $model...")
            val payload = JsonObject().apply {
                add("instances", JsonArray().apply {
                    add(JsonObject().apply { addProperty("prompt", prompt) })
                })
                add("parameters", JsonObject().apply {
                    addProperty("aspectRatio", aspectRatio)
                })
            }
            val startUrl = "${JarvisConstants.GEMINI_REST_BASE}/models/$model:predictLongRunning?key=$apiKey"
            val startReq = Request.Builder()
                .url(startUrl)
                .post(gson.toJson(payload).toRequestBody(jsonMedia))
                .build()

            val opName = client.newCall(startReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException(
                    "Video API HTTP ${resp.code}: ${extractApiError(body)} (Veo requires a paid/enabled API tier.)"
                )
                JsonParser.parseString(body).asJsonObject.get("name")?.asString
                    ?: throw IllegalStateException("No operation name returned by video API.")
            }

            var attempts = 0
            while (attempts < 40) {
                attempts++
                delay(5000)
                onProgress("Rendering video... (check $attempts)")
                val pollUrl = "${JarvisConstants.GEMINI_REST_BASE}/$opName?key=$apiKey"
                val pollReq = Request.Builder().url(pollUrl).get().build()
                val doneObj = client.newCall(pollReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("Poll HTTP ${resp.code}: ${extractApiError(body)}")
                    JsonParser.parseString(body).asJsonObject
                }
                if (doneObj.get("done")?.asBoolean == true) {
                    if (doneObj.has("error")) {
                        throw IllegalStateException(doneObj.get("error").toString())
                    }
                    val videoUri = doneObj
                        .getAsJsonObject("response")
                        ?.getAsJsonObject("generateVideoResponse")
                        ?.getAsJsonArray("generatedSamples")
                        ?.firstOrNull()?.asJsonObject
                        ?.getAsJsonObject("video")
                        ?.get("uri")?.asString
                        ?: throw IllegalStateException("Video finished without download URI.")

                    onProgress("Downloading video...")
                    val dlUrl = if (videoUri.contains("?")) "$videoUri&key=$apiKey" else "$videoUri?key=$apiKey"
                    val dlReq = Request.Builder().url(dlUrl).get().build()
                    val dir = File(context.filesDir, "generated").apply { mkdirs() }
                    val outFile = File(dir, "jarvis_vid_${UUID.randomUUID().toString().take(8)}.mp4")
                    client.newCall(dlReq).execute().use { dlResp ->
                        if (!dlResp.isSuccessful) throw IllegalStateException("Video download HTTP ${dlResp.code}")
                        val stream = dlResp.body?.byteStream() ?: throw IllegalStateException("Empty video stream")
                        outFile.outputStream().use { stream.copyTo(it) }
                    }
                    return@runCatching outFile
                }
            }
            throw IllegalStateException("Video generation timed out. Check API quota.")
        }
    }

    private fun readUriAsBase64(uri: Uri): Pair<String, String>? = runCatching {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        mime to Base64.encodeToString(bytes, Base64.NO_WRAP)
    }.getOrNull()

    private fun extractApiError(body: String): String = runCatching {
        JsonParser.parseString(body).asJsonObject
            .getAsJsonObject("error")?.get("message")?.asString
            ?: body.take(220)
    }.getOrDefault(body.take(220))
}
