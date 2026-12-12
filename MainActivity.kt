package com.mohammedyousuf.aahix

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammedyousuf.aahix.permissions.PermissionManager
import com.mohammedyousuf.aahix.service.BackgroundAudioService
import com.mohammedyousuf.aahix.ui.screens.MainScreen
import com.mohammedyousuf.aahix.ui.screens.OnboardingScreen
import com.mohammedyousuf.aahix.ui.screens.SettingsScreen
import com.mohammedyousuf.aahix.ui.theme.AahixTheme
import com.mohammedyousuf.aahix.viewmodel.AahixViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AahixViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWakeWordIntent(intent)

        setContent {
            AahixTheme {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val assistantState by viewModel.assistantState.collectAsStateWithLifecycle()
                val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
                val inputAmp by viewModel.inputAmplitude.collectAsStateWithLifecycle()
                val outputAmp by viewModel.outputAmplitude.collectAsStateWithLifecycle()
                val isVoiceActive by viewModel.isVoiceActive.collectAsStateWithLifecycle()
                val messages by viewModel.messages.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
                val pendingConfirmation by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
                val permissions by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
                val missingPermission by viewModel.missingPermissionRequest.collectAsStateWithLifecycle()

                var showSettings by remember { mutableStateOf(false) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ ->
                    viewModel.refreshPermissions()
                }

                LaunchedEffect(missingPermission) {
                    missingPermission?.let { perm ->
                        viewModel.consumeMissingPermissionRequest()
                        permissionLauncher.launch(perm)
                    }
                }

                when {
                    !settings.onboardingCompleted -> {
                        OnboardingScreen(
                            micGranted = permissions.recordAudioGranted,
                            notificationsGranted = permissions.notificationsGranted,
                            onRequestMic = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onRequestNotifications = {
                                PermissionManager.NOTIFICATION_PERMISSION?.let {
                                    permissionLauncher.launch(it)
                                }
                            },
                            onFinish = { viewModel.completeOnboarding() }
                        )
                    }
                    showSettings -> {
                        SettingsScreen(
                            settings = settings,
                            connectionState = connectionState,
                            permissions = permissions,
                            messageCount = messages.size,
                            onBack = { showSettings = false },
                            onSelectVoice = viewModel::setVoice,
                            onSelectLanguage = viewModel::setLanguage,
                            onToggleWakeWord = viewModel::setWakeWordEnabled,
                            onToggleBackgroundService = viewModel::setBackgroundServiceEnabled,
                            onSaveBackendUrl = viewModel::setBackendUrl,
                            onRequestMicPermission = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            onRequestNotificationPermission = {
                                PermissionManager.NOTIFICATION_PERMISSION?.let {
                                    permissionLauncher.launch(it)
                                }
                            },
                            onClearHistory = viewModel::clearHistory
                        )
                    }
                    else -> {
                        MainScreen(
                            assistantState = assistantState,
                            connectionState = connectionState,
                            inputAmplitude = inputAmp,
                            outputAmplitude = outputAmp,
                            isVoiceActive = isVoiceActive,
                            messages = messages,
                            statusBanner = statusBanner,
                            pendingConfirmation = pendingConfirmation,
                            onToggleVoiceSession = viewModel::toggleVoiceSession,
                            onInterruptSpeaking = viewModel::interruptSpeaking,
                            onSendTextMessage = viewModel::sendTextMessage,
                            onOpenSettings = { showSettings = true },
                            onConfirmPendingAction = viewModel::confirmPendingAction,
                            onCancelPendingAction = viewModel::cancelPendingAction
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleWakeWordIntent(intent)
    }

    private fun handleWakeWordIntent(intent: Intent?) {
        if (intent?.action == BackgroundAudioService.ACTION_WAKE_WORD_TRIGGERED) {
            viewModel.startVoiceSession()
        }
    }
}
