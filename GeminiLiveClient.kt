package com.jarvis.assistant.live

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.jarvis.assistant.data.JarvisConstants
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

data class ToolCallRequest(
    val id: String,
    val name: String,
    val args: JsonObject
)

/**
 * Real-time Gemini Live bidirectional WebSocket client (preserved & upgraded from Jarvis v1.0).
 */
class GeminiLiveClient(
    private val apiKey: String,
    private val model: String,
    private val voiceName: String,
    private val systemPrompt: String,
    private val listener: Listener
) {
    interface Listener {
        fun onOpen()
        fun onAudioPcm(pcm: ByteArray)
        fun onText(text: String)
        fun onToolCall(calls: List<ToolCallRequest>)
        fun onTurnComplete()
        fun onError(message: String)
        fun onClosed()
    }

    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()
    private var socket: WebSocket? = null

    fun connect() {
        val url = "${JarvisConstants.GEMINI_LIVE_WS_BASE}?key=$apiKey"
        val req = Request.Builder().url(url).build()
        socket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(buildSetupJson())
                listener.onOpen()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                listener.onError(t.message ?: "WebSocket connection failed (${response?.code ?: "network"})")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                listener.onClosed()
            }
        })
    }

    fun sendAudioPcm(pcm: ByteArray) {
        val b64 = Base64.encodeToString(pcm, Base64.NO_WRAP)
        val payload = JsonObject().apply {
            add("realtimeInput", JsonObject().apply {
                add("audio", JsonObject().apply {
                    addProperty("mimeType", "audio/pcm;rate=${JarvisConstants.SAMPLE_RATE_MIC}")
                    addProperty("data", b64)
                })
            })
        }
        socket?.send(gson.toJson(payload))
    }

    fun sendClientText(text: String) {
        val payload = JsonObject().apply {
            add("clientContent", JsonObject().apply {
                add("turns", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        add("parts", JsonArray().apply {
                            add(JsonObject().apply { addProperty("text", text) })
                        })
                    })
                })
                addProperty("turnComplete", true)
            })
        }
        socket?.send(gson.toJson(payload))
    }

    fun sendToolResponse(callId: String, name: String, resultText: String) {
        val payload = JsonObject().apply {
            add("toolResponse", JsonObject().apply {
                add("functionResponses", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("id", callId)
                        addProperty("name", name)
                        add("response", JsonObject().apply {
                            addProperty("result", resultText)
                        })
                    })
                })
            })
        }
        socket?.send(gson.toJson(payload))
    }

    fun close() {
        runCatching { socket?.close(1000, "User stopped") }
        socket = null
    }

    private fun buildSetupJson(): String {
        val root = JsonObject().apply {
            add("setup", JsonObject().apply {
                addProperty("model", model)
                add("generationConfig", JsonObject().apply {
                    add("responseModalities", JsonArray().apply { add("AUDIO") })
                    add("speechConfig", JsonObject().apply {
                        add("voiceConfig", JsonObject().apply {
                            add("prebuiltVoiceConfig", JsonObject().apply {
                                addProperty("voiceName", voiceName)
                            })
                        })
                    })
                })
                add("systemInstruction", JsonObject().apply {
                    add("parts", JsonArray().apply {
                        add(JsonObject().apply { addProperty("text", systemPrompt) })
                    })
                })
                add("tools", JsonArray().apply {
                    add(JsonObject().apply {
                        add("functionDeclarations", ToolDeclarations.buildGeminiFunctionDeclarations())
                    })
                })
            })
        }
        return gson.toJson(root)
    }

    private fun handleMessage(raw: String) {
        runCatching {
            val obj = JsonParser.parseString(raw).asJsonObject
            if (obj.has("toolCall")) {
                val callsJson = obj.getAsJsonObject("toolCall").getAsJsonArray("functionCalls")
                val requests = callsJson?.map { el ->
                    val c = el.asJsonObject
                    ToolCallRequest(
                        id = c.get("id")?.asString.orEmpty(),
                        name = c.get("name")?.asString.orEmpty(),
                        args = c.getAsJsonObject("args") ?: JsonObject()
                    )
                }.orEmpty()
                if (requests.isNotEmpty()) listener.onToolCall(requests)
            }
            val serverContent = obj.getAsJsonObject("serverContent") ?: return
            val modelTurn = serverContent.getAsJsonObject("modelTurn")
            val parts = modelTurn?.getAsJsonArray("parts")
            parts?.forEach { p ->
                val part = p.asJsonObject
                if (part.has("text")) {
                    listener.onText(part.get("text").asString)
                }
                if (part.has("inlineData")) {
                    val data = part.getAsJsonObject("inlineData")
                    val mime = data.get("mimeType")?.asString.orEmpty()
                    if (mime.startsWith("audio/pcm")) {
                        val b64 = data.get("data")?.asString.orEmpty()
                        if (b64.isNotEmpty()) {
                            listener.onAudioPcm(Base64.decode(b64, Base64.DEFAULT))
                        }
                    }
                }
            }
            if (serverContent.get("turnComplete")?.asBoolean == true) {
                listener.onTurnComplete()
            }
        }.onFailure {
            listener.onError("Parse error: ${it.message}")
        }
    }
}
