package com.mohammedyousuf.aahix.live

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.mohammedyousuf.aahix.model.ConnectionState
import com.mohammedyousuf.aahix.model.LanguageOption
import com.mohammedyousuf.aahix.model.ToolCallRequest
import com.mohammedyousuf.aahix.model.VoiceOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class GeminiLiveManager(
    private val onAudioChunk: (String) -> Unit,
    private val onInputTranscript: (String) -> Unit,
    private val onOutputTranscript: (String) -> Unit,
    private val onInterrupted: () -> Unit,
    private val onTurnComplete: () -> Unit,
    private val onToolCall: (ToolCallRequest) -> Unit,
    private val onErrorMessage: (String) -> Unit
) {
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var shouldStayConnected = AtomicBoolean(false)
    private var reconnectAttempts = 0

    private var lastUrl: String = ""
    private var lastVoice: VoiceOption = VoiceOption.ZEPHYR
    private var lastLanguage: LanguageOption = LanguageOption.AUTO

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    fun connect(wsUrl: String, voice: VoiceOption, language: LanguageOption) {
        if (wsUrl.isBlank() || wsUrl.contains("YOUR_BACKEND_HOST")) {
            _connectionState.value = ConnectionState.ERROR
            onErrorMessage("Configure your AAHIX backend WebSocket URL in Settings before connecting.")
            return
        }
        lastUrl = wsUrl
        lastVoice = voice
        lastLanguage = language
        shouldStayConnected.set(true)
        reconnectJob?.cancel()
        openSocket()
    }

    private fun openSocket() {
        runCatching { webSocket?.close(1000, "Reconnecting") }
        _connectionState.value = if (reconnectAttempts > 0) {
            ConnectionState.RECONNECTING
        } else {
            ConnectionState.CONNECTING
        }

        val request = Request.Builder().url(lastUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempts = 0
                val initPayload = JsonObject().apply {
                    addProperty("type", "init")
                    addProperty("voiceName", lastVoice.id)
                    addProperty("language", lastLanguage.code)
                }
                webSocket.send(gson.toJson(initPayload))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (shouldStayConnected.get()) {
                    scheduleReconnect()
                } else {
                    _connectionState.value = ConnectionState.DISCONNECTED
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onErrorMessage(t.message ?: "Live connection interrupted")
                if (shouldStayConnected.get()) {
                    scheduleReconnect()
                } else {
                    _connectionState.value = ConnectionState.ERROR
                }
            }
        })
    }

    private fun handleIncomingMessage(rawJson: String) {
        runCatching {
            val json = JsonParser.parseString(rawJson).asJsonObject
            when (json.get("type")?.asString) {
                "ready" -> _connectionState.value = ConnectionState.CONNECTED
                "audio" -> json.get("data")?.asString?.let(onAudioChunk)
                "inputTranscript" -> json.get("text")?.asString?.let(onInputTranscript)
                "outputTranscript" -> json.get("text")?.asString?.let(onOutputTranscript)
                "interrupted" -> onInterrupted()
                "turnComplete" -> onTurnComplete()
                "toolCall" -> {
                    val callId = json.get("id")?.asString ?: return@runCatching
                    val name = json.get("name")?.asString ?: return@runCatching
                    val argsMap = mutableMapOf<String, String>()
                    val argsObj = json.getAsJsonObject("args")
                    argsObj?.entrySet()?.forEach { (k, v) ->
                        if (!v.isJsonNull) argsMap[k] = v.asString
                    }
                    onToolCall(ToolCallRequest(callId = callId, name = name, args = argsMap))
                }
                "error" -> {
                    val msg = json.get("message")?.asString ?: "Backend error"
                    onErrorMessage(msg)
                }
            }
        }
    }

    fun sendPcmAudioChunk(base64Pcm16: String) {
        if (_connectionState.value != ConnectionState.CONNECTED) return
        val payload = JsonObject().apply {
            addProperty("type", "audio")
            addProperty("data", base64Pcm16)
        }
        webSocket?.send(gson.toJson(payload))
    }

    fun sendVideoFrame(base64Jpeg: String) {
        if (_connectionState.value != ConnectionState.CONNECTED) return
        val payload = JsonObject().apply {
            addProperty("type", "video")
            addProperty("data", base64Jpeg)
        }
        webSocket?.send(gson.toJson(payload))
    }

    fun sendTextPrompt(text: String) {
        if (_connectionState.value != ConnectionState.CONNECTED) return
        val payload = JsonObject().apply {
            addProperty("type", "text")
            addProperty("text", text)
        }
        webSocket?.send(gson.toJson(payload))
    }

    fun sendToolResponse(callId: String, toolName: String, result: Map<String, Any?>) {
        val payload = JsonObject().apply {
            addProperty("type", "toolResponse")
            addProperty("id", callId)
            addProperty("name", toolName)
            add("response", gson.toJsonTree(result))
        }
        webSocket?.send(gson.toJson(payload))
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            _connectionState.value = ConnectionState.RECONNECTING
            val backoffMs = (1000L * (1 shl reconnectAttempts.coerceAtMost(4))).coerceAtMost(15000L)
            reconnectAttempts++
            delay(backoffMs)
            if (shouldStayConnected.get()) {
                openSocket()
            }
        }
    }

    fun disconnect() {
        shouldStayConnected.set(false)
        reconnectJob?.cancel()
        runCatching { webSocket?.close(1000, "User stopped session") }
        webSocket = null
        _connectionState.value = ConnectionState.DISCONNECTED
    }
}
