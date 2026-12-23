package com.mira.companion

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mira.companion.data.MiraApplication
import com.mira.companion.ui.MiraRoot
import com.mira.companion.ui.MiraViewModel
import com.mira.companion.ui.MiraViewModelFactory
import com.mira.companion.ui.theme.MiraTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var recognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var speechReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this) { status -> speechReady = status == TextToSpeech.SUCCESS }
        val app = application as MiraApplication
        setContent {
            val miraViewModel: MiraViewModel = viewModel(
                factory = MiraViewModelFactory(app.repository, app.settings, app.keyStore),
            )
            MiraTheme {
                MiraRoot(
                    viewModel = miraViewModel,
                    activity = this,
                    onListen = ::startListening,
                    onStopListening = { recognizer?.stopListening() },
                    onSpeak = ::speak,
                    onStopSpeaking = { textToSpeech?.stop() },
                    onShare = ::shareText,
                )
            }
        }
    }

    private fun startListening(language: String, onText: (String) -> Unit, onError: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            onError("Speech recognition is not available on this device.")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { service ->
            service.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onError(error: Int) {
                    onError("Speech recognition stopped (code $error). Try again or type your message.")
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (text.isNullOrBlank()) onError("I didn't catch that. Please try again.")
                    else onText(text)
                }
            })
            val locale = when (language) {
                "Urdu" -> "ur-PK"
                "Roman Urdu" -> "ur-PK"
                else -> Locale.getDefault().toLanguageTag()
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            service.startListening(intent)
        }
    }

    private fun speak(text: String, language: String, speed: Float) {
        if (!speechReady) return
        val locale = when (language) {
            "Urdu", "Roman Urdu" -> Locale("ur", "PK")
            else -> Locale.US
        }
        textToSpeech?.apply {
            setLanguage(locale)
            setSpeechRate(speed.coerceIn(0.7f, 1.3f))
            speak(text, TextToSpeech.QUEUE_FLUSH, null, "mira-answer")
        }
    }

    private fun shareText(text: String) {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }, "Export MIRA data"))
    }

    override fun onDestroy() {
        recognizer?.destroy()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}

@Composable
fun RequestMicrophonePermission(onGranted: () -> Unit, content: @Composable (request: () -> Unit) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted()
    }
    content { launcher.launch(Manifest.permission.RECORD_AUDIO) }
}

@Composable
fun RequestNotificationsPermission(onGranted: () -> Unit, content: @Composable (request: () -> Unit) -> Unit) {
    if (Build.VERSION.SDK_INT < 33) {
        content(onGranted)
    } else {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) onGranted()
        }
        content { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
}
