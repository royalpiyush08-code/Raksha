package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.model.CuteVoicePreset
import com.example.data.model.PersonaStyle
import com.example.data.model.VoiceLanguageOption
import com.example.data.model.VoiceProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "RakshaVoiceEngine"

class RakshaVoiceEngine(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onSpeechResult: (String) -> Unit,
    private val onSpeechError: (String) -> Unit,
    private val onSpeakingFinished: (String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val geminiTts = GeminiTtsSynthesizer()
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var audioTrack: AudioTrack? = null
    private var isTtsReady = false
    private var pulseJob: Job? = null
    private var cloudSpeakJob: Job? = null

    private var lastAppliedLocaleTag = "en-IN"
    private var lastAppliedVoiceName = ""
    private var lastPitch = 1.12f
    private var lastRate = 0.96f
    private var useCloudNeuralVoice = true
    private var cloudVoicePreset = CuteVoicePreset.LEDA
    private var activePersona = PersonaStyle.WARM_FRIEND

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceProfile>>(emptyList())
    val availableVoices: StateFlow<List<VoiceProfile>> = _availableVoices.asStateFlow()

    private val _activeVoiceName = MutableStateFlow("Leda • Cute AI Voice")
    val activeVoiceName: StateFlow<String> = _activeVoiceName.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                _isSpeaking.value = true
                                startSpeakingPulse()
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                stopSpeakingPulse()
                                _isSpeaking.value = false
                                onSpeakingFinished(utteranceId.orEmpty())
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                stopSpeakingPulse()
                                _isSpeaking.value = false
                            }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            Log.w(TAG, "Device TTS error code=$errorCode for $utteranceId")
                            mainHandler.post {
                                stopSpeakingPulse()
                                _isSpeaking.value = false
                            }
                        }
                    })
                    refreshAvailableVoices(lastAppliedLocaleTag)
                    applyVoiceSettings(
                        preferredVoiceName = lastAppliedVoiceName,
                        localeTag = lastAppliedLocaleTag,
                        pitch = lastPitch,
                        rate = lastRate,
                        useCloudVoice = useCloudNeuralVoice,
                        cloudVoiceName = cloudVoicePreset.voiceId,
                        persona = activePersona,
                    )
                } else {
                    Log.w(TAG, "Device TTS initialization returned status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context)

    fun refreshAvailableVoices(localeTag: String) {
        val engine = tts ?: return
        val voices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        val targetLangPrefix = when (localeTag) {
            VoiceLanguageOption.HINDI.tag -> "hi"
            VoiceLanguageOption.ENGLISH_US.tag -> "en"
            VoiceLanguageOption.ENGLISH_INDIA.tag -> "en"
            else -> ""
        }

        val filtered = voices.filter { voice ->
            val lang = voice.locale.language.lowercase()
            if (targetLangPrefix.isNotEmpty()) {
                lang == targetLangPrefix || lang == "en" || lang == "hi"
            } else {
                lang == "en" || lang == "hi"
            }
        }.ifEmpty { voices.toList() }

        val mapped = filtered.map { voice ->
            VoiceProfile(
                name = voice.name,
                displayName = buildFriendlyVoiceName(voice),
                localeTag = voice.locale.toLanguageTag(),
                isLikelyFemale = isLikelyFemaleVoice(voice),
                isNetworkEnhanced = voice.isNetworkConnectionRequired || voice.name.contains("network", true),
                qualityScore = scoreVoiceForRaksha(voice, localeTag),
            )
        }.sortedByDescending { it.qualityScore }
            .take(18)

        _availableVoices.value = mapped
    }

    fun applyVoiceSettings(
        preferredVoiceName: String,
        localeTag: String,
        pitch: Float,
        rate: Float,
        useCloudVoice: Boolean = true,
        cloudVoiceName: String = CuteVoicePreset.LEDA.voiceId,
        persona: PersonaStyle = PersonaStyle.WARM_FRIEND,
    ) {
        lastAppliedVoiceName = preferredVoiceName
        lastAppliedLocaleTag = localeTag
        lastPitch = pitch.coerceIn(0.75f, 1.35f)
        lastRate = rate.coerceIn(0.75f, 1.35f)
        useCloudNeuralVoice = useCloudVoice
        cloudVoicePreset = CuteVoicePreset.fromId(cloudVoiceName)
        activePersona = persona

        if (useCloudNeuralVoice) {
            _activeVoiceName.value = "${cloudVoicePreset.displayName} • ${cloudVoicePreset.styleTag} (Neural AI)"
        }

        val engine = tts ?: return
        if (!isTtsReady) return

        val locale = when (localeTag) {
            VoiceLanguageOption.HINDI.tag -> Locale.forLanguageTag("hi-IN")
            VoiceLanguageOption.ENGLISH_US.tag -> Locale.US
            VoiceLanguageOption.ENGLISH_INDIA.tag -> Locale.forLanguageTag("en-IN")
            else -> Locale.getDefault()
        }

        val allVoices = try {
            engine.voices.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }

        val chosenVoice: Voice? = if (preferredVoiceName.isNotBlank()) {
            allVoices.firstOrNull { it.name == preferredVoiceName }
        } else {
            allVoices.maxByOrNull { scoreVoiceForRaksha(it, localeTag) }
        }

        try {
            if (chosenVoice != null) {
                engine.voice = chosenVoice
                if (!useCloudNeuralVoice) {
                    _activeVoiceName.value = buildFriendlyVoiceName(chosenVoice)
                }
            } else {
                engine.language = locale
                if (!useCloudNeuralVoice) {
                    _activeVoiceName.value = "Smooth Default (${locale.displayLanguage})"
                }
            }
            engine.setPitch(lastPitch)
            engine.setSpeechRate(lastRate)
        } catch (e: Exception) {
            Log.w(TAG, "Could not apply device TTS voice settings cleanly", e)
        }
    }

    fun speak(
        text: String,
        utteranceId: String = "raksha_${UUID.randomUUID()}",
    ) {
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isBlank()) return

        stopListening()
        stopSpeaking()

        if (!useCloudNeuralVoice) {
            speakWithDeviceTts(cleanText, utteranceId)
            return
        }

        cloudSpeakJob = scope.launch {
            try {
                _isSpeaking.value = true
                _audioLevel.value = 0.14f
                val language = VoiceLanguageOption.fromTag(lastAppliedLocaleTag)
                val synthesized = geminiTts.synthesize(
                    text = cleanText,
                    voicePreset = cloudVoicePreset,
                    persona = activePersona,
                    language = language,
                )

                if (synthesized != null) {
                    playPcmAudio(synthesized)
                    _isSpeaking.value = false
                    _audioLevel.value = 0f
                    onSpeakingFinished(utteranceId)
                } else {
                    Log.i(TAG, "Falling back to device female TTS for utterance=$utteranceId")
                    speakWithDeviceTts(cleanText, utteranceId)
                }
            } catch (e: CancellationException) {
                _isSpeaking.value = false
                _audioLevel.value = 0f
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud voice playback failed; falling back to device TTS", e)
                speakWithDeviceTts(cleanText, utteranceId)
            }
        }
    }

    private suspend fun playPcmAudio(audio: SynthesizedAudio) = withContext(Dispatchers.IO) {
        val pcm = audio.pcmBytes
        val sampleRate = audio.sampleRateHz.coerceIn(8_000, 48_000)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        synchronized(this@RakshaVoiceEngine) {
            audioTrack = track
        }

        try {
            track.play()
            val chunkSize = 2048
            var offset = 0
            while (offset < pcm.size && scope.isActive) {
                val len = (pcm.size - offset).coerceAtMost(chunkSize)
                val written = track.write(pcm, offset, len)
                if (written <= 0) break

                // Compute live RMS from 16-bit PCM samples for exact orb lip-sync!
                var sumSq = 0.0
                var samples = 0
                var i = offset
                while (i + 1 < offset + written) {
                    val sample = (pcm[i].toInt() and 0xFF) or (pcm[i + 1].toInt() shl 8)
                    val signed = sample.toShort().toDouble() / 32768.0
                    sumSq += signed * signed
                    samples++
                    i += 2
                }
                if (samples > 0) {
                    val rms = sqrt(sumSq / samples).toFloat()
                    _audioLevel.value = (rms * 3.4f).coerceIn(0.08f, 1.0f)
                }
                offset += written
            }
            // Wait gently for buffered tail to finish playing smoothly.
            val tailDelayMs = ((minBuf.toFloat() / (sampleRate * 2)) * 1000f).toLong().coerceIn(80L, 420L)
            delay(tailDelayMs)
        } finally {
            try {
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
            synchronized(this@RakshaVoiceEngine) {
                if (audioTrack === track) audioTrack = null
            }
            _audioLevel.value = 0f
        }
    }

    private fun speakWithDeviceTts(cleanText: String, utteranceId: String) {
        mainHandler.post {
            val engine = tts
            if (engine != null && isTtsReady) {
                applyVoiceSettings(
                    preferredVoiceName = lastAppliedVoiceName,
                    localeTag = lastAppliedLocaleTag,
                    pitch = lastPitch,
                    rate = lastRate,
                    useCloudVoice = useCloudNeuralVoice,
                    cloudVoiceName = cloudVoicePreset.voiceId,
                    persona = activePersona,
                )
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                }
                engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            } else {
                Log.w(TAG, "Device TTS not ready yet for speaking")
                _isSpeaking.value = false
                onSpeakingFinished(utteranceId)
            }
        }
    }

    fun stopSpeaking() {
        cloudSpeakJob?.cancel()
        cloudSpeakJob = null
        synchronized(this) {
            try {
                audioTrack?.stop()
            } catch (_: Exception) {
            }
            try {
                audioTrack?.release()
            } catch (_: Exception) {
            }
            audioTrack = null
        }
        mainHandler.post {
            try {
                tts?.stop()
            } catch (_: Exception) {
            }
            stopSpeakingPulse()
            _isSpeaking.value = false
        }
    }

    fun startListening(languageOption: VoiceLanguageOption) {
        stopSpeaking()
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onSpeechError("Voice input isn't available on this device. You can type commands below!")
                return@post
            }

            destroyRecognizer()
            _partialTranscript.value = ""
            _audioLevel.value = 0.08f

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {
                    _isListening.value = true
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                    _audioLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _isListening.value = false
                    _audioLevel.value = 0.05f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    _partialTranscript.value = ""
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue. Please try again."
                        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Tap the orb and try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap anytime to talk."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network needed for voice recognition."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Voice service is busy. Momentarily retrying."
                        else -> "Could not hear clearly. Please try again."
                    }
                    onSpeechError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val best = matches?.firstOrNull()?.trim().orEmpty()
                    _partialTranscript.value = ""
                    if (best.isNotEmpty()) {
                        onSpeechResult(best)
                    } else {
                        onSpeechError("I didn't hear any words. Try speaking a bit closer.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val localeTag = when (languageOption) {
                VoiceLanguageOption.ENGLISH_INDIA -> "en-IN"
                VoiceLanguageOption.ENGLISH_US -> "en-US"
                VoiceLanguageOption.HINDI -> "hi-IN"
                VoiceLanguageOption.AUTO -> Locale.getDefault().toLanguageTag()
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }

            try {
                recognizer.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                _isListening.value = false
                onSpeechError("Unable to start microphone right now.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            _isListening.value = false
            _audioLevel.value = 0f
        }
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun startSpeakingPulse() {
        pulseJob?.cancel()
        pulseJob = scope.launch(Dispatchers.Main) {
            var phase = 0.0
            while (isActive && _isSpeaking.value) {
                val wave = (0.45 + 0.35 * sin(phase) + 0.15 * sin(phase * 2.3)).toFloat()
                _audioLevel.value = wave.coerceIn(0.18f, 0.96f)
                phase += 0.28
                delay(45L)
            }
            _audioLevel.value = 0f
        }
    }

    private fun stopSpeakingPulse() {
        pulseJob?.cancel()
        pulseJob = null
        _audioLevel.value = 0f
    }

    fun release() {
        stopSpeaking()
        mainHandler.post {
            destroyRecognizer()
            try {
                tts?.stop()
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = null
            isTtsReady = false
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("[*_`#~]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun isLikelyFemaleVoice(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        val features = voice.features.joinToString(" ").lowercase()
        val combined = "$n $features"
        if (listOf("male", "iom", "rjs", "tpd-male", "-enm", "en-us-x-iom", "en-in-x-ene").any { it in combined }) {
            if ("female" !in combined) return false
        }
        return listOf(
            "female", "woman", "sfg", "tpf", "ena", "enc", "end", "hia", "hic",
            "f00", "f01", "f02", "f03", "f04", "f05", "samantha", "karen", "moira",
            "aria", "nova", "ava", "serena", "veena", "lekha", "aditi", "raveena",
        ).any { it in combined }
    }

    private fun scoreVoiceForRaksha(voice: Voice, localeTag: String): Int {
        var score = 0
        val vLang = voice.locale.language.lowercase()
        val vTag = voice.locale.toLanguageTag().lowercase()
        val targetLang = localeTag.substringBefore("-").lowercase()

        if (localeTag != "auto") {
            if (vTag == localeTag.lowercase()) score += 45
            else if (vLang == targetLang) score += 30
            else if (vLang == "en") score += 10
        } else if (vLang == "en" || vLang == "hi") {
            score += 20
        }

        if (isLikelyFemaleVoice(voice)) score += 60
        if (voice.quality >= Voice.QUALITY_VERY_HIGH) score += 25
        else if (voice.quality >= Voice.QUALITY_HIGH) score += 15
        if (voice.name.contains("network", ignoreCase = true) || voice.isNetworkConnectionRequired) score += 8
        if (voice.latency <= Voice.LATENCY_NORMAL) score += 6
        return score
    }

    private fun buildFriendlyVoiceName(voice: Voice): String {
        val tag = voice.locale.toLanguageTag()
        val genderLabel = if (isLikelyFemaleVoice(voice)) "Female" else "Voice"
        val tier = when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> "HD"
            voice.quality >= Voice.QUALITY_HIGH -> "Smooth"
            else -> "Standard"
        }
        val shortId = voice.name.substringAfterLast("-").take(8).uppercase(Locale.getDefault())
        return "$genderLabel $tier • $tag ($shortId)"
    }
}
