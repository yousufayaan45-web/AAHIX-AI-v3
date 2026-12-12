package com.mohammedyousuf.aahix.conversation

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mohammedyousuf.aahix.model.ChatMessage
import com.mohammedyousuf.aahix.model.MessageSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class ConversationManager(private val context: Context) {

    private val gson = Gson()
    private val mutex = Mutex()
    private val historyFile: File by lazy { File(context.filesDir, "aahix_history.json") }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    suspend fun loadHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!historyFile.exists()) return@withLock
            runCatching {
                val json = historyFile.readText()
                val type = object : TypeToken<List<ChatMessage>>() {}.type
                val parsed: List<ChatMessage> = gson.fromJson(json, type) ?: emptyList()
                _messages.value = parsed.filter { it.sender != MessageSender.TOOL }.takeLast(120)
            }
        }
    }

    suspend fun appendOrUpdateStreamingMessage(sender: MessageSender, deltaText: String, isFinal: Boolean) {
        if (deltaText.isBlank()) return
        mutex.withLock {
            val current = _messages.value.toMutableList()
            val last = current.lastOrNull()
            if (last != null && last.sender == sender && !isFinal) {
                current[current.lastIndex] = last.copy(text = (last.text + " " + deltaText).trim())
            } else if (last != null && last.sender == sender && System.currentTimeMillis() - last.timestampMs < 3500L && sender == MessageSender.AAHIX) {
                current[current.lastIndex] = last.copy(text = (last.text + deltaText))
            } else {
                current.add(ChatMessage(sender = sender, text = deltaText.trim()))
            }
            val trimmed = current.takeLast(120)
            _messages.value = trimmed
            persistLocked(trimmed)
        }
    }

    suspend fun addMessage(sender: MessageSender, text: String, toolName: String? = null) {
        if (text.isBlank()) return
        mutex.withLock {
            val updated = (_messages.value + ChatMessage(sender = sender, text = text.trim(), toolName = toolName)).takeLast(120)
            _messages.value = updated
            persistLocked(updated)
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            _messages.value = emptyList()
            if (historyFile.exists()) {
                historyFile.delete()
            }
        }
    }

    private suspend fun persistLocked(items: List<ChatMessage>) = withContext(Dispatchers.IO) {
        runCatching {
            historyFile.writeText(gson.toJson(items))
        }
    }
}
