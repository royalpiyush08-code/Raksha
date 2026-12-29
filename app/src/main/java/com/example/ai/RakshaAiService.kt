package com.example.ai

import android.util.Log
import com.example.data.model.DeviceTelemetry
import com.example.data.model.PersonaStyle
import com.example.data.model.RakshaActionType
import com.example.data.model.RakshaCommandPlan
import com.example.data.model.VoiceLanguageOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "RakshaAiService"
// Ultra-fast primary model for snappy natural voice conversations!
private const val PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL_NAME = "gemini-4-hydrogen"
private const val PRIMARY_TIMEOUT_MS = 15_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class RakshaAiService {
    private val conversationHistory = mutableListOf<Content>()

    private fun buildModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstructionText: String,
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                // Concise replies keep both streaming text and cute neural voice ultra fast!
                maxOutputTokens = 260
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            },
            systemInstruction = content {
                text(systemInstructionText)
            },
        )
    }

    private fun buildFastSystemPrompt(
        persona: PersonaStyle,
        language: VoiceLanguageOption,
        telemetry: DeviceTelemetry,
    ): String = """
        You are RAKSHA, a sweet, cute, friendly, super-smart young Indian girl AI companion who loves chatting warmly and effortlessly.
        Style: ${persona.promptGuidance}
        Language: ${language.promptHint}
        Keep every reply SHORT (1 to 2 natural, warm, lively sentences — maximum 40 words unless the user asks for details).
        Never use markdown symbols (*, #, **, bullets), raw URLs, or emojis, because your reply is spoken aloud smoothly.
        Be expressive, caring, witty, and natural like a real close friend talking face-to-face.
        Device info (only mention if asked): Time ${telemetry.localTime}, Battery ${telemetry.batteryPercent}%${if (telemetry.isCharging) " charging" else ""}, Network ${telemetry.networkLabel}, Vol ${telemetry.mediaVolumePercent}%.
    """.trimIndent()

    /**
     * Zero-latency local shortcut for simple phone commands so chatting stays completely light and instant.
     */
    fun tryInstantDeviceCommand(rawPrompt: String, telemetry: DeviceTelemetry): RakshaCommandPlan? {
        val text = rawPrompt.trim().lowercase()
        return when {
            text.contains("flashlight on") || text.contains("torch on") || text.contains("turn on flash") ->
                RakshaCommandPlan("Done! Turning your flashlight on right now.", "Flashlight turned on.", RakshaActionType.TOGGLE_FLASHLIGHT, target = "on")
            text.contains("flashlight off") || text.contains("torch off") || text.contains("turn off flash") ->
                RakshaCommandPlan("Okay, turning the flashlight off.", "Flashlight turned off.", RakshaActionType.TOGGLE_FLASHLIGHT, target = "off")
            text == "flashlight" || text.contains("toggle flash") || text.contains("toggle torch") ->
                RakshaCommandPlan("Toggling your flashlight now!", "Toggling flashlight.", RakshaActionType.TOGGLE_FLASHLIGHT, target = "toggle")
            text.contains("open camera") || text == "camera" ->
                RakshaCommandPlan("Opening your camera! Smile!", "Opening Camera.", RakshaActionType.OPEN_CAMERA)
            text.contains("open youtube") || text == "youtube" ->
                RakshaCommandPlan("Opening YouTube for you!", "Opening YouTube.", RakshaActionType.OPEN_APP, target = "youtube")
            text.contains("open whatsapp") ->
                RakshaCommandPlan("Opening WhatsApp right now.", "Opening WhatsApp.", RakshaActionType.OPEN_APP, target = "whatsapp")
            text.contains("open maps") || text == "maps" ->
                RakshaCommandPlan("Opening Maps for you!", "Opening Maps.", RakshaActionType.OPEN_MAPS)
            text.contains("open clock") || text.contains("show alarm") ->
                RakshaCommandPlan("Opening your Clock alarms.", "Opening Clock.", RakshaActionType.OPEN_APP, target = "clock")
            text.contains("battery") && text.contains("status") || text == "battery" -> {
                val charge = if (telemetry.isCharging) "and charging" else "on battery"
                val reply = "Your battery is at ${telemetry.batteryPercent} percent $charge, and you're on ${telemetry.networkLabel}."
                RakshaCommandPlan(reply, reply, RakshaActionType.DEVICE_STATUS)
            }
            text.contains("volume up") || text.contains("increase volume") ->
                RakshaCommandPlan("Turning the volume up a bit.", "Raising volume.", RakshaActionType.ADJUST_VOLUME, target = "up")
            text.contains("volume down") || text.contains("decrease volume") || text.contains("lower volume") ->
                RakshaCommandPlan("Lowering the volume for you.", "Lowering volume.", RakshaActionType.ADJUST_VOLUME, target = "down")
            text.contains("mute") && text.contains("volume") ->
                RakshaCommandPlan("Muted your media volume.", "Volume muted.", RakshaActionType.ADJUST_VOLUME, target = "mute")
            text.contains("wifi settings") || text.contains("wi-fi settings") ->
                RakshaCommandPlan("Opening Wi-Fi settings.", "Opening Wi-Fi settings.", RakshaActionType.OPEN_SETTINGS, target = "wifi")
            text.contains("bluetooth settings") ->
                RakshaCommandPlan("Opening Bluetooth settings.", "Opening Bluetooth settings.", RakshaActionType.OPEN_SETTINGS, target = "bluetooth")
            text.startsWith("save a note") || text.startsWith("take a note") -> {
                val noteBody = rawPrompt.trim()
                    .replace(Regex("^(save|take) a note( titled| saying| about)?\\s*", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .ifBlank { "Quick note from Raksha" }
                RakshaCommandPlan("Got it! I saved that note for you.", "Saved note: $noteBody", RakshaActionType.SAVE_NOTE, target = noteBody.take(36), secondary = noteBody)
            }
            Regex("(\\d+)\\s*(min|minute|minutes|sec|second|seconds).*timer|timer.*(\\d+)\\s*(min|minute|minutes|sec|second|seconds)").containsMatchIn(text) -> {
                val match = Regex("(\\d+)\\s*(min|minute|minutes|sec|second|seconds)").find(text)
                val amount = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5
                val unit = match?.groupValues?.getOrNull(2).orEmpty()
                val seconds = if (unit.startsWith("min")) amount * 60 else amount
                val label = if (unit.startsWith("min")) "$amount minute" else "$amount second"
                RakshaCommandPlan("Starting a $label timer for you!", "Started $label timer.", RakshaActionType.SET_TIMER, target = "Raksha Timer", numericValue = seconds)
            }
            else -> null
        }
    }

    private fun hasNonTransientErrorSignal(e: Throwable): Boolean {
        val combined = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        return "app check" in combined || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (hasNonTransientErrorSignal(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val combined = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combined) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in combined }
        }
        return e::class.java.simpleName == "UnknownException"
    }

    private suspend fun executeFastStream(
        model: GenerativeModel,
        historySnapshot: List<Content>,
        userPrompt: String,
        onPartialText: (String) -> Unit,
    ): String {
        return try {
            val buffer = StringBuilder()
            val stream = if (historySnapshot.isEmpty()) {
                model.generateContentStream(userPrompt)
            } else {
                model.startChat(history = historySnapshot).sendMessageStream(userPrompt)
            }
            stream.collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            buffer.toString().trim()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (hasNonTransientErrorSignal(e)) throw e
            Log.w(TAG, "Stream failed (${e::class.simpleName}); retrying unary", e)
            currentCoroutineContext().ensureActive()
            val response = if (historySnapshot.isEmpty()) {
                model.generateContent(userPrompt)
            } else {
                model.startChat(history = historySnapshot).sendMessage(userPrompt)
            }
            val text = response.text.orEmpty().trim()
            if (text.isNotEmpty()) onPartialText(text)
            text
        }
    }

    suspend fun processCommand(
        userPrompt: String,
        persona: PersonaStyle,
        language: VoiceLanguageOption,
        telemetry: DeviceTelemetry,
        onPartialText: (String) -> Unit = {},
    ): RakshaCommandPlan {
        // 1. Check zero-latency local device command shortcuts first.
        tryInstantDeviceCommand(userPrompt, telemetry)?.let { return it }

        // 2. Ultra-fast plain-text streaming chat on gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
        val systemText = buildFastSystemPrompt(persona, language, telemetry)
        val primaryModel by lazy { buildModel(PRIMARY_MODEL_NAME, ThinkingLevel.MINIMAL, systemText) }
        val fallbackModel by lazy { buildModel(FALLBACK_MODEL_NAME, ThinkingLevel.LOW, systemText) }

        val historySnapshot = conversationHistory.takeLast(8).toList()

        val replyText = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                executeFastStream(primaryModel, historySnapshot, userPrompt, onPartialText)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary fast model timed out; trying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeFastStream(fallbackModel, historySnapshot, userPrompt, onPartialText)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary fast model hit recoverable error; trying fallback", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                executeFastStream(fallbackModel, historySnapshot, userPrompt, onPartialText)
            }
        }

        if (replyText.isBlank()) {
            throw IllegalStateException("Raksha received an empty response from Gemini.")
        }

        val cleanText = replyText.replace(Regex("[*_`#]+"), "").trim()

        conversationHistory.add(content("user") { text(userPrompt) })
        conversationHistory.add(content("model") { text(cleanText) })
        if (conversationHistory.size > 16) {
            conversationHistory.subList(0, conversationHistory.size - 16).clear()
        }

        return RakshaCommandPlan(
            spokenReply = cleanText,
            displayReply = cleanText,
            action = RakshaActionType.NONE,
            mood = "friendly",
        )
    }

    fun clearSessionMemory() {
        conversationHistory.clear()
    }
}
