package com.mohammedyousuf.aahix.viewmodel

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mohammedyousuf.aahix.audio.AudioManager
import com.mohammedyousuf.aahix.conversation.ConversationManager
import com.mohammedyousuf.aahix.live.GeminiLiveManager
import com.mohammedyousuf.aahix.model.AssistantSettings
import com.mohammedyousuf.aahix.model.AssistantState
import com.mohammedyousuf.aahix.model.ConnectionState
import com.mohammedyousuf.aahix.model.LanguageOption
import com.mohammedyousuf.aahix.model.MessageSender
import com.mohammedyousuf.aahix.model.PendingToolConfirmation
import com.mohammedyousuf.aahix.model.ToolCallRequest
import com.mohammedyousuf.aahix.model.ToolExecutionOutcome
import com.mohammedyousuf.aahix.model.VoiceOption
import com.mohammedyousuf.aahix.permissions.PermissionManager
import com.mohammedyousuf.aahix.permissions.PermissionSnapshot
import com.mohammedyousuf.aahix.service.BackgroundAudioService
import com.mohammedyousuf.aahix.settings.SettingsManager
import com.mohammedyousuf.aahix.tools.DeviceToolExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AahixViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    val settingsManager = SettingsManager(context)
    val conversationManager = ConversationManager(context)
    val permissionManager = PermissionManager(context)
    val audioManager = AudioManager(context)
    private val toolExecutor = DeviceToolExecutor(context, permissionManager)

    private val _isVoiceActive = MutableStateFlow(false)
    val isVoiceActive: StateFlow<Boolean> = _isVoiceActive.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    private val _isOnline = MutableStateFlow(checkNetworkOnline())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingToolConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingToolConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(permissionManager.snapshot())
    val permissionSnapshot: StateFlow<PermissionSnapshot> = _permissionSnapshot.asStateFlow()

    private val _missingPermissionRequest = MutableStateFlow<String?>(null)
    val missingPermissionRequest: StateFlow<String?> = _missingPermissionRequest.asStateFlow()

    private lateinit var liveManager: GeminiLiveManager

    val settings: StateFlow<AssistantSettings> = settingsManager.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        AssistantSettings()
    )

    val messages = conversationManager.messages

    val inputAmplitude = audioManager.inputAmplitude
    val outputAmplitude = audioManager.outputAmplitude

    val connectionState: StateFlow<ConnectionState>
        get() = liveManager.connectionState

    val assistantState: StateFlow<AssistantState> = combine(
        _isOnline,
        _isVoiceActive,
        _isThinking,
        audioManager.isSpeakingAudio
    ) { online, voiceActive, thinking, speaking ->
        when {
            !online -> AssistantState.OFFLINE
            speaking -> AssistantState.SPEAKING
            thinking -> AssistantState.THINKING
            voiceActive -> AssistantState.LISTENING
            else -> AssistantState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AssistantState.IDLE)

    private val connectivityManager =
        context.getSystemService(ConnectivityManager::class.java)

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkNetworkOnline()
        }
    }

    init {
        liveManager = GeminiLiveManager(
            onAudioChunk = { base64 ->
                _isThinking.value = false
                audioManager.enqueuePlaybackPcm24Base64(base64)
            },
            onInputTranscript = { text ->
                viewModelScope.launch {
                    conversationManager.appendOrUpdateStreamingMessage(MessageSender.USER, text, isFinal = true)
                }
            },
            onOutputTranscript = { text ->
                viewModelScope.launch {
                    conversationManager.appendOrUpdateStreamingMessage(MessageSender.AAHIX, text, isFinal = false)
                }
            },
            onInterrupted = {
                audioManager.interruptPlaybackImmediately()
                _isThinking.value = false
            },
            onTurnComplete = {
                _isThinking.value = false
            },
            onToolCall = { request ->
                handleToolCall(request)
            },
            onErrorMessage = { msg ->
                _statusBanner.value = msg
            }
        )

        viewModelScope.launch {
            conversationManager.loadHistory()
        }

        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }
    }

    fun refreshPermissions() {
        _permissionSnapshot.value = permissionManager.snapshot()
    }

    fun startVoiceSession() {
        if (!permissionManager.hasMicrophonePermission()) {
            _missingPermissionRequest.value = android.Manifest.permission.RECORD_AUDIO
            return
        }
        viewModelScope.launch {
            val currentSettings = settingsManager.settingsFlow.first()
            if (currentSettings.backgroundServiceEnabled) {
                BackgroundAudioService.pauseWakeWord(context)
            }
            _statusBanner.value = null
            liveManager.connect(
                wsUrl = currentSettings.backendWebSocketUrl,
                voice = currentSettings.voice,
                language = currentSettings.language
            )
            _isVoiceActive.value = true
            audioManager.startMicrophoneCapture { pcmBase64 ->
                liveManager.sendPcmAudioChunk(pcmBase64)
            }
        }
    }

    fun stopVoiceSession() {
        viewModelScope.launch {
            _isVoiceActive.value = false
            _isThinking.value = false
            audioManager.stopMicrophoneCapture()
            audioManager.interruptPlaybackImmediately()
            liveManager.disconnect()
            val currentSettings = settingsManager.settingsFlow.first()
            if (currentSettings.backgroundServiceEnabled && currentSettings.wakeWordEnabled) {
                BackgroundAudioService.resumeWakeWord(context)
            }
        }
    }

    fun toggleVoiceSession() {
        if (_isVoiceActive.value) stopVoiceSession() else startVoiceSession()
    }

    fun interruptSpeaking() {
        audioManager.interruptPlaybackImmediately()
    }

    fun sendTextMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            conversationManager.addMessage(MessageSender.USER, trimmed)
            val currentSettings = settingsManager.settingsFlow.first()
            if (liveManager.connectionState.value != ConnectionState.CONNECTED) {
                liveManager.connect(
                    wsUrl = currentSettings.backendWebSocketUrl,
                    voice = currentSettings.voice,
                    language = currentSettings.language
                )
            }
            _isThinking.value = true
            liveManager.sendTextPrompt(trimmed)
        }
    }

    private fun handleToolCall(request: ToolCallRequest) {
        viewModelScope.launch {
            when (val outcome = toolExecutor.executeTool(request)) {
                is ToolExecutionOutcome.Completed -> {
                    liveManager.sendToolResponse(request.callId, request.name, outcome.payload)
                }
                is ToolExecutionOutcome.RequiresConfirmation -> {
                    _pendingConfirmation.value = outcome.confirmation
                }
                is ToolExecutionOutcome.PermissionMissing -> {
                    _missingPermissionRequest.value = outcome.permission
                    liveManager.sendToolResponse(
                        request.callId,
                        request.name,
                        mapOf("error" to outcome.message, "requiresPermission" to outcome.permission)
                    )
                }
                is ToolExecutionOutcome.Failed -> {
                    liveManager.sendToolResponse(
                        request.callId,
                        request.name,
                        mapOf("error" to outcome.error)
                    )
                }
            }
        }
    }

    fun confirmPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        viewModelScope.launch {
            val result = toolExecutor.executeConfirmedAction(pending)
            liveManager.sendToolResponse(pending.callId, pending.toolName, result)
        }
    }

    fun cancelPendingAction() {
        val pending = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        liveManager.sendToolResponse(
            pending.callId,
            pending.toolName,
            mapOf("status" to "cancelled_by_user")
        )
    }

    fun consumeMissingPermissionRequest() {
        _missingPermissionRequest.value = null
    }

    fun setVoice(voice: VoiceOption) = viewModelScope.launch { settingsManager.setVoice(voice) }
    fun setLanguage(lang: LanguageOption) = viewModelScope.launch { settingsManager.setLanguage(lang) }
    fun setBackendUrl(url: String) = viewModelScope.launch {
        settingsManager.setBackendUrl(url)
        _statusBanner.value = "Backend URL saved."
    }

    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled && !permissionManager.hasMicrophonePermission()) {
            _missingPermissionRequest.value = android.Manifest.permission.RECORD_AUDIO
            return@launch
        }
        settingsManager.setWakeWordEnabled(enabled)
        if (!enabled) {
            settingsManager.setBackgroundServiceEnabled(false)
            BackgroundAudioService.stop(context)
        }
    }

    fun setBackgroundServiceEnabled(enabled: Boolean) = viewModelScope.launch {
        if (enabled && !permissionManager.hasMicrophonePermission()) {
            _missingPermissionRequest.value = android.Manifest.permission.RECORD_AUDIO
            return@launch
        }
        if (enabled && !permissionManager.hasNotificationPermission()) {
            PermissionManager.NOTIFICATION_PERMISSION?.let {
                _missingPermissionRequest.value = it
                return@launch
            }
        }
        settingsManager.setBackgroundServiceEnabled(enabled)
        if (enabled) {
            settingsManager.setWakeWordEnabled(true)
            BackgroundAudioService.start(context)
        } else {
            BackgroundAudioService.stop(context)
        }
    }

    fun completeOnboarding() = viewModelScope.launch {
        settingsManager.setOnboardingCompleted(true)
    }

    fun clearHistory() = viewModelScope.launch {
        conversationManager.clearHistory()
    }

    private fun checkNetworkOnline(): Boolean {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        audioManager.releaseAll()
        liveManager.disconnect()
        super.onCleared()
    }
}
