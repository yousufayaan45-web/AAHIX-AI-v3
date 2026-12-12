package com.mohammedyousuf.aahix.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammedyousuf.aahix.model.AssistantSettings
import com.mohammedyousuf.aahix.model.ConnectionState
import com.mohammedyousuf.aahix.model.LanguageOption
import com.mohammedyousuf.aahix.model.VoiceOption
import com.mohammedyousuf.aahix.permissions.PermissionSnapshot
import com.mohammedyousuf.aahix.ui.theme.AahixColors

@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    connectionState: ConnectionState,
    permissions: PermissionSnapshot,
    messageCount: Int,
    onBack: () -> Unit,
    onSelectVoice: (VoiceOption) -> Unit,
    onSelectLanguage: (LanguageOption) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onClearHistory: () -> Unit
) {
    var backendUrlDraft by remember(settings.backendWebSocketUrl) {
        mutableStateOf(settings.backendWebSocketUrl)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AahixColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = AahixColors.TextPrimary
                )
            }
            Text(
                text = "AAHIX Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = AahixColors.TextPrimary
            )
        }

        // Connection Status & Backend Relay URL
        SectionCard(title = "Gemini Live Connection") {
            Text(
                text = "Status: ${connectionState.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (connectionState == ConnectionState.CONNECTED) {
                    AahixColors.SuccessGreen
                } else {
                    AahixColors.ElectricCyan
                }
            )
            OutlinedTextField(
                value = backendUrlDraft,
                onValueChange = { backendUrlDraft = it },
                label = { Text("Secure Backend WebSocket URL (wss://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AahixColors.ElectricCyan,
                    unfocusedBorderColor = AahixColors.HairlineBorder,
                    focusedTextColor = AahixColors.TextPrimary,
                    unfocusedTextColor = AahixColors.TextPrimary
                )
            )
            Button(
                onClick = { onSaveBackendUrl(backendUrlDraft) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AahixColors.ElectricCyan,
                    contentColor = AahixColors.PureBlack
                )
            ) {
                Text("Save Backend URL", fontWeight = FontWeight.SemiBold)
            }
        }

        // Voice Selection
        SectionCard(title = "Assistant Voice") {
            VoiceOption.entries.forEach { voice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectVoice(voice) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.voice == voice,
                        onClick = { onSelectVoice(voice) },
                        colors = RadioButtonDefaults.colors(selectedColor = AahixColors.ElectricCyan)
                    )
                    Column {
                        Text(voice.displayName, color = AahixColors.TextPrimary)
                        Text(
                            voice.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AahixColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Language Selection
        SectionCard(title = "Preferred Language") {
            LanguageOption.entries.forEach { lang ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectLanguage(lang) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        colors = RadioButtonDefaults.colors(selectedColor = AahixColors.ElectricCyan)
                    )
                    Text(lang.label, color = AahixColors.TextPrimary)
                }
            }
        }

        // Wake Word & Background Service
        SectionCard(title = "Wake Word & Background Service") {
            ToggleRow(
                title = "Wake-word activation (\"Hey Aahix\")",
                subtitle = "Local speech recognition triggers AAHIX when spoken.",
                checked = settings.wakeWordEnabled,
                onCheckedChange = onToggleWakeWord
            )
            ToggleRow(
                title = "Background foreground service",
                subtitle = "Shows persistent notification while background wake-word listening is active.",
                checked = settings.backgroundServiceEnabled,
                onCheckedChange = onToggleBackgroundService
            )
        }

        // Permissions
        SectionCard(title = "Permissions") {
            PermissionRow(
                label = "Microphone (RECORD_AUDIO)",
                granted = permissions.recordAudioGranted,
                onRequest = onRequestMicPermission
            )
            PermissionRow(
                label = "Notifications (POST_NOTIFICATIONS)",
                granted = permissions.notificationsGranted,
                onRequest = onRequestNotificationPermission
            )
        }

        // Conversation History
        SectionCard(title = "Conversation History") {
            Text(
                text = "$messageCount saved messages in session history",
                style = MaterialTheme.typography.bodyMedium,
                color = AahixColors.TextSecondary
            )
            OutlinedButton(
                onClick = onClearHistory,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AahixColors.ErrorRed)
            ) {
                Text("Clear Conversation History")
            }
        }

        // Privacy & About Section
        SectionCard(title = "Privacy & About") {
            Text("AAHIX AI", style = MaterialTheme.typography.titleMedium, color = AahixColors.ElectricCyan)
            Text("Your Intelligent Personal Assistant.", color = AahixColors.TextPrimary)
            Text("Founded by Mohammed Yousuf Aahix.", color = AahixColors.TextSecondary)
            Text(
                "Microphone and camera permissions are used only when explicitly triggered. Conversation history is stored locally on your device.",
                style = MaterialTheme.typography.bodyMedium,
                color = AahixColors.TextSecondary
            )
            Text("Version 3.0", style = MaterialTheme.typography.labelMedium, color = AahixColors.TextSecondary)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AahixColors.SurfaceDark)
            .border(1.dp, AahixColors.HairlineBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AahixColors.TextPrimary
        )
        content()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = AahixColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = AahixColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = AahixColors.PureBlack, checkedTrackColor = AahixColors.ElectricCyan)
        )
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = AahixColors.TextPrimary, modifier = Modifier.weight(1f))
        if (granted) {
            Text("Granted", color = AahixColors.SuccessGreen, style = MaterialTheme.typography.labelMedium)
        } else {
            OutlinedButton(onClick = onRequest) {
                Text("Grant")
            }
        }
    }
}
