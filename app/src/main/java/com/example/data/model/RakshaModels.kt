package com.example.data.model

enum class AssistantTab {
    CORE,
    HISTORY,
    TOOLS,
    SETTINGS,
}

enum class AssistantPhase {
    IDLE,
    LISTENING,
    THINKING,
    EXECUTING,
    SPEAKING,
    ACTION_DONE,
    ERROR,
}

enum class PersonaStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val promptGuidance: String,
) {
    WARM_FRIEND(
        id = "warm_friend",
        title = "Warm Friend",
        subtitle = "Cheerful, caring, smooth everyday companion",
        promptGuidance = "Speak warmly like a supportive, super-smart best friend. Natural, uplifting, conversational, and calm."
    ),
    JARVIS_EXECUTIVE(
        id = "jarvis_executive",
        title = "Executive HUD",
        subtitle = "Crisp, poised, ultra-sharp assistant precision",
        promptGuidance = "Speak with poised, polite precision like a refined futuristic AI steward—efficient, composed, reassuring, and brilliant."
    ),
    STUDY_TUTOR(
        id = "study_tutor",
        title = "Knowledge Guide",
        subtitle = "Deep, clear explanations for any topic",
        promptGuidance = "Act as a friendly master teacher with encyclopedic knowledge. Break down complex ideas clearly, step by step, with crisp examples."
    ),
    HINGLISH_COMPANION(
        id = "hinglish",
        title = "Hinglish Buddy",
        subtitle = "Natural mix of friendly English & Hindi",
        promptGuidance = "Reply in natural, friendly Hinglish (English mixed gently with Roman Hindi words like 'bilkul', 'kar diya', 'bataiye', 'chalo') when natural, keeping spoken words easy for TTS."
    );

    companion object {
        fun fromId(id: String): PersonaStyle = entries.firstOrNull { it.id == id } ?: WARM_FRIEND
    }
}

enum class VoiceLanguageOption(
    val tag: String,
    val label: String,
    val promptHint: String,
) {
    ENGLISH_INDIA("en-IN", "English (India)", "Respond in clear, natural English."),
    ENGLISH_US("en-US", "English (US)", "Respond in clear, natural American English."),
    HINDI("hi-IN", "Hindi (हिन्दी)", "Respond in natural, polite Hindi."),
    AUTO("auto", "Auto Match", "Match the language of the user's message.");

    companion object {
        fun fromTag(tag: String): VoiceLanguageOption = entries.firstOrNull { it.tag == tag } ?: ENGLISH_INDIA
    }
}

enum class RakshaActionType(val wireName: String, val displayLabel: String) {
    NONE("none", "Conversation"),
    OPEN_APP("open_app", "Open App"),
    DIAL_NUMBER("dial_number", "Dial Call"),
    SEND_SMS("send_sms", "Draft SMS"),
    SET_ALARM("set_alarm", "Set Alarm"),
    SET_TIMER("set_timer", "Set Timer"),
    TOGGLE_FLASHLIGHT("toggle_flashlight", "Flashlight"),
    WEB_SEARCH("web_search", "Web Search"),
    OPEN_URL("open_url", "Open Link"),
    OPEN_MAPS("open_maps", "Maps"),
    PLAY_MEDIA("play_media", "Play Media"),
    OPEN_CAMERA("open_camera", "Camera"),
    CREATE_CALENDAR_EVENT("create_calendar_event", "Calendar Event"),
    OPEN_SETTINGS("open_settings", "Device Settings"),
    ADJUST_VOLUME("adjust_volume", "Volume"),
    DEVICE_STATUS("device_status", "Device Status"),
    COPY_CLIPBOARD("copy_clipboard", "Copy Text"),
    SHARE_TEXT("share_text", "Share"),
    SAVE_NOTE("save_note", "Save Note");

    companion object {
        fun fromWireName(raw: String?): RakshaActionType {
            val normalized = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.wireName == normalized } ?: NONE
        }
    }
}

data class RakshaCommandPlan(
    val spokenReply: String,
    val displayReply: String,
    val action: RakshaActionType = RakshaActionType.NONE,
    val target: String = "",
    val secondary: String = "",
    val numericValue: Int? = null,
    val numericValue2: Int? = null,
    val mood: String = "friendly",
)

data class DeviceActionResult(
    val actionType: RakshaActionType,
    val success: Boolean,
    val summary: String,
    val extraContext: String = "",
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val networkLabel: String = "Offline",
    val mediaVolumePercent: Int = 0,
    val isFlashlightOn: Boolean = false,
    val localTime: String = "",
    val localDate: String = "",
    val deviceModel: String = "",
)

data class VoiceProfile(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isLikelyFemale: Boolean,
    val isNetworkEnhanced: Boolean,
    val qualityScore: Int,
)

enum class CuteVoicePreset(
    val voiceId: String,
    val displayName: String,
    val styleTag: String,
    val description: String,
) {
    LEDA(
        voiceId = "Leda",
        displayName = "Leda",
        styleTag = "Cute & Sweet",
        description = "Youthful, cheerful, adorable natural female voice",
    ),
    AOEDE(
        voiceId = "Aoede",
        displayName = "Aoede",
        styleTag = "Warm & Melodic",
        description = "Soft, breezy, friendly best-friend voice",
    ),
    ZEPHYR(
        voiceId = "Zephyr",
        displayName = "Zephyr",
        styleTag = "Bright & Lively",
        description = "Crystal-clear, sparkling, expressive female voice",
    ),
    SULAFAT(
        voiceId = "Sulafat",
        displayName = "Sulafat",
        styleTag = "Soft & Cozy",
        description = "Gentle, soothing, comforting warm tone",
    ),
    KORE(
        voiceId = "Kore",
        displayName = "Kore",
        styleTag = "Smooth & Poised",
        description = "Calm, silky, confident assistant voice",
    );

    companion object {
        fun fromId(id: String): CuteVoicePreset =
            entries.firstOrNull { it.voiceId.equals(id, ignoreCase = true) } ?: LEDA
    }
}

data class RakshaSettings(
    val persona: PersonaStyle = PersonaStyle.WARM_FRIEND,
    val language: VoiceLanguageOption = VoiceLanguageOption.ENGLISH_INDIA,
    val useRealisticCloudVoice: Boolean = true,
    val cloudVoiceName: String = CuteVoicePreset.LEDA.voiceId,
    val preferredVoiceName: String = "",
    val voicePitch: Float = 1.12f,
    val voiceRate: Float = 0.96f,
    val handsFreeLoop: Boolean = true,
    val spokenGreetingEnabled: Boolean = true,
)

data class QuickCommandItem(
    val label: String,
    val command: String,
    val iconKey: String,
)
