package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CuteVoicePreset
import com.example.data.model.PersonaStyle
import com.example.data.model.RakshaSettings
import com.example.data.model.VoiceLanguageOption
import com.example.data.model.VoiceProfile
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.HudCardSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IrisVioletContainer
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.VoidCanvas
import com.example.ui.theme.WarmRoseAura
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: RakshaSettings,
    availableVoices: List<VoiceProfile>,
    activeVoiceName: String,
    onSelectPersona: (PersonaStyle) -> Unit,
    onSelectLanguage: (VoiceLanguageOption) -> Unit,
    onToggleCloudVoice: (Boolean) -> Unit,
    onSelectCloudVoice: (String) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onHandsFreeChange: (Boolean) -> Unit,
    onGreetingChange: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidCanvas)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            // Free Gemini AI Logic Badge Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EmeraldContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldPulse,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_ai_badge_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldPulse,
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_badge_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Realistic Cute Neural AI Voice Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (settings.useRealisticCloudVoice) WarmRoseAura.copy(alpha = 0.5f) else HudOutline.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = WarmRoseAura,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Realistic Cute AI Voice",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Natural human-like female voice via Gemini Neural TTS (no robot sound).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted,
                                )
                            }
                            Switch(
                                checked = settings.useRealisticCloudVoice,
                                onCheckedChange = onToggleCloudVoice,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidCanvas,
                                    checkedTrackColor = WarmRoseAura,
                                ),
                                modifier = Modifier.testTag("switch_realistic_voice"),
                            )
                        }

                        if (settings.useRealisticCloudVoice) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Choose Cute Voice Tone",
                                style = MaterialTheme.typography.labelLarge,
                                color = SlateMuted,
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CuteVoicePreset.entries.forEach { preset ->
                                    val selected = settings.cloudVoiceName.equals(preset.voiceId, ignoreCase = true)
                                    Surface(
                                        onClick = { onSelectCloudVoice(preset.voiceId) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) IrisVioletContainer else VoidCanvas.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) WarmRoseAura.copy(alpha = 0.75f) else HudOutline.copy(alpha = 0.45f),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("cute_voice_${preset.voiceId.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Text(
                                                        text = preset.displayName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (selected) WarmRoseAura else MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = if (selected) WarmRoseAura.copy(alpha = 0.2f) else ArcCyanContainer.copy(alpha = 0.5f),
                                                    ) {
                                                        Text(
                                                            text = preset.styleTag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (selected) WarmRoseAura else ArcCyan,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = preset.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = SlateMuted,
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = WarmRoseAura,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onTestVoice,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (settings.useRealisticCloudVoice) WarmRoseAura else ArcCyan,
                                contentColor = VoidCanvas,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_voice_button"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (settings.useRealisticCloudVoice) "Hear Cute AI Voice" else stringResource(R.string.settings_test_voice),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Hands-Free & Greeting Switches
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudCardSurface,
                    border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingSwitchRow(
                            title = stringResource(R.string.settings_hands_free_title),
                            subtitle = stringResource(R.string.settings_hands_free_desc),
                            checked = settings.handsFreeLoop,
                            onCheckedChange = onHandsFreeChange,
                            testTag = "switch_hands_free",
                        )
                        SettingSwitchRow(
                            title = stringResource(R.string.settings_greeting_title),
                            subtitle = stringResource(R.string.settings_greeting_desc),
                            checked = settings.spokenGreetingEnabled,
                            onCheckedChange = onGreetingChange,
                            testTag = "switch_greeting",
                        )
                    }
                }
            }

            // Persona Style Cards
            item {
                Text(
                    text = stringResource(R.string.settings_persona_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateMuted,
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersonaStyle.entries.forEach { persona ->
                        val selected = settings.persona == persona
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) ArcCyanContainer else HudCardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ArcCyan.copy(alpha = 0.7f) else HudOutline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectPersona(persona) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = persona.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) ArcCyan else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = persona.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = ArcCyan,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Language Chips
            item {
                Text(
                    text = stringResource(R.string.settings_language_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateMuted,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VoiceLanguageOption.entries.forEach { option ->
                        FilterChip(
                            selected = settings.language == option,
                            onClick = { onSelectLanguage(option) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ArcCyanContainer,
                                selectedLabelColor = ArcCyan,
                            ),
                        )
                    }
                }
            }

            // Offline Fallback Voice Tuning
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = HudCardSurface,
                    border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = ArcCyan,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Offline Backup Voice Tuning",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (activeVoiceName.isNotBlank()) "Active: $activeVoiceName" else stringResource(R.string.settings_no_voices),
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcCyan,
                        )

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.settings_pitch), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                String.format(Locale.getDefault(), "%.2fx", settings.voicePitch),
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcCyan,
                            )
                        }
                        Slider(
                            value = settings.voicePitch,
                            onValueChange = onPitchChange,
                            valueRange = 0.80f..1.30f,
                            colors = SliderDefaults.colors(
                                thumbColor = ArcCyan,
                                activeTrackColor = ArcCyan,
                            ),
                        )

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.settings_speed), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                String.format(Locale.getDefault(), "%.2fx", settings.voiceRate),
                                style = MaterialTheme.typography.labelMedium,
                                color = IrisViolet,
                            )
                        }
                        Slider(
                            value = settings.voiceRate,
                            onValueChange = onRateChange,
                            valueRange = 0.80f..1.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = IrisViolet,
                                activeTrackColor = IrisViolet,
                            ),
                        )

                        if (availableVoices.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = settings.preferredVoiceName.isBlank(),
                                    onClick = { onSelectVoice("") },
                                    label = { Text("Auto Best Female") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ArcCyanContainer,
                                        selectedLabelColor = ArcCyan,
                                    ),
                                )
                                availableVoices.take(6).forEach { voice ->
                                    FilterChip(
                                        selected = settings.preferredVoiceName == voice.name,
                                        onClick = { onSelectVoice(voice.name) },
                                        label = { Text(voice.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ArcCyanContainer,
                                            selectedLabelColor = ArcCyan,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidCanvas,
                checkedTrackColor = ArcCyan,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
