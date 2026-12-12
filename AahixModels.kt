package com.mohammedyousuf.aahix.model

import java.util.UUID

enum class AssistantState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    OFFLINE
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

enum class VoiceOption(val id: String, val displayName: String, val description: String) {
    ZEPHYR("Zephyr", "Zephyr", "Bright, energetic, conversational"),
    PUCK("Puck", "Puck", "Playful, witty, quick-paced"),
    KORE("Kore", "Kore", "Warm, calm, articulate"),
    CHARON("Charon", "Charon", "Deep, composed, confident"),
    FENRIR("Fenrir", "Fenrir", "Bold, crisp, resonant")
}

enum class LanguageOption(val code: String, val label: String) {
    AUTO("auto", "Auto (English / Hindi / Hinglish)"),
    ENGLISH("en", "English"),
    HINDI("hi", "Hindi"),
    HINGLISH("hinglish", "Hinglish")
}

enum class MessageSender {
    USER,
    AAHIX,
    TOOL
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val toolName: String? = null
)

data class AssistantSettings(
    val voice: VoiceOption = VoiceOption.ZEPHYR,
    val language: LanguageOption = LanguageOption.AUTO,
    val wakeWordEnabled: Boolean = false,
    val backgroundServiceEnabled: Boolean = false,
    val backendWebSocketUrl: String = "",
    val onboardingCompleted: Boolean = false
)

data class ToolCallRequest(
    val callId: String,
    val name: String,
    val args: Map<String, String>
)

data class PendingToolConfirmation(
    val callId: String,
    val toolName: String,
    val title: String,
    val summary: String,
    val actionType: ConfirmationActionType,
    val targetValue: String,
    val messageBody: String? = null
)

enum class ConfirmationActionType {
    PHONE_CALL,
    WHATSAPP_MESSAGE
}

sealed class ToolExecutionOutcome {
    data class Completed(val payload: Map<String, Any?>) : ToolExecutionOutcome()
    data class RequiresConfirmation(val confirmation: PendingToolConfirmation) : ToolExecutionOutcome()
    data class PermissionMissing(val permission: String, val message: String) : ToolExecutionOutcome()
    data class Failed(val error: String) : ToolExecutionOutcome()
}
