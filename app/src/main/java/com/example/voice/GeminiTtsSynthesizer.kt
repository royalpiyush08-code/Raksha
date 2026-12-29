package com.example.voice

import android.util.Log
import com.example.data.model.CuteVoicePreset
import com.example.data.model.PersonaStyle
import com.example.data.model.VoiceLanguageOption
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "GeminiTtsSynthesizer"
private const val TTS_PRIMARY_MODEL = "gemini-3.1-flash-tts-preview"
private const val TTS_FALLBACK_MODEL = "gemini-3.8-flash-tts"
private const val TTS_TIMEOUT_MS = 10_000L
private const val DEFAULT_SAMPLE_RATE = 24_000

data class SynthesizedAudio(
    val pcmBytes: ByteArray,
    val sampleRateHz: Int,
)

/**
 * Synthesizes ultra-realistic, cute, expressive female speech via Firebase AI Logic (Gemini TTS).
 * Falls back cleanly to null when offline or unavailable so the device TTS fallback can take over.
 */
@OptIn(PublicPreviewAPI::class)
class GeminiTtsSynthesizer {
    private val cache = object : LinkedHashMap<String, SynthesizedAudio>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SynthesizedAudio>?): Boolean = size > 16
    }

    private fun buildTtsModel(modelName: String, voiceName: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName))
            },
        )
    }

    suspend fun synthesize(
        text: String,
        voicePreset: CuteVoicePreset,
        persona: PersonaStyle,
        language: VoiceLanguageOption,
    ): SynthesizedAudio? = withContext(Dispatchers.IO) {
        val cleanText = text
            .replace(Regex("[*_`#~]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) return@withContext null

        val cacheKey = "${voicePreset.voiceId}|${persona.id}|${language.tag}|$cleanText"
        synchronized(cache) {
            cache[cacheKey]?.let { return@withContext it }
        }

        val toneCue = when (persona) {
            PersonaStyle.WARM_FRIEND -> "cute, sweet, smiling young Indian girl"
            PersonaStyle.JARVIS_EXECUTIVE -> "poised, silky, friendly young woman"
            PersonaStyle.STUDY_TUTOR -> "kind, cheerful, clear young woman"
            PersonaStyle.HINGLISH_COMPANION -> "sweet, playful young Indian girl"
        }

        val prompt = "Say warmly as a $toneCue: $cleanText"

        val candidates = listOf(TTS_PRIMARY_MODEL, TTS_FALLBACK_MODEL)
        for (modelName in candidates) {
            try {
                val model = buildTtsModel(modelName, voicePreset.voiceId)
                val response = withTimeout(TTS_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }

                val audioPart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull { it is InlineDataPart } as? InlineDataPart

                val rawBytes = audioPart?.inlineData
                val mimeType = audioPart?.mimeType.orEmpty()

                if (rawBytes != null && rawBytes.isNotEmpty()) {
                    val decoded = extractPcm(rawBytes, mimeType)
                    if (decoded.pcmBytes.isNotEmpty()) {
                        synchronized(cache) {
                            cache[cacheKey] = decoded
                        }
                        Log.d(TAG, "Synthesized ${decoded.pcmBytes.size} bytes @ ${decoded.sampleRateHz}Hz using $modelName/${voicePreset.voiceId}")
                        return@withContext decoded
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    TAG,
                    "Neural TTS failed on $modelName (${e::class.simpleName}: ${e.message}; cause=${e.cause?.message})",
                )
            }
        }
        null
    }

    private fun extractPcm(rawBytes: ByteArray, mimeType: String): SynthesizedAudio {
        // Check for RIFF/WAV header and strip header while reading real sample rate.
        if (rawBytes.size > 44 &&
            rawBytes[0] == 'R'.code.toByte() &&
            rawBytes[1] == 'I'.code.toByte() &&
            rawBytes[2] == 'F'.code.toByte() &&
            rawBytes[3] == 'F'.code.toByte()
        ) {
            val sampleRate = ByteBuffer.wrap(rawBytes, 24, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
                .takeIf { it in 8_000..48_000 } ?: DEFAULT_SAMPLE_RATE
            val dataOffset = findWavDataOffset(rawBytes)
            val pcm = rawBytes.copyOfRange(dataOffset, rawBytes.size)
            return SynthesizedAudio(pcmBytes = pcm, sampleRateHz = sampleRate)
        }

        // Parse rate=XXXXX from MIME type such as "audio/L16;codec=pcm;rate=24000"
        val parsedRate = Regex("rate=(\\d+)").find(mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 8_000..48_000 } ?: DEFAULT_SAMPLE_RATE
        return SynthesizedAudio(pcmBytes = rawBytes, sampleRateHz = parsedRate)
    }

    private fun findWavDataOffset(bytes: ByteArray): Int {
        var idx = 12
        while (idx + 8 <= bytes.size) {
            val isData = bytes[idx] == 'd'.code.toByte() &&
                bytes[idx + 1] == 'a'.code.toByte() &&
                bytes[idx + 2] == 't'.code.toByte() &&
                bytes[idx + 3] == 'a'.code.toByte()
            val chunkSize = ByteBuffer.wrap(bytes, idx + 4, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
            if (isData) return (idx + 8).coerceAtMost(bytes.size)
            if (chunkSize < 0) break
            idx += 8 + chunkSize
        }
        return 44.coerceAtMost(bytes.size)
    }
}
