package jp.keiphoto.hyperisland.ui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ContextWrapper
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import jp.keiphoto.hyperisland.ai.AssistantVoice
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.ai.ChatNetworkException
import jp.keiphoto.hyperisland.ai.OpenRouterClient
import jp.keiphoto.hyperisland.core.ChatAnswer
import jp.keiphoto.hyperisland.core.ChatMessage
import jp.keiphoto.hyperisland.core.ChatRole
import jp.keiphoto.hyperisland.core.FreeChat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** No key or conversation in rememberSaveable, DataStore, logs or the native notification payload. */
@Composable
fun FreeChatPage(
    onReview: (String) -> Unit,
    complete: suspend (String, List<ChatMessage>) -> ChatAnswer = { key, messages -> OpenRouterClient.complete(key, messages) },
    onPhase: (IntelligencePhase, Float) -> Unit = { _, _ -> },
    active: Boolean = true
) {
    val c = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var key by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(emptyList<ChatMessage>()) }
    var proposal by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val voice = remember { AssistantVoice(context.applicationContext) }
    var speakReplies by remember { mutableStateOf(false) }
    var voiceConsent by remember { mutableStateOf(false) }
    var voiceConsentAccepted by remember { mutableStateOf(false) }
    var showConnection by remember { mutableStateOf(true) }
    var foreground by remember { mutableStateOf(true) }
    val activeNow by rememberUpdatedState(active)
    val scroll = rememberScrollState()
    val phase = when {
        !active || !foreground -> IntelligencePhase.IDLE
        voice.listening -> IntelligencePhase.LISTENING
        busy -> IntelligencePhase.THINKING
        voice.speaking -> IntelligencePhase.SPEAKING
        else -> IntelligencePhase.IDLE
    }
    LaunchedEffect(phase, voice.level) { onPhase(phase, voice.level) }
    LaunchedEffect(active, foreground) { voice.setForeground(active && foreground) }
    DisposableEffect(Unit) { onDispose { onPhase(IntelligencePhase.IDLE, 0f) } }
    val receiveText: (String) -> Unit = { value ->
        if (value.length <= FreeChat.MAX_INPUT) { draft = value; proposal = null; error = null }
        else error = "認識した文章が長すぎます。"
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        error = if (granted) "マイクを許可しました。もう一度マイクを押してください。"
            else "マイクの許可が必要です。文字入力も利用できます。"
    }
    DisposableEffect(context, voice) {
        val app = context.applicationContext as Application
        var host: android.content.Context = context
        while (host is ContextWrapper && host !is Activity && host.baseContext !== host) host = host.baseContext
        val activity = host as? Activity
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityResumed(a: Activity) {
                if (a === activity) { foreground = true; voice.setForeground(activeNow) }
            }
            override fun onActivityPaused(a: Activity) {
                if (a === activity) { foreground = false; voice.setForeground(false) }
            }
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        onDispose { app.unregisterActivityLifecycleCallbacks(callbacks); voice.close() }
    }

    fun send() {
        if (busy || voice.listening || !activeNow || !foreground || !consent || !FreeChat.validKey(key) || draft.isBlank() || draft.length > FreeChat.MAX_INPUT) return
        val request = FreeChat.requestHistory(history, draft.trim())
        val requestKey = key
        voice.stopSpeech()
        voice.clearError()
        busy = true
        error = null
        proposal = null
        scope.launch {
            try {
                val answer = complete(requestKey, request)
                history = (request + ChatMessage(ChatRole.ASSISTANT, answer.text)).takeLast(FreeChat.MAX_HISTORY)
                proposal = answer.proposal
                draft = ""
                if (speakReplies && foreground && activeNow) voice.speak(answer.text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ChatNetworkException) {
                error = e.userMessage
            } catch (_: Exception) {
                error = "AIの応答を取得できませんでした。通信状態を確認してください。"
            } finally {
                busy = false
            }
        }
    }

    fun startVoice() {
        if (!activeNow || !foreground || busy || !consent || !FreeChat.validKey(key)) return
        proposal = null
        error = null
        voice.clearError()
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED)
            voice.startRecognition(receiveText)
        else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(history.size, history.lastOrNull()?.text, busy) {
        if (history.isNotEmpty() && !busy) scroll.animateScrollTo(scroll.maxValue)
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
          verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Hyper Intelligence", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.onBackground)
            Text(if (consent && FreeChat.validKey(key)) "無料AI · 接続設定済み" else "無料AI · 接続設定が必要",
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = { showConnection = !showConnection }, enabled = !busy && !voice.listening) {
            Icon(painterResource(R.drawable.ic_ui_settings), contentDescription = "接続設定")
        }
    }
    if (showConnection || !FreeChat.validKey(key) || !consent) {
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = key, onValueChange = {
                if (it.length <= 256) { voice.stopSpeech(); key = it.trim(); history = emptyList(); proposal = null; error = null }
            }, enabled = !busy && !voice.listening, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("OpenRouter APIキー") }, modifier = Modifier.fillMaxWidth().testTag("free_chat_key"),
                shape = IosContinuousShape(16.dp))
            TextButton(enabled = !busy, onClick = {
                runCatching { uriHandler.openUri("https://openrouter.ai/keys") }
                    .onFailure { error = "ブラウザで openrouter.ai/keys を開いてください。" }
            }) { Text("無料APIキーを発行") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, enabled = !busy && !voice.listening, onCheckedChange = {
                    consent = it
                    if (!it) { voice.cancelRecognition(); voice.stopSpeech(); history = emptyList(); proposal = null; draft = ""; error = null }
                }, modifier = Modifier.testTag("free_chat_consent"))
                Text("入力と直近の会話をOpenRouterおよびAI提供元へ送信することに同意する。",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            }
            Text("キー・履歴は画面を離れると破棄します。個人情報や秘密は入力しないでください。無料モデルが使えない場合は停止します。",
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }

        if (FreeChat.validKey(key) && consent) TextButton(onClick = { showConnection = false }) { Text("設定を閉じる") }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        IntelligenceOrb(phase, voice.level, Modifier.size(100.dp))
        Text(when (phase) {
            IntelligencePhase.LISTENING -> "聞いています"
            IntelligencePhase.THINKING -> "考えています"
            IntelligencePhase.SPEAKING -> "話しています"
            else -> "何をお手伝いしましょうか？"
        }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, color = c.onBackground)
        if (voice.partial.isNotBlank()) Text(voice.partial, color = c.onSurfaceVariant)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(enabled = !busy && !voice.listening, onClick = {
            voice.stopSpeech(); history = emptyList(); proposal = null; draft = ""; error = null
        }) { Text("履歴消去") }
        TextButton(onClick = { speakReplies = !speakReplies; if (!speakReplies) voice.stopSpeech() }) {
            Text(if (speakReplies) "読み上げオン" else "読み上げオフ")
        }
    }
    history.forEach { message ->
        val mine = message.role == ChatRole.USER
        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (mine) "あなた" else "Intelligence", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
            Surface(color = if (mine) c.primaryContainer else c.surface,
                contentColor = if (mine) c.onPrimaryContainer else c.onSurface,
                shape = IosContinuousShape(22.dp), modifier = Modifier.widthIn(max = 440.dp)) {
                Text(message.text, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    proposal?.let { value ->
        Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AIの操作候補", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium)
                IosActionButton("操作画面で確認", R.drawable.ic_ui_check, !busy, false,
                    { onReview(value) }, Modifier.fillMaxWidth().testTag("free_chat_review"))
                Text("この画面からは端末操作を実行しません。", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
        }
    }
    if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Text("回答を生成中", color = c.onSurfaceVariant)
    }
    error?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("free_chat_error")) }
    voice.error?.let { Text(it, color = c.error, style = MaterialTheme.typography.bodySmall) }
    if (voice.speaking) TextButton(onClick = { voice.stopSpeech() }) { Text("読み上げ停止") }
    if (voice.listening) Row {
        TextButton(onClick = { voice.finishRecognition() }) { Text("認識を完了") }
        TextButton(onClick = { voice.cancelRecognition() }) { Text("取消") }
    }
      }
      Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(26.dp),
          modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BasicTextField(value = draft, onValueChange = { if (it.length <= FreeChat.MAX_INPUT) { draft = it; proposal = null } },
            enabled = active && !busy && !voice.listening, textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.primary), maxLines = 3,
            modifier = Modifier.weight(1f).testTag("free_chat_input"),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
                    contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) Text("メッセージを入力", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    inner()
                }
            })
          IconButton(onClick = { if (voiceConsentAccepted) startVoice() else voiceConsent = true },
            enabled = active && !busy && !voice.listening && consent && FreeChat.validKey(key),
            modifier = Modifier.size(48.dp).background(c.surfaceVariant, CircleShape).testTag("free_chat_mic")) {
            Icon(painterResource(R.drawable.ic_ui_mic), contentDescription = "音声入力")
          }
          val canSend = active && !busy && !voice.listening && consent && FreeChat.validKey(key) && draft.isNotBlank()
          IconButton(onClick = { send() }, enabled = canSend,
            modifier = Modifier.size(48.dp).background(if (canSend) c.onSurface else c.surfaceVariant, CircleShape).testTag("free_chat_send")) {
            Icon(painterResource(R.drawable.ic_ui_send), contentDescription = "送信",
                tint = if (canSend) c.surface else c.onSurfaceVariant)
          }
        }
      }
    }
    if (voiceConsent) AlertDialog(onDismissRequest = { voiceConsent = false },
        title = { Text("音声入力") },
        text = { Text("端末内認識を優先します。利用できない場合は端末の認識サービスを使い、音声が外部へ送られる場合があります。認識した文章は送信ボタンを押すまでAIへ送信しません。") },
        confirmButton = { TextButton(onClick = {
            voiceConsent = false
            voiceConsentAccepted = true
            startVoice()
        }) { Text("開始") } },
        dismissButton = { TextButton(onClick = { voiceConsent = false }) { Text("キャンセル") } })
}
