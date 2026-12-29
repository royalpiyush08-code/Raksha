package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.model.AssistantPhase
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.WarmRoseAura
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HolographicOrb(
    phase: AssistantPhase,
    audioLevel: Float,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "raksha_orb")

    val slowSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "slow_spin",
    )

    val fastSpin by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fast_spin",
    )

    val breathe by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "smooth_audio",
    )

    val primaryColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.LISTENING -> ArcCyan
            AssistantPhase.THINKING, AssistantPhase.EXECUTING -> IrisViolet
            AssistantPhase.SPEAKING -> WarmRoseAura
            AssistantPhase.ACTION_DONE -> EmeraldPulse
            AssistantPhase.ERROR -> CoralError
            AssistantPhase.IDLE -> ArcCyan
        },
        animationSpec = tween(320),
        label = "primary_color",
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.LISTENING -> EmeraldPulse
            AssistantPhase.THINKING, AssistantPhase.EXECUTING -> ArcCyan
            AssistantPhase.SPEAKING -> IrisViolet
            AssistantPhase.ACTION_DONE -> ArcCyan
            AssistantPhase.ERROR -> WarmRoseAura
            AssistantPhase.IDLE -> IrisViolet
        },
        animationSpec = tween(320),
        label = "secondary_color",
    )

    val isThinkingOrExec = phase == AssistantPhase.THINKING || phase == AssistantPhase.EXECUTING
    val isActiveVoice = phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING
    val dynamicBoost = if (isActiveVoice) smoothLevel * 0.22f else 0f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .sizeIn(minWidth = 220.dp, minHeight = 220.dp, maxWidth = 310.dp, maxHeight = 310.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryColor),
                onClick = onClick,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isActiveVoice) 0.36f else 0.22f),
                        secondaryColor.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxRadius * (0.98f + dynamicBoost * 0.3f).coerceAtMost(1.0f),
                ),
                radius = maxRadius,
                center = center,
            )

            // Outer calibrated HUD tick ring
            val outerRingRadius = maxRadius * 0.87f
            rotate(degrees = slowSpin * if (isThinkingOrExec) 2.2f else 1f, pivot = center) {
                val ticks = 48
                for (i in 0 until ticks) {
                    val angleRad = (i * (360f / ticks)) * (PI / 180.0)
                    val isMajor = i % 6 == 0
                    val inner = outerRingRadius - if (isMajor) 14f else 7f
                    val start = Offset(
                        center.x + (inner * cos(angleRad)).toFloat(),
                        center.y + (inner * sin(angleRad)).toFloat(),
                    )
                    val end = Offset(
                        center.x + (outerRingRadius * cos(angleRad)).toFloat(),
                        center.y + (outerRingRadius * sin(angleRad)).toFloat(),
                    )
                    drawLine(
                        color = if (isMajor) primaryColor.copy(alpha = 0.65f) else secondaryColor.copy(alpha = 0.28f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 3f else 1.5f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Counter-rotating arc segments
            val arcRadius = maxRadius * 0.74f
            rotate(degrees = fastSpin * if (isThinkingOrExec) 2.4f else 0.7f, pivot = center) {
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val sweep = if (isThinkingOrExec) 86f else 64f
                for (seg in 0..2) {
                    drawArc(
                        color = if (seg == 0) primaryColor.copy(alpha = 0.85f) else secondaryColor.copy(alpha = 0.55f),
                        startAngle = seg * 120f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = if (isThinkingOrExec) 6f else 4f, cap = StrokeCap.Round),
                    )
                }
            }

            // Audio-reactive organic harmonic ring
            val waveBaseRadius = maxRadius * (0.58f * breathe + dynamicBoost * 0.28f)
            val amplitude = if (isActiveVoice) (maxRadius * (0.04f + smoothLevel * 0.11f)) else maxRadius * 0.018f
            val wavePath = Path()
            val samples = 96
            for (i in 0..samples) {
                val theta = (i.toFloat() / samples) * (2f * PI).toFloat()
                val ripple = sin(theta * 6f + wavePhase) * 0.55f +
                    cos(theta * 3f - wavePhase * 1.4f) * 0.45f
                val r = waveBaseRadius + ripple * amplitude
                val x = center.x + r * cos(theta)
                val y = center.y + r * sin(theta)
                if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
            }
            wavePath.close()
            drawPath(
                path = wavePath,
                brush = Brush.sweepGradient(
                    colors = listOf(primaryColor, secondaryColor, primaryColor),
                    center = center,
                ),
                style = Stroke(width = if (isActiveVoice) 5.5f else 3f),
            )

            // Secondary subtle harmonic echo ring
            if (isActiveVoice || isThinkingOrExec) {
                val echoRadius = waveBaseRadius * (1.09f + smoothLevel * 0.08f)
                drawCircle(
                    color = primaryColor.copy(alpha = 0.24f + smoothLevel * 0.2f),
                    radius = echoRadius,
                    center = center,
                    style = Stroke(width = 2f),
                )
            }

            // Inner glowing core sphere
            val coreRadius = maxRadius * (0.40f + dynamicBoost * 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IceWhite.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.85f),
                        secondaryColor.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = coreRadius * 1.15f,
                ),
                radius = coreRadius * 1.1f,
                center = center,
            )

            // Delicate lotus-shield geometric petals echoing Raksha's launcher emblem
            drawLotusShield(
                center = center,
                radius = coreRadius * 0.72f,
                rotationDeg = slowSpin * 0.35f,
                color = IceWhite.copy(alpha = 0.78f),
            )

            // Crisp luminous center jewel
            drawCircle(
                color = IceWhite,
                radius = coreRadius * 0.22f,
                center = center,
            )
        }
    }
}

private fun DrawScope.drawLotusShield(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val petalCount = 8
        for (i in 0 until petalCount) {
            rotate(degrees = i * (360f / petalCount), pivot = center) {
                val path = Path().apply {
                    moveTo(center.x, center.y - radius * 0.28f)
                    quadraticTo(
                        center.x + radius * 0.34f,
                        center.y - radius * 0.62f,
                        center.x,
                        center.y - radius,
                    )
                    quadraticTo(
                        center.x - radius * 0.34f,
                        center.y - radius * 0.62f,
                        center.x,
                        center.y - radius * 0.28f,
                    )
                    close()
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round),
                )
            }
        }
    }
}
