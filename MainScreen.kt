package com.mohammedyousuf.aahix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohammedyousuf.aahix.model.AssistantState
import com.mohammedyousuf.aahix.model.ChatMessage
import com.mohammedyousuf.aahix.model.ConnectionState
import com.mohammedyousuf.aahix.model.MessageSender
import com.mohammedyousuf.aahix.model.PendingToolConfirmation
import com.mohammedyousuf.aahix.ui.components.AahixOrb
import com.mohammedyousuf.aahix.ui.theme.AahixColors

@Composable
fun MainScreen(
    assistantState: AssistantState,
    connectionState: ConnectionState,
    inputAmplitude: Float,
    outputAmplitude: Float,
    isVoiceActive: Boolean,
    messages: List<ChatMessage>,
    statusBanner: String?,
    pendingConfirmation: PendingToolConfirmation?,
    onToggleVoiceSession: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onSendTextMessage: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onConfirmPendingAction: () -> Unit,
    onCancelPendingAction: () -> Unit
) {
    var showTextChatMode by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val visibleMessages = remember(messages) {
        messages.filter { it.sender != MessageSender.TOOL }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AahixColors.PureBlack, ColorAccentGlow, AahixColors.PureBlack)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Brand + Connection state + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AAHIX AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = AahixColors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (connectionState) {
                            ConnectionState.CONNECTED -> "Live Voice & Weather Ready · v3.0"
                            ConnectionState.CONNECTING -> "Connecting..."
                            ConnectionState.RECONNECTING -> "Reconnecting..."
                            ConnectionState.ERROR -> "Connection Needed"
                            ConnectionState.DISCONNECTED -> "Standby · Tap Orb or Mic"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when (connectionState) {
                            ConnectionState.CONNECTED -> AahixColors.ElectricCyan
                            ConnectionState.ERROR -> AahixColors.OfflineAmber
                            else -> AahixColors.TextSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showTextChatMode = !showTextChatMode },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AahixColors.SurfaceElevated)
                            .border(1.dp, AahixColors.HairlineBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "Toggle text chat",
                            tint = if (showTextChatMode) AahixColors.ElectricCyan else AahixColors.TextSecondary
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AahixColors.SurfaceElevated)
                            .border(1.dp, AahixColors.HairlineBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = AahixColors.TextPrimary
                        )
                    }
                }
            }

            if (!statusBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AahixColors.OfflineAmber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AahixColors.SurfaceElevated)
                        .border(1.dp, AahixColors.HairlineBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            if (!showTextChatMode) {
                // Primary Voice-First Interface
                Spacer(modifier = Modifier.weight(1f))

                AahixOrb(
                    state = assistantState,
                    inputAmplitude = inputAmplitude,
                    outputAmplitude = outputAmplitude,
                    onClick = onToggleVoiceSession,
                    size = 270.dp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when (assistantState) {
                        AssistantState.IDLE -> "Ready to help"
                        AssistantState.LISTENING -> "Listening..."
                        AssistantState.THINKING -> "Thinking..."
                        AssistantState.SPEAKING -> "AAHIX is speaking"
                        AssistantState.OFFLINE -> "Offline"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = AahixColors.TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                val latestTranscript = visibleMessages.lastOrNull()?.text
                    ?: "Tap the orb and say anything in English, Hindi, or Hinglish."
                Text(
                    text = latestTranscript,
                    style = MaterialTheme.typography.bodyLarge,
                    color = AahixColors.TextSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.weight(1f))
            } else {
                // Secondary Text Chat Interface
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleMessages.isEmpty()) {
                        item {
                            Text(
                                text = "Ask AAHIX anything — Python tutoring, web dev, daily planning, or device control.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AahixColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(visibleMessages, key = { it.id }) { msg ->
                            ChatBubble(message = msg)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Message AAHIX AI...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AahixColors.ElectricCyan,
                            unfocusedBorderColor = AahixColors.HairlineBorder,
                            focusedTextColor = AahixColors.TextPrimary,
                            unfocusedTextColor = AahixColors.TextPrimary
                        )
                    )
                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                onSendTextMessage(textInput)
                                textInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(AahixColors.ElectricCyan)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = AahixColors.PureBlack
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Bottom Voice Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (assistantState == AssistantState.SPEAKING) {
                    IconButton(
                        onClick = onInterruptSpeaking,
                        modifier = Modifier
                            .padding(end = 16.dp)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(AahixColors.SurfaceElevated)
                            .border(1.dp, AahixColors.NeonPurple, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Interrupt AAHIX",
                            tint = AahixColors.TextPrimary
                        )
                    }
                }

                Button(
                    onClick = onToggleVoiceSession,
                    shape = CircleShape,
                    modifier = Modifier.size(72.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVoiceActive) AahixColors.ErrorRed else AahixColors.ElectricCyan,
                        contentColor = if (isVoiceActive) AahixColors.TextPrimary else AahixColors.PureBlack
                    )
                ) {
                    Icon(
                        imageVector = if (isVoiceActive) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isVoiceActive) "Stop Voice Session" else "Start Voice Session",
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        if (pendingConfirmation != null) {
            AlertDialog(
                onDismissRequest = onCancelPendingAction,
                containerColor = AahixColors.SurfaceElevated,
                title = {
                    Text(pendingConfirmation.title, color = AahixColors.TextPrimary)
                },
                text = {
                    Text(pendingConfirmation.summary, color = AahixColors.TextSecondary)
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmPendingAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AahixColors.ElectricCyan,
                            contentColor = AahixColors.PureBlack
                        )
                    ) {
                        Text("Confirm")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onCancelPendingAction) {
                        Text("Cancel", color = AahixColors.TextSecondary)
                    }
                }
            )
        }
    }
}

private val ColorAccentGlow = androidx.compose.ui.graphics.Color(0xFF0A1020)

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.sender == MessageSender.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isUser) {
                        AahixColors.NeonBlue.copy(alpha = 0.24f)
                    } else {
                        AahixColors.SurfaceElevated
                    }
                )
                .border(1.dp, AahixColors.HairlineBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (isUser) "You" else "AAHIX AI",
                style = MaterialTheme.typography.labelMedium,
                color = if (isUser) AahixColors.ElectricCyan else AahixColors.NeonPurple
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = AahixColors.TextPrimary
            )
        }
    }
}
