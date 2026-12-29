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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AssistantPhase
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.VoidCanvas
import com.example.ui.theme.WarmRoseAura
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen living 2D animated Indian girl AI companion stage.
 * Uses slight overscan so breathing float and gentle head sway never expose screen edges,
 * and crossfades cleanly to the joyful talking expression in real time with live voice RMS.
 */
@Composable
fun RakshaCharacterStage(
    phase: AssistantPhase,
    audioLevel: Float,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "raksha_2d_full")

    val breatheScale by transition.animateFloat(
        initialValue = 1.045f,
        targetValue = 1.075f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe_scale",
    )

    val floatY by transition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_y",
    )

    val swayDeg by transition.animateFloat(
        initialValue = -0.85f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sway_deg",
    )

    val sparklePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sparkle_phase",
    )

    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 340f),
        label = "smooth_rms",
    )

    val talkAlpha by animateFloatAsState(
        targetValue = when (phase) {
            AssistantPhase.SPEAKING -> ((audioLevel - 0.12f) * 3.8f).coerceIn(0f, 1f)
            AssistantPhase.ACTION_DONE -> 0.85f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 80),
        label = "talk_expression_alpha",
    )

    val auraColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.LISTENING -> ArcCyan
            AssistantPhase.THINKING, AssistantPhase.EXECUTING -> IrisViolet
            AssistantPhase.SPEAKING -> WarmRoseAura
            AssistantPhase.ACTION_DONE -> EmeraldPulse
            AssistantPhase.ERROR -> CoralError
            AssistantPhase.IDLE -> WarmRoseAura
        },
        animationSpec = tween(320),
        label = "aura_color",
    )

    val isActiveVoice = phase == AssistantPhase.SPEAKING || phase == AssistantPhase.LISTENING

    val idlePreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_raksha_2d_idle)
    } else null
    val talkPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_raksha_2d_talk)
    } else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        val voiceScaleBoost = if (isActiveVoice) smoothLevel * 0.025f else 0f

        // Full-screen animated 2D illustration layer (idle + talking crossfade)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breatheScale + voiceScaleBoost
                    scaleY = breatheScale + voiceScaleBoost
                    translationY = floatY
                    rotationZ = swayDeg * if (phase == AssistantPhase.SPEAKING) 1.35f else 0.7f
                },
        ) {
            AsyncImage(
                model = R.drawable.img_raksha_2d_idle,
                contentDescription = contentDescriptionText,
                placeholder = idlePreview,
                error = idlePreview,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )

            AsyncImage(
                model = R.drawable.img_raksha_2d_talk,
                contentDescription = null,
                placeholder = talkPreview,
                error = talkPreview,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(talkAlpha),
            )
        }

        // Dynamic voice-reactive ambient rim glow + floating 2D sparkles + readability scrims
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft reactive radial aura behind upper/middle character when talking or listening
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraColor.copy(alpha = if (isActiveVoice) 0.14f + smoothLevel * 0.18f else 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.36f),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, h * 0.36f),
            )

            // Subtle dreamy floating 2D light particles drifting across the screen
            val particleCount = 12
            for (i in 0 until particleCount) {
                val baseX = ((i * 83) % 92 + 4) / 100f * w
                val baseY = ((i * 57) % 72 + 10) / 100f * h
                val driftX = sin(sparklePhase + i * 1.1f) * 14f
                val driftY = cos(sparklePhase * 0.8f + i * 0.9f) * 18f
                val alpha = (0.20f + 0.45f * (0.5f + 0.5f * sin(sparklePhase * 1.8f + i * 1.7f)))
                    .coerceIn(0f, 1f)
                val radius = if (i % 3 == 0) 6.5f else if (i % 2 == 0) 4.2f else 2.8f
                val dotColor = when {
                    i % 3 == 0 -> WarmRoseAura
                    i % 2 == 0 -> ArcCyan
                    else -> IrisViolet
                }
                drawCircle(
                    color = dotColor.copy(alpha = alpha),
                    radius = radius + (if (isActiveVoice) smoothLevel * 2.5f else 0f),
                    center = Offset(baseX + driftX, baseY + driftY),
                )
            }

            // Gentle top & bottom vignette scrims so floating HUD text is always crisp
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to VoidCanvas.copy(alpha = 0.62f),
                    0.18f to Color.Transparent,
                    0.56f to Color.Transparent,
                    0.78f to VoidCanvas.copy(alpha = 0.64f),
                    1.0f to VoidCanvas.copy(alpha = 0.94f),
                ),
            )
        }
    }
}
