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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammedyousuf.aahix.ui.theme.AahixColors

@Composable
fun OnboardingScreen(
    micGranted: Boolean,
    notificationsGranted: Boolean,
    onRequestMic: () -> Unit,
    onRequestNotifications: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(AahixColors.PureBlack, AahixColors.SurfaceDark, AahixColors.PureBlack)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(
                text = "AAHIX AI",
                style = MaterialTheme.typography.headlineLarge,
                color = AahixColors.ElectricCyan
            )
            Text(
                text = "Your Intelligent Personal Assistant.",
                style = MaterialTheme.typography.headlineMedium,
                color = AahixColors.TextPrimary
            )
            Text(
                text = "Founded by Mohammed Yousuf Aahix. AAHIX AI v3.0 connects securely to our backend for real-time voice conversations, live Open-Meteo weather, and smart device assistance.",
                style = MaterialTheme.typography.bodyLarge,
                color = AahixColors.TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            PermissionCard(
                icon = Icons.Rounded.Mic,
                title = "Microphone Access",
                description = "Required only when you tap to talk or explicitly enable the \"Hey Aahix\" wake-word service. Android always shows the mic privacy indicator.",
                granted = micGranted,
                buttonLabel = if (micGranted) "Microphone Granted" else "Allow Microphone",
                onClick = onRequestMic
            )

            PermissionCard(
                icon = Icons.Rounded.Notifications,
                title = "Background Listener Notification",
                description = "Shows a persistent notification whenever optional wake-word listening is active so nothing ever runs silently.",
                granted = notificationsGranted,
                buttonLabel = if (notificationsGranted) "Notifications Allowed" else "Allow Notifications",
                onClick = onRequestNotifications
            )

            PermissionCard(
                icon = Icons.Rounded.Security,
                title = "On-Demand Device Controls",
                description = "Contacts and Phone permissions are only requested when you ask AAHIX to search contacts or place a call—with confirmation first.",
                granted = true,
                buttonLabel = "Verified",
                onClick = {}
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AahixColors.ElectricCyan,
                contentColor = AahixColors.PureBlack
            )
        ) {
            Text(
                text = "Enter AAHIX AI",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AahixColors.SurfaceElevated)
            .border(1.dp, AahixColors.HairlineBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AahixColors.NeonBlue.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = AahixColors.ElectricCyan)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AahixColors.TextPrimary
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = AahixColors.TextSecondary
        )
        if (!granted) {
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AahixColors.ElectricCyan)
            ) {
                Text(buttonLabel)
            }
        } else {
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelMedium,
                color = AahixColors.SuccessGreen
            )
        }
    }
}
