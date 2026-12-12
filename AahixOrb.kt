package com.mohammedyousuf.aahix.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mohammedyousuf.aahix.model.AssistantState
import com.mohammedyousuf.aahix.ui.theme.AahixColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AahixOrb(
    state: AssistantState,
    inputAmplitude: Float,
    outputAmplitude: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 260.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aahix_orb")

    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    AssistantState.THINKING -> 1600
                    AssistantState.SPEAKING -> 3200
                    AssistantState.LISTENING -> 4200
                    else -> 9000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val activeAmp = when (state) {
        AssistantState.LISTENING -> inputAmplitude
        AssistantState.SPEAKING -> outputAmplitude
        else -> 0f
    }
    val smoothAmp by animateFloatAsState(
        targetValue = activeAmp,
        animationSpec = tween(90),
        label = "smoothAmp"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.28f

            val primaryColor = when (state) {
                AssistantState.OFFLINE -> AahixColors.OfflineAmber
                AssistantState.THINKING -> AahixColors.NeonPurple
                AssistantState.SPEAKING -> AahixColors.ElectricCyan
                AssistantState.LISTENING -> AahixColors.NeonBlue
                AssistantState.IDLE -> AahixColors.ElectricCyan
            }
            val secondaryColor = when (state) {
                AssistantState.OFFLINE -> Color(0xFF64748B)
                AssistantState.THINKING -> AahixColors.ElectricCyan
                AssistantState.SPEAKING -> AahixColors.NeonPurple
                AssistantState.LISTENING -> AahixColors.ElectricCyan
                AssistantState.IDLE -> AahixColors.NeonBlue
            }

            // Outer ambient halo
            val haloRadius = baseRadius * (1.45f + smoothAmp * 0.55f) * breathe
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (state == AssistantState.OFFLINE) 0.16f else 0.34f),
                        secondaryColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = center
            )

            // Dynamic waveform / orbital rings
            if (state == AssistantState.LISTENING || state == AssistantState.SPEAKING) {
                val barCount = 36
                val ringRadius = baseRadius * 1.18f
                for (i in 0 until barCount) {
                    val deg = i * (360f / barCount) + rotationAngle * 0.4f
                    val rad = deg * (PI / 180.0)
                    val harmonic = sin((i * 0.7f) + rotationAngle * 0.08f).toFloat()
                    val barLen = 8f + (smoothAmp * 52f * (0.6f + 0.4f * harmonic))
                    val startX = center.x + (ringRadius * cos(rad)).toFloat()
                    val startY = center.y + (ringRadius * sin(rad)).toFloat()
                    val endX = center.x + ((ringRadius + barLen) * cos(rad)).toFloat()
                    val endY = center.y + ((ringRadius + barLen) * sin(rad)).toFloat()

                    drawLine(
                        color = if (i % 2 == 0) primaryColor.copy(alpha = 0.85f) else secondaryColor.copy(alpha = 0.75f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                }
            } else if (state == AssistantState.THINKING) {
                val arcRadius = baseRadius * 1.32f
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, AahixColors.NeonPurple, AahixColors.ElectricCyan)),
                    startAngle = rotationAngle,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2, arcRadius * 2),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
                val innerArc = baseRadius * 1.16f
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, AahixColors.NeonBlue, AahixColors.NeonPurple)),
                    startAngle = -rotationAngle * 1.4f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerArc, center.y - innerArc),
                    size = androidx.compose.ui.geometry.Size(innerArc * 2, innerArc * 2),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            // Core glowing orb
            val coreScale = when (state) {
                AssistantState.IDLE -> breathe
                AssistantState.OFFLINE -> 0.95f
                else -> 1f + smoothAmp * 0.16f
            }
            val coreRadius = baseRadius * coreScale

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (state == AssistantState.OFFLINE) 0.4f else 0.92f),
                        primaryColor,
                        secondaryColor.copy(alpha = 0.88f),
                        AahixColors.PureBlack
                    ),
                    center = Offset(center.x - coreRadius * 0.2f, center.y - coreRadius * 0.2f),
                    radius = coreRadius * 1.1f
                ),
                radius = coreRadius,
                center = center
            )

            // Crisp neon rim
            drawCircle(
                color = primaryColor.copy(alpha = 0.65f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 2.5f)
            )
        }
    }
}
