package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.AssistantTab
import com.example.ui.screens.CoreScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanContainer
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.VoidCanvas
import com.example.viewmodel.RakshaViewModel

private data class NavDestinationItem(
    val tab: AssistantTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavDestinationItem(
        tab = AssistantTab.CORE,
        labelRes = R.string.nav_core,
        selectedIcon = Icons.Rounded.RecordVoiceOver,
        unselectedIcon = Icons.Outlined.RecordVoiceOver,
        testTag = "nav_core",
    ),
    NavDestinationItem(
        tab = AssistantTab.HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history",
    ),
    NavDestinationItem(
        tab = AssistantTab.TOOLS,
        labelRes = R.string.nav_tools,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_tools",
    ),
    NavDestinationItem(
        tab = AssistantTab.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_settings",
    ),
)

@Composable
fun RakshaApp(
    viewModel: RakshaViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val activeVoiceName by viewModel.activeVoiceName.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AssistantTab.CORE) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onMicPermissionChanged(granted)
        if (granted) {
            viewModel.startListening()
        }
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onMicPermissionChanged(granted)
        viewModel.maybeSpeakGreeting()
    }

    // Back button returns from secondary tabs to Core screen
    BackHandler(enabled = currentTab != AssistantTab.CORE) {
        currentTab = AssistantTab.CORE
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 640.dp

        if (isWideScreen) {
            // Desktop / Tablet adaptive layout with NavigationRail
            Scaffold(
                containerColor = VoidCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = DeepNavySurface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ArcCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = ArcCyanContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        RakshaTabContent(
                            currentTab = currentTab,
                            uiState = uiState,
                            settings = settings,
                            messages = messages,
                            notes = notes,
                            audioLevel = audioLevel,
                            partialTranscript = partialTranscript,
                            availableVoices = availableVoices,
                            activeVoiceName = activeVoiceName,
                            viewModel = viewModel,
                            onRequestMicPermission = {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onNavigateCore = { currentTab = AssistantTab.CORE },
                        )
                    }
                }
            }
        } else {
            // Mobile compact layout with bottom NavigationBar
            Scaffold(
                containerColor = VoidCanvas,
                contentWindowInsets = if (currentTab == AssistantTab.CORE) {
                    WindowInsets(0, 0, 0, 0)
                } else {
                    WindowInsets.safeDrawing
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = DeepNavySurface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        navItems.forEach { item ->
                            val selected = currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = item.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ArcCyan,
                                    selectedTextColor = ArcCyan,
                                    indicatorColor = ArcCyanContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    RakshaTabContent(
                        currentTab = currentTab,
                        uiState = uiState,
                        settings = settings,
                        messages = messages,
                        notes = notes,
                        audioLevel = audioLevel,
                        partialTranscript = partialTranscript,
                        availableVoices = availableVoices,
                        activeVoiceName = activeVoiceName,
                        viewModel = viewModel,
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onNavigateCore = { currentTab = AssistantTab.CORE },
                    )
                }
            }
        }
    }
}

@Composable
private fun RakshaTabContent(
    currentTab: AssistantTab,
    uiState: com.example.viewmodel.RakshaUiState,
    settings: com.example.data.model.RakshaSettings,
    messages: List<com.example.data.local.ConversationMessageEntity>,
    notes: List<com.example.data.local.QuickNoteEntity>,
    audioLevel: Float,
    partialTranscript: String,
    availableVoices: List<com.example.data.model.VoiceProfile>,
    activeVoiceName: String,
    viewModel: RakshaViewModel,
    onRequestMicPermission: () -> Unit,
    onNavigateCore: () -> Unit,
) {
    Crossfade(targetState = currentTab, label = "raksha_tabs") { tab ->
        when (tab) {
            AssistantTab.CORE -> CoreScreen(
                uiState = uiState,
                settings = settings,
                audioLevel = audioLevel,
                partialTranscript = partialTranscript,
                quickCommands = viewModel.quickCommands,
                onOrbClick = viewModel::onOrbClicked,
                onRequestMicPermission = onRequestMicPermission,
                onSubmitCommand = viewModel::submitTextCommand,
                onToggleHandsFree = viewModel::setHandsFreeLoop,
                onSpeakReply = viewModel::speakMessage,
                onCopyText = viewModel::copyTextDirect,
                onRetry = viewModel::retryLastFailedCommand,
                onDismissError = viewModel::dismissError,
            )

            AssistantTab.HISTORY -> HistoryScreen(
                messages = messages,
                onSpeakMessage = viewModel::speakMessage,
                onCopyMessage = viewModel::copyTextDirect,
                onDeleteMessage = viewModel::deleteHistoryMessage,
                onClearAll = viewModel::clearHistory,
            )

            AssistantTab.TOOLS -> ToolsScreen(
                telemetry = uiState.telemetry,
                notes = notes,
                onToggleFlashlight = viewModel::toggleFlashlightDirect,
                onOpenSettings = viewModel::openSettingsDirect,
                onRunCommand = { cmd ->
                    viewModel.submitTextCommand(cmd)
                    onNavigateCore()
                },
                onAddNote = viewModel::addNote,
                onTogglePinNote = viewModel::togglePinNote,
                onDeleteNote = viewModel::deleteNote,
                onCopyText = viewModel::copyTextDirect,
                onShareText = viewModel::shareTextDirect,
            )

            AssistantTab.SETTINGS -> SettingsScreen(
                settings = settings,
                availableVoices = availableVoices,
                activeVoiceName = activeVoiceName,
                onSelectPersona = viewModel::setPersona,
                onSelectLanguage = viewModel::setLanguage,
                onToggleCloudVoice = viewModel::setUseRealisticCloudVoice,
                onSelectCloudVoice = viewModel::setCloudVoiceName,
                onSelectVoice = viewModel::setPreferredVoice,
                onPitchChange = viewModel::setVoicePitch,
                onRateChange = viewModel::setVoiceRate,
                onHandsFreeChange = viewModel::setHandsFreeLoop,
                onGreetingChange = viewModel::setSpokenGreeting,
                onTestVoice = viewModel::testVoice,
            )
        }
    }
}
