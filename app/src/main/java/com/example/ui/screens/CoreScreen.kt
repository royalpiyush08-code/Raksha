package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssistantPhase
import com.example.data.model.DeviceActionResult
import com.example.data.model.QuickCommandItem
import com.example.data.model.RakshaSettings
import com.example.ui.components.RakshaCharacterStage
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.HudCardSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.VoidCanvas
import com.example.ui.theme.WarmRoseAura
import com.example.viewmodel.RakshaUiState

@Composable
fun CoreScreen(
    uiState: RakshaUiState,
    settings: RakshaSettings,
    audioLevel: Float,
    partialTranscript: String,
    quickCommands: List<QuickCommandItem>,
    onOrbClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onToggleHandsFree: (Boolean) -> Unit,
    onSpeakReply: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var typedInput by rememberSaveable { mutableStateOf("") }

    Box(modifier = modifier.fillMaxSize().background(VoidCanvas)) {
        // FULL-SCREEN animated 2D Indian girl character canvas
        RakshaCharacterStage(
            phase = uiState.phase,
            audioLevel = audioLevel,
            contentDescriptionText = stringResource(R.string.cd_raksha_orb),
            onClick = {
                if (!uiState.hasMicPermission && uiState.phase != AssistantPhase.SPEAKING) {
                    onRequestMicPermission()
                } else {
                    onOrbClick()
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("raksha_orb"),
        )

        // Floating minimal top HUD overlay (respects camera notch / status bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = VoidCanvas.copy(alpha = 0.56f),
                border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.55f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when (uiState.phase) {
                                    AssistantPhase.ERROR -> CoralError
                                    AssistantPhase.SPEAKING -> WarmRoseAura
                                    AssistantPhase.THINKING, AssistantPhase.EXECUTING -> IrisViolet
                                    AssistantPhase.ACTION_DONE -> EmeraldPulse
                                    else -> ArcCyan
                                }
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = uiState.telemetry.localTime.ifBlank { "LIVE" },
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VoidCanvas.copy(alpha = 0.56f),
                    border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (uiState.telemetry.isCharging) {
                                Icons.Rounded.BatteryChargingFull
                            } else {
                                Icons.Rounded.BatteryStd
                            },
                            contentDescription = "Battery",
                            tint = if (uiState.telemetry.batteryPercent <= 20) CoralError else EmeraldPulse,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${uiState.telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    onClick = { onToggleHandsFree(!settings.handsFreeLoop) },
                    shape = RoundedCornerShape(50),
                    color = if (settings.handsFreeLoop) ArcCyanContainer.copy(alpha = 0.78f) else VoidCanvas.copy(alpha = 0.56f),
                    border = BorderStroke(
                        1.dp,
                        if (settings.handsFreeLoop) ArcCyan.copy(alpha = 0.7f) else HudOutline.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.testTag("hands_free_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = stringResource(R.string.hands_free_label),
                            tint = if (settings.handsFreeLoop) ArcCyan else SlateMuted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (settings.handsFreeLoop) "AUTO" else "TAP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.handsFreeLoop) ArcCyan else SlateMuted,
                        )
                    }
                }
            }
        }

        // Floating translucent lower-third conversation + command HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Compact animated status pill with mini equalizer
            Surface(
                shape = RoundedCornerShape(50),
                color = VoidCanvas.copy(alpha = 0.62f),
                border = BorderStroke(
                    1.dp,
                    when (uiState.phase) {
                        AssistantPhase.SPEAKING -> WarmRoseAura.copy(alpha = 0.65f)
                        AssistantPhase.LISTENING -> ArcCyan.copy(alpha = 0.65f)
                        AssistantPhase.THINKING, AssistantPhase.EXECUTING -> IrisViolet.copy(alpha = 0.65f)
                        AssistantPhase.ACTION_DONE -> EmeraldPulse.copy(alpha = 0.65f)
                        AssistantPhase.ERROR -> CoralError.copy(alpha = 0.65f)
                        AssistantPhase.IDLE -> HudOutline.copy(alpha = 0.55f)
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.phase == AssistantPhase.SPEAKING || uiState.phase == AssistantPhase.LISTENING) {
                        VoiceWaveBars(
                            level = audioLevel,
                            color = if (uiState.phase == AssistantPhase.SPEAKING) WarmRoseAura else ArcCyan,
                        )
                    }
                    Text(
                        text = when {
                            partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                            else -> uiState.statusCaption
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = when (uiState.phase) {
                            AssistantPhase.SPEAKING -> WarmRoseAura
                            AssistantPhase.LISTENING -> ArcCyan
                            AssistantPhase.THINKING, AssistantPhase.EXECUTING -> IrisViolet
                            AssistantPhase.ACTION_DONE -> EmeraldPulse
                            AssistantPhase.ERROR -> CoralError
                            AssistantPhase.IDLE -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Mic permission prompt (compact floating pill card)
            AnimatedVisibility(visible = !uiState.hasMicPermission) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HudCardSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = ArcCyan,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Allow mic to talk hands-free with Raksha",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = onRequestMicPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcCyan,
                                contentColor = VoidCanvas,
                            ),
                            modifier = Modifier.testTag("grant_mic_button"),
                        ) {
                            Text(stringResource(R.string.mic_permission_grant), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Real AI error banner with Retry
            AnimatedVisibility(
                visible = uiState.errorMessage != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut(),
            ) {
                uiState.errorMessage?.let { errText ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = CoralError, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (uiState.lastFailedPrompt != null) {
                                TextButton(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("retry_command_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, Modifier.size(15.dp), tint = ArcCyan)
                                }
                            }
                            IconButton(onClick = onDismissError) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.action_dismiss), tint = SlateMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Latest conversation glass bubble (compact so full-screen 2D Raksha shines!)
            if (uiState.lastReplyText.isNotBlank()) {
                FloatingExchangeBubble(
                    replyText = uiState.lastReplyText,
                    actionResult = uiState.lastActionResult,
                    isSpeaking = uiState.phase == AssistantPhase.SPEAKING,
                    onSpeak = { onSpeakReply(uiState.lastReplyText) },
                    onCopy = { onCopyText(uiState.lastReplyText) },
                )
                Spacer(Modifier.height(8.dp))
            }

            // Quick chat & action pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickCommands.forEach { item ->
                    QuickCommandChip(
                        item = item,
                        onClick = { onSubmitCommand(item.command) },
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Translucent bottom voice + text input capsule
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = HudCardSurface.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.72f)),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.input_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            cursorColor = WarmRoseAura,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (typedInput.isNotBlank()) {
                                    onSubmitCommand(typedInput)
                                    typedInput = ""
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_input"),
                    )

                    Spacer(Modifier.width(4.dp))

                    if (typedInput.isNotBlank()) {
                        FilledIconButton(
                            onClick = {
                                onSubmitCommand(typedInput)
                                typedInput = ""
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = WarmRoseAura,
                                contentColor = VoidCanvas,
                            ),
                            modifier = Modifier.testTag("send_command_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.cd_send_button),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        val isBusy = uiState.phase == AssistantPhase.LISTENING || uiState.phase == AssistantPhase.SPEAKING
                        FilledIconButton(
                            onClick = {
                                if (!uiState.hasMicPermission && !isBusy) {
                                    onRequestMicPermission()
                                } else {
                                    onOrbClick()
                                }
                            },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isBusy) WarmRoseAura else ArcCyan,
                                contentColor = VoidCanvas,
                            ),
                            modifier = Modifier.testTag("mic_action_button"),
                        ) {
                            Icon(
                                imageVector = if (isBusy) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = if (isBusy) {
                                    stringResource(R.string.cd_stop_button)
                                } else {
                                    stringResource(R.string.cd_mic_button)
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWaveBars(level: Float, color: Color) {
    val heights = listOf(0.45f, 0.9f, 0.65f, 1.0f, 0.55f)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        heights.forEach { weight ->
            val targetH by animateDpAsState(
                targetValue = (5f + (level.coerceIn(0.08f, 1f) * 14f * weight)).dp,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 400f),
                label = "eq_bar",
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(targetH)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

@Composable
private fun FloatingExchangeBubble(
    replyText: String,
    actionResult: DeviceActionResult?,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = VoidCanvas.copy(alpha = 0.72f),
        border = BorderStroke(
            1.dp,
            if (isSpeaking) WarmRoseAura.copy(alpha = 0.62f) else HudOutline.copy(alpha = 0.60f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = replyText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                )
                Column {
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier.testTag("replay_voice_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_replay_voice),
                            tint = WarmRoseAura,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy),
                            tint = SlateMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (actionResult != null && actionResult.summary.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    Icon(
                        imageVector = if (actionResult.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (actionResult.success) EmeraldPulse else CoralError,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = actionResult.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (actionResult.success) EmeraldPulse else CoralError,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCommandChip(
    item: QuickCommandItem,
    onClick: () -> Unit,
) {
    val icon: ImageVector = when (item.iconKey) {
        "flashlight" -> Icons.Rounded.FlashlightOn
        "battery" -> Icons.Rounded.Wifi
        "play" -> Icons.Rounded.PlayArrow
        "timer" -> Icons.Rounded.Timer
        "camera" -> Icons.Rounded.CameraAlt
        "note" -> Icons.Rounded.EditNote
        else -> Icons.Rounded.AutoAwesome
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = VoidCanvas.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.6f)),
        modifier = Modifier.testTag("quick_chip_${item.iconKey}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (item.iconKey == "spark") WarmRoseAura else ArcCyan,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
