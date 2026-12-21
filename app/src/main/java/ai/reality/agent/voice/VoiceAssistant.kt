package ai.reality.agent.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class VoiceAssistant(
    context: Context,
    private val onTranscript: (String) -> Unit,
    private val onStatus: (String) -> Unit,
) : RecognitionListener {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var pendingSpeech: Pair<String, String>? = null
    private var ttsReady = false
    private var cancellingRecognition = false
    var isListening: Boolean = false
        private set

    init {
        textToSpeech = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                textToSpeech?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        onStatus("Speech finished")
                    }
                    @Deprecated("Deprecated in Android")
                    override fun onError(utteranceId: String?) {
                        onStatus("Speech output failed")
                    }
                })
                pendingSpeech?.let { (text, language) -> speak(text, language) }
                pendingSpeech = null
            }
        }
    }

    fun startListening(languageTag: String): Boolean {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onStatus("Speech recognition is not available on this device.")
            return false
        }
        return try {
            cancellingRecognition = false
            val speechRecognizer = recognizer ?: SpeechRecognizer.createSpeechRecognizer(appContext).also {
                it.setRecognitionListener(this)
                recognizer = it
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer.startListening(intent)
            isListening = true
            onStatus("Listening…")
            true
        } catch (_: Exception) {
            isListening = false
            onStatus("Could not start speech recognition. Check the installed speech service.")
            false
        }
    }

    fun stopListening() {
        cancellingRecognition = true
        recognizer?.cancel()
        isListening = false
        onStatus("Voice input cancelled")
    }

    fun speak(text: String, languageTag: String) {
        if (!ttsReady) {
            pendingSpeech = text to languageTag
            onStatus("Preparing speech output…")
            return
        }
        try {
            val tts = textToSpeech ?: return
            val locale = Locale.forLanguageTag(languageTag)
            val languageResult = tts.setLanguage(locale)
            if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
                languageResult == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                onStatus("This voice language is not installed or supported by the device.")
                return
            }
            val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "reality-assistant")
            onStatus(if (result == TextToSpeech.ERROR) "Speech output failed" else "Speaking…")
        } catch (_: Exception) {
            onStatus("Speech output is unavailable on this device.")
        }
    }

    fun stopSpeaking() {
        pendingSpeech = null
        textToSpeech?.stop()
        onStatus("Speech stopped")
    }

    fun release() {
        cancellingRecognition = true
        isListening = false
        pendingSpeech = null
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
    }

    override fun onReadyForSpeech(params: Bundle?) {
        onStatus("Listening…")
    }

    override fun onBeginningOfSpeech() {
        onStatus("Listening…")
    }

    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit

    override fun onEndOfSpeech() {
        isListening = false
        onStatus("Processing speech…")
    }

    override fun onError(error: Int) {
        isListening = false
        if (cancellingRecognition) {
            cancellingRecognition = false
            return
        }
        onStatus(
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech was recognized. Try again."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Try again."
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "This language is unavailable in the installed speech service."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network error. Offline recognition depends on the device service."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech service is busy. Try again shortly."
                else -> "Speech recognition failed. Check the speech service and microphone permission."
            },
        )
    }

    override fun onResults(results: Bundle?) {
        isListening = false
        val transcript = results
            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            ?.firstOrNull()
            ?.trim()
            .orEmpty()
        if (transcript.isEmpty()) onStatus("No speech was recognized. Try again.")
        else {
            onTranscript(transcript)
            onStatus("Speech recognized. Review the text and send when ready.")
        }
    }

    override fun onPartialResults(partialResults: Bundle?) = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit
}
