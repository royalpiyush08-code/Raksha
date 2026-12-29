package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.actions.MobileActionExecutor
import com.example.ai.RakshaAiService
import com.example.data.local.ConversationMessageEntity
import com.example.data.local.QuickNoteEntity
import com.example.data.local.RakshaDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.AssistantPhase
import com.example.data.model.DeviceActionResult
import com.example.data.model.DeviceTelemetry
import com.example.data.model.PersonaStyle
import com.example.data.model.QuickCommandItem
import com.example.data.model.RakshaActionType
import com.example.data.model.RakshaSettings
import com.example.data.model.VoiceLanguageOption
import com.example.data.model.VoiceProfile
import com.example.voice.RakshaVoiceEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "RakshaViewModel"
private const val GREETING_UTTERANCE_ID = "raksha_greeting"
private const val PREVIEW_UTTERANCE_ID = "raksha_preview"

data class RakshaUiState(
    val phase: AssistantPhase = AssistantPhase.IDLE,
    val statusCaption: String = "Tap orb or speak anytime",
    val lastUserText: String = "",
    val lastReplyText: String = "",
    val lastActionResult: DeviceActionResult? = null,
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null,
    val hasMicPermission: Boolean = false,
    val isSpeechAvailable: Boolean = true,
)

class RakshaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = RakshaDatabase.getInstance(application).rakshaDao()
    private val settingsStore = SettingsDataStore(application)
    private val aiService = RakshaAiService()

    private val actionExecutor = MobileActionExecutor(
        context = application,
        onSaveNote = { title, body ->
            dao.insertNote(QuickNoteEntity(title = title, body = body))
        },
    )

    private var shouldAutoResumeListeningAfterReply = false
    private var hasPlayedGreeting = false

    val settings: StateFlow<RakshaSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RakshaSettings(),
    )

    val messages: StateFlow<List<ConversationMessageEntity>> = dao.observeMessages().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val notes: StateFlow<List<QuickNoteEntity>> = dao.observeNotes().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _uiState = MutableStateFlow(RakshaUiState())
    val uiState: StateFlow<RakshaUiState> = _uiState.asStateFlow()

    private val voiceEngine = RakshaVoiceEngine(
        context = application,
        scope = viewModelScope,
        onSpeechResult = { transcript ->
            processCommand(transcript, triggeredByVoice = true)
        },
        onSpeechError = { err ->
            shouldAutoResumeListeningAfterReply = false
            _uiState.value = _uiState.value.copy(
                phase = AssistantPhase.IDLE,
                statusCaption = err,
            )
        },
        onSpeakingFinished = { utteranceId ->
            handleSpeakingFinished(utteranceId)
        },
    )

    val audioLevel: StateFlow<Float> = voiceEngine.audioLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val availableVoices: StateFlow<List<VoiceProfile>> = voiceEngine.availableVoices
    val activeVoiceName: StateFlow<String> = voiceEngine.activeVoiceName

    val quickCommands: List<QuickCommandItem> = listOf(
        QuickCommandItem("Hi Raksha", "Hi Raksha, kaise ho? Aaj kya baatein karein?", "spark"),
        QuickCommandItem("Cute joke", "Tell me one short cute funny joke", "spark"),
        QuickCommandItem("Flashlight", "Toggle flashlight", "flashlight"),
        QuickCommandItem("Battery", "Battery status", "battery"),
        QuickCommandItem("Open YouTube", "Open YouTube", "play"),
        QuickCommandItem("5 min timer", "Set a 5 minute timer", "timer"),
        QuickCommandItem("Open Camera", "Open camera", "camera"),
    )

    init {
        _uiState.value = _uiState.value.copy(
            isSpeechAvailable = voiceEngine.isSpeechRecognitionAvailable(),
            telemetry = actionExecutor.readTelemetry(),
        )

        // Sync saved voice preferences into TTS engine reactively
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                voiceEngine.refreshAvailableVoices(s.language.tag)
                voiceEngine.applyVoiceSettings(
                    preferredVoiceName = s.preferredVoiceName,
                    localeTag = s.language.tag,
                    pitch = s.voicePitch,
                    rate = s.voiceRate,
                    useCloudVoice = s.useRealisticCloudVoice,
                    cloudVoiceName = s.cloudVoiceName,
                    persona = s.persona,
                )
            }
        }

        // Keep device telemetry fresh on HUD
        viewModelScope.launch {
            while (isActive) {
                _uiState.value = _uiState.value.copy(
                    telemetry = actionExecutor.readTelemetry(),
                )
                delay(15_000L)
            }
        }
    }

    fun onMicPermissionChanged(granted: Boolean) {
        _uiState.value = _uiState.value.copy(hasMicPermission = granted)
    }

    fun maybeSpeakGreeting() {
        if (hasPlayedGreeting) return
        hasPlayedGreeting = true
        viewModelScope.launch {
            delay(850L)
            val s = settings.value
            if (s.spokenGreetingEnabled && _uiState.value.phase == AssistantPhase.IDLE) {
                val greeting = when (s.persona) {
                    PersonaStyle.HINGLISH_COMPANION ->
                        "Hey there! Main Raksha hoon. Boliye, aaj kya help karoon?"
                    PersonaStyle.JARVIS_EXECUTIVE ->
                        "Raksha online. All mobile systems are ready. How may I assist you?"
                    PersonaStyle.STUDY_TUTOR ->
                        "Hello! I'm Raksha, ready to help you learn anything or manage your phone."
                    PersonaStyle.WARM_FRIEND ->
                        "Hi there! I'm Raksha. So good to hear you — what can we do together today?"
                }
                _uiState.value = _uiState.value.copy(
                    phase = AssistantPhase.SPEAKING,
                    statusCaption = "Raksha is greeting you…",
                    lastReplyText = greeting,
                )
                shouldAutoResumeListeningAfterReply = false
                voiceEngine.speak(greeting, GREETING_UTTERANCE_ID)
            }
        }
    }

    fun onOrbClicked() {
        when (_uiState.value.phase) {
            AssistantPhase.LISTENING -> stopListening()
            AssistantPhase.SPEAKING -> stopSpeaking()
            AssistantPhase.THINKING, AssistantPhase.EXECUTING -> Unit
            else -> startListening()
        }
    }

    fun startListening() {
        if (!_uiState.value.hasMicPermission) {
            _uiState.value = _uiState.value.copy(
                phase = AssistantPhase.IDLE,
                statusCaption = "Grant mic access or type below",
            )
            return
        }
        shouldAutoResumeListeningAfterReply = false
        _uiState.value = _uiState.value.copy(
            phase = AssistantPhase.LISTENING,
            statusCaption = "Listening to you…",
            errorMessage = null,
        )
        voiceEngine.startListening(settings.value.language)
    }

    fun stopListening() {
        shouldAutoResumeListeningAfterReply = false
        voiceEngine.stopListening()
        if (_uiState.value.phase == AssistantPhase.LISTENING) {
            _uiState.value = _uiState.value.copy(
                phase = AssistantPhase.IDLE,
                statusCaption = "Tap orb or speak anytime",
            )
        }
    }

    fun stopSpeaking() {
        shouldAutoResumeListeningAfterReply = false
        voiceEngine.stopSpeaking()
        _uiState.value = _uiState.value.copy(
            phase = AssistantPhase.IDLE,
            statusCaption = "Tap orb or speak anytime",
        )
    }

    fun retryLastFailedCommand() {
        val last = _uiState.value.lastFailedPrompt ?: return
        processCommand(last, triggeredByVoice = false)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(
            errorMessage = null,
            phase = if (_uiState.value.phase == AssistantPhase.ERROR) AssistantPhase.IDLE else _uiState.value.phase,
            statusCaption = "Tap orb or speak anytime",
        )
    }

    fun submitTextCommand(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        processCommand(trimmed, triggeredByVoice = false)
    }

    private fun processCommand(userPrompt: String, triggeredByVoice: Boolean) {
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                phase = AssistantPhase.THINKING,
                statusCaption = "Thinking…",
                lastUserText = userPrompt,
                errorMessage = null,
                lastFailedPrompt = null,
            )

            dao.insertMessage(
                ConversationMessageEntity(
                    role = "user",
                    text = userPrompt,
                )
            )

            try {
                val telemetry = actionExecutor.readTelemetry()
                val currentSettings = settings.value
                val plan = aiService.processCommand(
                    userPrompt = userPrompt,
                    persona = currentSettings.persona,
                    language = currentSettings.language,
                    telemetry = telemetry,
                    onPartialText = { streamed ->
                        _uiState.value = _uiState.value.copy(
                            lastReplyText = streamed.replace(Regex("[*_`#]+"), ""),
                        )
                    },
                )

                var actionResult: DeviceActionResult? = null
                if (plan.action != RakshaActionType.NONE) {
                    _uiState.value = _uiState.value.copy(
                        phase = AssistantPhase.EXECUTING,
                        statusCaption = "Running ${plan.action.displayLabel}…",
                    )
                    actionResult = actionExecutor.execute(plan)
                }

                val updatedTelemetry = actionExecutor.readTelemetry()

                val finalSpoken = when {
                    actionResult != null && !actionResult.success -> actionResult.summary
                    else -> plan.spokenReply
                }

                val finalDisplay = when {
                    actionResult != null && !actionResult.success -> "${plan.displayReply}\n\nNote: ${actionResult.summary}"
                    else -> plan.displayReply
                }

                dao.insertMessage(
                    ConversationMessageEntity(
                        role = "raksha",
                        text = finalDisplay,
                        spokenText = finalSpoken,
                        actionType = plan.action.wireName,
                        actionSummary = actionResult?.summary.orEmpty(),
                        actionSuccess = actionResult?.success ?: true,
                        mood = plan.mood,
                    )
                )

                val launchedExternalApp = actionResult?.actionType in setOf(
                    RakshaActionType.OPEN_APP,
                    RakshaActionType.DIAL_NUMBER,
                    RakshaActionType.SEND_SMS,
                    RakshaActionType.SET_ALARM,
                    RakshaActionType.SET_TIMER,
                    RakshaActionType.WEB_SEARCH,
                    RakshaActionType.OPEN_URL,
                    RakshaActionType.OPEN_MAPS,
                    RakshaActionType.PLAY_MEDIA,
                    RakshaActionType.OPEN_CAMERA,
                    RakshaActionType.CREATE_CALENDAR_EVENT,
                    RakshaActionType.OPEN_SETTINGS,
                    RakshaActionType.SHARE_TEXT,
                ) && actionResult?.success == true

                shouldAutoResumeListeningAfterReply = triggeredByVoice &&
                    currentSettings.handsFreeLoop &&
                    _uiState.value.hasMicPermission &&
                    !launchedExternalApp

                _uiState.value = _uiState.value.copy(
                    phase = AssistantPhase.SPEAKING,
                    statusCaption = if (actionResult != null && actionResult.summary.isNotBlank()) {
                        actionResult.summary
                    } else {
                        "Raksha is speaking…"
                    },
                    lastReplyText = finalDisplay,
                    lastActionResult = actionResult?.takeIf { it.summary.isNotBlank() },
                    telemetry = updatedTelemetry,
                )

                voiceEngine.speak(finalSpoken)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                shouldAutoResumeListeningAfterReply = false
                _uiState.value = _uiState.value.copy(
                    phase = AssistantPhase.ERROR,
                    statusCaption = "Connection timed out",
                    errorMessage = "Raksha timed out while reaching Gemini. Check your connection and retry.",
                    lastFailedPrompt = userPrompt,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val rootCause = e.cause?.let { "${it::class.simpleName}: ${it.message.orEmpty()}" }
                Log.e(TAG, "AI processing failed (${e::class.simpleName}; cause=$rootCause)", e)
                shouldAutoResumeListeningAfterReply = false
                val causeDetail = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                val primaryDetail = e.localizedMessage?.takeIf { it.isNotBlank() }
                val msg = when {
                    primaryDetail?.contains("Default FirebaseApp is not initialized", ignoreCase = true) == true ||
                        causeDetail?.contains("Default FirebaseApp is not initialized", ignoreCase = true) == true ->
                        "Firebase config (google-services.json) is missing in this APK build. Rebuild with app/google-services.json included."
                    causeDetail != null && (primaryDetail == null || primaryDetail == "Something unexpected happened.") ->
                        causeDetail
                    primaryDetail != null -> primaryDetail
                    else -> "Could not reach Gemini right now."
                }
                _uiState.value = _uiState.value.copy(
                    phase = AssistantPhase.ERROR,
                    statusCaption = "Something went wrong",
                    errorMessage = msg,
                    lastFailedPrompt = userPrompt,
                )
            }
        }
    }

    private fun handleSpeakingFinished(utteranceId: String) {
        if (utteranceId == PREVIEW_UTTERANCE_ID) {
            _uiState.value = _uiState.value.copy(
                phase = AssistantPhase.IDLE,
                statusCaption = "Tap orb or speak anytime",
            )
            return
        }

        val shouldContinue = shouldAutoResumeListeningAfterReply &&
            settings.value.handsFreeLoop &&
            _uiState.value.hasMicPermission

        shouldAutoResumeListeningAfterReply = false

        if (shouldContinue) {
            viewModelScope.launch {
                delay(320L)
                startListening()
            }
        } else {
            val doneCaption = if (_uiState.value.lastActionResult != null && utteranceId != GREETING_UTTERANCE_ID) {
                _uiState.value.lastActionResult?.summary ?: "Done"
            } else {
                "Tap orb or speak anytime"
            }
            _uiState.value = _uiState.value.copy(
                phase = if (_uiState.value.lastActionResult != null && utteranceId != GREETING_UTTERANCE_ID) {
                    AssistantPhase.ACTION_DONE
                } else {
                    AssistantPhase.IDLE
                },
                statusCaption = doneCaption,
            )
        }
    }

    fun speakMessage(text: String) {
        shouldAutoResumeListeningAfterReply = false
        _uiState.value = _uiState.value.copy(
            phase = AssistantPhase.SPEAKING,
            statusCaption = "Raksha is speaking…",
        )
        voiceEngine.speak(text, PREVIEW_UTTERANCE_ID)
    }

    fun testVoice() {
        val s = settings.value
        val sample = when (s.language) {
            VoiceLanguageOption.HINDI -> "Namaste! Main Raksha hoon. Aapki awaaz aur kaam dono ke liye main hamesha ready hoon."
            else -> "Hi! I'm Raksha, your friendly AI assistant. My voice is tuned smooth and clear — ready to help with anything on your phone."
        }
        speakMessage(sample)
    }

    // Direct Mobile Controls (Tools Screen)
    fun toggleFlashlightDirect() {
        val res = actionExecutor.toggleFlashlight("toggle")
        _uiState.value = _uiState.value.copy(
            telemetry = actionExecutor.readTelemetry(),
            lastActionResult = res,
            statusCaption = res.summary,
        )
    }

    fun openSettingsDirect(section: String) {
        val res = actionExecutor.openSettings(section)
        _uiState.value = _uiState.value.copy(lastActionResult = res, statusCaption = res.summary)
    }

    fun copyTextDirect(text: String) {
        val res = actionExecutor.copyToClipboard(text)
        _uiState.value = _uiState.value.copy(lastActionResult = res, statusCaption = res.summary)
    }

    fun shareTextDirect(text: String) {
        val res = actionExecutor.shareText(text)
        _uiState.value = _uiState.value.copy(lastActionResult = res, statusCaption = res.summary)
    }

    // Notes management
    fun addNote(title: String, body: String) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            dao.insertNote(
                QuickNoteEntity(
                    title = title.trim().ifBlank { "Quick Note" },
                    body = body.trim(),
                )
            )
        }
    }

    fun togglePinNote(note: QuickNoteEntity) {
        viewModelScope.launch { dao.setNotePinned(note.id, !note.isPinned) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { dao.deleteNote(id) }
    }

    // History management
    fun clearHistory() {
        viewModelScope.launch {
            dao.clearAllMessages()
            aiService.clearSessionMemory()
            _uiState.value = _uiState.value.copy(
                lastUserText = "",
                lastReplyText = "",
                lastActionResult = null,
            )
        }
    }

    fun deleteHistoryMessage(id: Long) {
        viewModelScope.launch { dao.deleteMessage(id) }
    }

    // Settings updates
    fun setPersona(persona: PersonaStyle) {
        viewModelScope.launch { settingsStore.updatePersona(persona) }
    }

    fun setLanguage(language: VoiceLanguageOption) {
        viewModelScope.launch { settingsStore.updateLanguage(language) }
    }

    fun setUseRealisticCloudVoice(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateUseCloudVoice(enabled) }
    }

    fun setCloudVoiceName(voiceName: String) {
        viewModelScope.launch { settingsStore.updateCloudVoiceName(voiceName) }
    }

    fun setPreferredVoice(voiceName: String) {
        viewModelScope.launch { settingsStore.updatePreferredVoice(voiceName) }
    }

    fun setVoicePitch(pitch: Float) {
        viewModelScope.launch { settingsStore.updatePitch(pitch) }
    }

    fun setVoiceRate(rate: Float) {
        viewModelScope.launch { settingsStore.updateRate(rate) }
    }

    fun setHandsFreeLoop(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateHandsFree(enabled) }
    }

    fun setSpokenGreeting(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateSpokenGreeting(enabled) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
