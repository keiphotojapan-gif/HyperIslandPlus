package jp.keiphoto.hyperisland.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.util.Locale

/** One foreground voice session; never continuously records, sends text, or invokes actions. */
class AssistantVoice(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitializing = false
    private var queuedSpeech: String? = null
    private var utterance = 0L
    private var closed = false
    private var foreground = true
    private var recognitionToken = 0L
    var listening by mutableStateOf(false)
        private set
    var level by mutableStateOf(0f)
        private set
    var partial by mutableStateOf("")
        private set
    var speaking by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun clearError() { error = null }

    fun setForeground(active: Boolean) {
        foreground = active
        if (!active) { cancelRecognition(); stopSpeech() }
    }

    fun startRecognition(onText: (String) -> Unit) {
        if (closed || !foreground || listening) return
        stopSpeech()
        error = null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            error = "マイクの許可が必要です。"; return
        }
        val instance = runCatching {
            if (Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context))
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            else if (SpeechRecognizer.isRecognitionAvailable(context))
                SpeechRecognizer.createSpeechRecognizer(context)
            else null
        }.getOrNull()
        if (instance == null) { error = "音声認識を利用できません。文字で入力してください。"; return }
        recognizer = instance
        val token = ++recognitionToken
        listening = true
        level = 0f
        partial = ""
        fun current() = !closed && foreground && recognizer === instance && token == recognitionToken
        fun finish() {
            recognizer = null
            listening = false
            level = 0f
            partial = ""
            runCatching { instance.destroy() }
        }
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {
                if (current() && rmsdB.isFinite()) level = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { if (current()) level = 0f }
            override fun onError(errorCode: Int) {
                if (!current()) return
                finish()
                error = when (errorCode) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "音声を認識できませんでした。"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "マイクの許可を確認してください。"
                    else -> "音声認識を完了できませんでした。文字でも入力できます。"
                }
            }
            override fun onResults(results: Bundle?) {
                if (!current()) return
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()
                finish()
                if (text.isNullOrBlank()) error = "音声を認識できませんでした。"
                else onText(text)
            }
            override fun onPartialResults(results: Bundle?) {
                if (current()) partial = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.take(1000).orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        runCatching {
            instance.setRecognitionListener(listener)
            instance.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            })
        }.onFailure {
            finish()
            error = "音声入力を開始できませんでした。"
        }
        handler.postDelayed({
            if (current()) { cancelRecognition(); error = "音声入力が時間切れになりました。" }
        }, 25_000L)
    }

    fun finishRecognition() {
        runCatching { recognizer?.stopListening() }.onFailure { cancelRecognition() }
    }

    fun cancelRecognition() {
        ++recognitionToken
        val previous = recognizer
        recognizer = null
        listening = false
        level = 0f
        partial = ""
        runCatching { previous?.cancel() }
        runCatching { previous?.destroy() }
    }

    /** Select only a Japanese voice that the engine declares does not require network synthesis. */
    fun speak(text: String) {
        if (closed || !foreground || listening || text.isBlank()) return
        stopSpeech()
        error = null
        queuedSpeech = text.take(TextToSpeech.getMaxSpeechInputLength())
        if (ttsReady) { playQueued(); return }
        if (ttsInitializing) return
        ttsInitializing = true
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                handler.post {
                    if (closed) return@post
                    ttsInitializing = false
                    val engine = tts
                    val selected = runCatching {
                        if (status != TextToSpeech.SUCCESS || engine == null) null
                        else engine.voices?.filter { it.locale.language == Locale.JAPANESE.language && !it.isNetworkConnectionRequired }
                            ?.sortedByDescending { it.quality }?.firstOrNull()
                    }.getOrNull()
                    ttsReady = selected != null && runCatching { engine?.setVoice(selected) == TextToSpeech.SUCCESS }.getOrDefault(false)
                    if (!ttsReady || engine == null) {
                        queuedSpeech = null
                        error = "端末内の日本語読み上げ音声が利用できません。"
                        runCatching { engine?.shutdown() }
                        tts = null
                    } else {
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            private fun finish(id: String?, failed: Boolean) {
                                handler.post {
                                    if (!closed && id == utterance.toString()) {
                                        speaking = false
                                        if (failed) error = "読み上げを完了できませんでした。"
                                    }
                                }
                            }
                            override fun onStart(utteranceId: String?) {
                                handler.post { if (!closed && foreground && utteranceId == utterance.toString()) speaking = true }
                            }
                            override fun onDone(utteranceId: String?) { finish(utteranceId, false) }
                            @Deprecated("Platform compatibility")
                            override fun onError(utteranceId: String?) { finish(utteranceId, true) }
                            override fun onError(utteranceId: String?, errorCode: Int) { finish(utteranceId, true) }
                            override fun onStop(utteranceId: String?, interrupted: Boolean) { finish(utteranceId, false) }
                        })
                        playQueued()
                    }
                }
            }
        }.onFailure {
            ttsInitializing = false
            queuedSpeech = null
            error = "読み上げサービスを利用できません。"
        }
    }

    private fun playQueued() {
        val text = queuedSpeech ?: return
        queuedSpeech = null
        if (!foreground || closed || listening) return
        val id = (++utterance).toString()
        val result = runCatching { tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) }.getOrNull()
        speaking = result == TextToSpeech.SUCCESS
        if (!speaking) error = "読み上げを開始できませんでした。"
    }

    fun stopSpeech() {
        ++utterance
        queuedSpeech = null
        speaking = false
        runCatching { tts?.stop() }
    }

    fun close() {
        closed = true
        setForeground(false)
        runCatching { tts?.shutdown() }
        tts = null
        handler.removeCallbacksAndMessages(null)
    }
}
