package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.QuickNoteEntity
import com.example.data.model.DeviceTelemetry
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.HudCardSurface
import com.example.ui.theme.HudOutline
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.VoidCanvas

private data class ControlTileData(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isActive: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun ToolsScreen(
    telemetry: DeviceTelemetry,
    notes: List<QuickNoteEntity>,
    onToggleFlashlight: () -> Unit,
    onOpenSettings: (String) -> Unit,
    onRunCommand: (String) -> Unit,
    onAddNote: (title: String, body: String) -> Unit,
    onTogglePinNote: (QuickNoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddNoteDialog by remember { mutableStateOf(false) }

    val controls = listOf(
        ControlTileData(
            id = "torch",
            title = "Flashlight",
            subtitle = if (telemetry.isFlashlightOn) "ON" else "OFF",
            icon = if (telemetry.isFlashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            isActive = telemetry.isFlashlightOn,
            onClick = onToggleFlashlight,
        ),
        ControlTileData(
            id = "wifi",
            title = "Wi-Fi",
            subtitle = telemetry.networkLabel,
            icon = Icons.Rounded.Wifi,
            isActive = telemetry.networkLabel == "Wi-Fi",
            onClick = { onOpenSettings("wifi") },
        ),
        ControlTileData(
            id = "bluetooth",
            title = "Bluetooth",
            subtitle = "Connections",
            icon = Icons.Rounded.Bluetooth,
            onClick = { onOpenSettings("bluetooth") },
        ),
        ControlTileData(
            id = "sound",
            title = "Sound",
            subtitle = "Vol ${telemetry.mediaVolumePercent}%",
            icon = Icons.Rounded.VolumeUp,
            onClick = { onOpenSettings("sound") },
        ),
        ControlTileData(
            id = "display",
            title = "Display",
            subtitle = "Brightness",
            icon = Icons.Rounded.Brightness6,
            onClick = { onOpenSettings("display") },
        ),
        ControlTileData(
            id = "battery",
            title = "Battery",
            subtitle = "${telemetry.batteryPercent}%",
            icon = Icons.Rounded.BatterySaver,
            onClick = { onOpenSettings("battery") },
        ),
        ControlTileData(
            id = "camera",
            title = "Camera",
            subtitle = "Launch",
            icon = Icons.Rounded.CameraAlt,
            onClick = { onRunCommand("Open camera") },
        ),
        ControlTileData(
            id = "maps",
            title = "Maps",
            subtitle = "Navigate",
            icon = Icons.Rounded.Map,
            onClick = { onRunCommand("Open maps") },
        ),
        ControlTileData(
            id = "alarm",
            title = "Clock",
            subtitle = "Alarms",
            icon = Icons.Rounded.Alarm,
            onClick = { onRunCommand("Open clock") },
        ),
    )

    Scaffold(
        containerColor = VoidCanvas,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddNoteDialog = true },
                containerColor = ArcCyan,
                contentColor = VoidCanvas,
                modifier = Modifier.testTag("add_note_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.tools_add_note))
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = stringResource(R.string.tools_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                // Live Telemetry Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = HudCardSurface,
                        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = telemetry.deviceModel.ifBlank { "Android Device" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${telemetry.localDate} • ${telemetry.localTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${telemetry.batteryPercent}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = EmeraldPulse,
                                )
                                Text(
                                    text = if (telemetry.isCharging) "CHARGING" else "BATTERY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.tools_quick_controls),
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateMuted,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                // 3-column grid of device controls
                items(controls.chunked(3)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { tile ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (tile.isActive) ArcCyanContainer else HudCardSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (tile.isActive) ArcCyan.copy(alpha = 0.7f) else HudOutline.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = tile.onClick)
                                    .testTag("tool_tile_${tile.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (tile.isActive) ArcCyan.copy(alpha = 0.2f)
                                                else Color.White.copy(alpha = 0.05f)
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = tile.icon,
                                            contentDescription = tile.title,
                                            tint = if (tile.isActive) ArcCyan else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (tile.isActive) ArcCyan else SlateMuted,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tools_notes_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateMuted,
                    )
                }

                if (notes.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = HudCardSurface.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, HudOutline.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.tools_notes_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = HudCardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (note.isPinned) IrisViolet.copy(alpha = 0.6f) else HudOutline.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { onTogglePinNote(note) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pin note",
                                            tint = if (note.isPinned) IrisViolet else SlateMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (note.body.isNotBlank()) {
                                    Text(
                                        text = note.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateMuted,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    IconButton(onClick = { onCopyText("${note.title}\n${note.body}".trim()) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy),
                                            tint = SlateMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(onClick = { onShareText("${note.title}\n${note.body}".trim()) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = stringResource(R.string.cd_share),
                                            tint = ArcCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = SlateMuted,
                                            modifier = Modifier.size(18.dp),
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

    if (showAddNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text(stringResource(R.string.tools_add_note)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.note_title_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(stringResource(R.string.note_body_hint)) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddNote(title, body)
                        showAddNoteDialog = false
                    },
                    enabled = title.isNotBlank() || body.isNotBlank(),
                ) {
                    Text(stringResource(R.string.action_save), color = ArcCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}
