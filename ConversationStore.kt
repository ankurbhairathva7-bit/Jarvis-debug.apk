package com.jarvis.assistant.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" or "model"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUri: String? = null,
    val generatedImagePath: String? = null,
    val isError: Boolean = false
)

data class Conversation(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Chat",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<ChatMessage> = emptyList()
)

data class MemoryItem(
    val id: String = UUID.randomUUID().toString(),
    val content: String,
    val createdAt: Long = System.currentTimeMillis()
)

class ConversationStore(context: Context) {

    private val gson = Gson()
    private val convFile = File(context.filesDir, "jarvis_conversations.json")
    private val memFile = File(context.filesDir, "jarvis_memories.json")

    private val _conversations = MutableStateFlow(
        loadConversations().ifEmpty { listOf(Conversation(title = "New Chat")) }
    )
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _activeConversationId = MutableStateFlow(_conversations.value.first().id)
    val activeConversationId: StateFlow<String> = _activeConversationId.asStateFlow()

    private val _memories = MutableStateFlow(loadMemories())
    val memories: StateFlow<List<MemoryItem>> = _memories.asStateFlow()

    init {
        if (!convFile.exists()) {
            saveConversations(_conversations.value)
        }
    }

    fun activeConversation(): Conversation {
        val id = _activeConversationId.value
        return _conversations.value.firstOrNull { it.id == id } ?: createConversation()
    }

    fun selectConversation(id: String) {
        if (_conversations.value.any { it.id == id }) {
            _activeConversationId.value = id
        }
    }

    fun createConversation(title: String = "New Chat"): Conversation {
        val conv = Conversation(title = title)
        val updated = listOf(conv) + _conversations.value
        _conversations.value = updated
        _activeConversationId.value = conv.id
        saveConversations(updated)
        return conv
    }

    fun appendMessage(conversationId: String, message: ChatMessage) {
        val updated = _conversations.value.map { conv ->
            if (conv.id != conversationId) conv
            else {
                val newTitle = if (conv.messages.isEmpty() && message.role == "user") {
                    message.text.trim().take(42).ifEmpty { "Image Chat" }
                } else conv.title
                conv.copy(
                    title = newTitle,
                    updatedAt = System.currentTimeMillis(),
                    messages = conv.messages + message
                )
            }
        }.sortedByDescending { it.updatedAt }
        _conversations.value = updated
        saveConversations(updated)
    }

    fun removeLastModelMessage(conversationId: String): List<ChatMessage> {
        var remaining: List<ChatMessage> = emptyList()
        val updated = _conversations.value.map { conv ->
            if (conv.id != conversationId) conv
            else {
                val trimmed = if (conv.messages.lastOrNull()?.role == "model") {
                    conv.messages.dropLast(1)
                } else conv.messages
                remaining = trimmed
                conv.copy(updatedAt = System.currentTimeMillis(), messages = trimmed)
            }
        }
        _conversations.value = updated
        saveConversations(updated)
        return remaining
    }

    fun deleteConversation(id: String) {
        val updated = _conversations.value.filterNot { it.id == id }
        _conversations.value = updated
        saveConversations(updated)
        if (_activeConversationId.value == id) {
            _activeConversationId.value = updated.firstOrNull()?.id ?: createConversation().id
        }
    }

    fun clearAllConversations() {
        _conversations.value = emptyList()
        saveConversations(emptyList())
        createConversation()
    }

    fun addMemory(content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        if (_memories.value.any { it.content.equals(trimmed, ignoreCase = true) }) return
        val updated = listOf(MemoryItem(content = trimmed)) + _memories.value
        _memories.value = updated
        saveMemories(updated)
    }

    fun deleteMemory(id: String) {
        val updated = _memories.value.filterNot { it.id == id }
        _memories.value = updated
        saveMemories(updated)
    }

    fun clearMemories() {
        _memories.value = emptyList()
        saveMemories(emptyList())
    }

    private fun loadConversations(): List<Conversation> = runCatching {
        if (!convFile.exists()) return emptyList()
        val type = object : TypeToken<List<Conversation>>() {}.type
        gson.fromJson<List<Conversation>>(convFile.readText(), type) ?: emptyList()
    }.getOrDefault(emptyList())

    private fun saveConversations(list: List<Conversation>) {
        runCatching { convFile.writeText(gson.toJson(list)) }
    }

    private fun loadMemories(): List<MemoryItem> = runCatching {
        if (!memFile.exists()) return emptyList()
        val type = object : TypeToken<List<MemoryItem>>() {}.type
        gson.fromJson<List<MemoryItem>>(memFile.readText(), type) ?: emptyList()
    }.getOrDefault(emptyList())

    private fun saveMemories(list: List<MemoryItem>) {
        runCatching { memFile.writeText(gson.toJson(list)) }
    }
}
