package com.example.data

import android.content.Context
import android.content.Intent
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
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceSpeechEngine"

data class SystemVoiceInfo(
    val name: String,
    val label: String,
    val localeTag: String,
)

/**
 * Coordinates Android SpeechRecognizer (with real-time RMS microphone level callbacks)
 * and Android TextToSpeech (supporting multi-voice profiles, system voice selection,
 * and utterance completion callbacks for hands-free Live loops).
 */
class VoiceSpeechEngine(
    private val context: Context,
    private val onRmsLevel: (Float) -> Unit,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onListenError: (String) -> Unit,
    private val onSpeakingStarted: () -> Unit,
    private val onSpeakingFinished: () -> Unit,
    private val onVoicesLoaded: (List<SystemVoiceInfo>) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var availableVoices: List<Voice> = emptyList()
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { onSpeakingStarted() }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { onSpeakingFinished() }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { onSpeakingFinished() }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            mainHandler.post { onSpeakingFinished() }
                        }
                    })
                    loadInstalledVoices()
                } else {
                    Log.w(TAG, "TTS initialization returned status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    private fun loadInstalledVoices() {
        val engine = tts ?: return
        val raw = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        availableVoices = raw.filter { !it.isNetworkConnectionRequired }
            .ifEmpty { raw }
            .sortedBy { it.name }
        val infoList = availableVoices.take(24).map { v ->
            val shortLocale = v.locale?.displayLanguage?.ifBlank { v.locale.language } ?: "Voice"
            val tag = v.name.substringAfterLast("-").take(12)
            SystemVoiceInfo(
                name = v.name,
                label = "$shortLocale · $tag",
                localeTag = v.locale?.toLanguageTag().orEmpty(),
            )
        }
        mainHandler.post { onVoicesLoaded(infoList) }
    }

    fun speak(
        text: String,
        profile: VoiceModelProfile,
        languageCode: String,
        systemVoiceName: String? = null,
    ) {
        val engine = tts
        if (!ttsReady || engine == null) {
            Log.w(TAG, "TTS not ready yet")
            onSpeakingFinished()
            return
        }

        val cleanText = text
            .replace(Regex("[*_`#]+"), "")
            .trim()
        if (cleanText.isEmpty()) {
            onSpeakingFinished()
            return
        }

        // Select matching locale or explicit system voice
        val targetLocale = localeForCode(languageCode)
        val chosenVoice: Voice? = when {
            !systemVoiceName.isNullOrBlank() -> availableVoices.find { it.name == systemVoiceName }
            else -> {
                val langMatches = availableVoices.filter {
                    it.locale?.language.equals(targetLocale.language, ignoreCase = true)
                }
                if (langMatches.isNotEmpty()) {
                    val hintIdx = if (profile.preferFemaleHint) 0 else (langMatches.size / 2)
                    langMatches.getOrElse(hintIdx) { langMatches.first() }
                } else {
                    null
                }
            }
        }

        runCatching {
            if (chosenVoice != null) {
                engine.voice = chosenVoice
            } else {
                engine.language = targetLocale
            }
            engine.setPitch(profile.pitch.coerceIn(0.6f, 1.5f))
            engine.setSpeechRate(profile.rate.coerceIn(0.65f, 1.45f))
            val id = UUID.randomUUID().toString()
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, id)
        }.onFailure { e ->
            Log.e(TAG, "TTS speak failed", e)
            onSpeakingFinished()
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun isRecognitionAvailable(): Boolean =
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    fun startListening(languageCode: String) {
        mainHandler.post {
            stopSpeaking()
            if (!isRecognitionAvailable()) {
                onListenError("Speech recognition service is unavailable on this device. You can type a message below.")
                return@post
            }
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                        setRecognitionListener(object : RecognitionListener {
                            override fun onReadyForSpeech(params: Bundle?) = Unit
                            override fun onBeginningOfSpeech() = Unit
                            override fun onRmsChanged(rmsdB: Float) {
                                // Normalize typical SpeechRecognizer rmsdB (-2..10) to 0..1
                                val norm = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                                onRmsLevel(norm)
                            }
                            override fun onBufferReceived(buffer: ByteArray?) = Unit
                            override fun onEndOfSpeech() {
                                onRmsLevel(0f)
                            }
                            override fun onError(error: Int) {
                                onRmsLevel(0f)
                                val msg = when (error) {
                                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected — tap mic and try again."
                                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                        "Network issue during voice recognition."
                                    else -> "Voice input paused (code $error)."
                                }
                                onListenError(msg)
                            }
                            override fun onResults(results: Bundle?) {
                                onRmsLevel(0f)
                                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                val text = list?.firstOrNull().orEmpty().trim()
                                if (text.isNotEmpty()) {
                                    onFinalTranscript(text)
                                } else {
                                    onListenError("Could not hear clearly. Please try again.")
                                }
                            }
                            override fun onPartialResults(partialResults: Bundle?) {
                                val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                val text = list?.firstOrNull().orEmpty().trim()
                                if (text.isNotEmpty()) {
                                    onPartialTranscript(text)
                                }
                            }
                            override fun onEvent(eventType: Int, params: Bundle?) = Unit
                        })
                    }
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeForCode(languageCode).toLanguageTag())
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                onListenError(e.localizedMessage ?: "Unable to start microphone.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            onRmsLevel(0f)
        }
    }

    fun release() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }

    private fun localeForCode(code: String): Locale = when (code.lowercase()) {
        "en" -> Locale.US
        "es" -> Locale("es", "ES")
        "fr" -> Locale.FRANCE
        "de" -> Locale.GERMANY
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "ja" -> Locale.JAPAN
        "ko" -> Locale.KOREA
        "ar" -> Locale("ar", "SA")
        "hi" -> Locale("hi", "IN")
        "pt" -> Locale("pt", "BR")
        "ru" -> Locale("ru", "RU")
        "it" -> Locale.ITALY
        "id" -> Locale("id", "ID")
        "tr" -> Locale("tr", "TR")
        "bn" -> Locale("bn", "BD")
        "sw" -> Locale("sw", "KE")
        else -> Locale.getDefault()
    }
}
