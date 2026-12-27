package jp.keiphoto.hyperisland.ui

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.ContextWrapper
import android.content.ClipboardManager
import android.content.Context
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
import jp.keiphoto.hyperisland.ai.GeminiClient
import jp.keiphoto.hyperisland.ai.GeminiKeyVault
import jp.keiphoto.hyperisland.ai.GeminiKeyFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import jp.keiphoto.hyperisland.core.AssistantCommand
import jp.keiphoto.hyperisland.core.AssistantParser
import jp.keiphoto.hyperisland.core.DisplayMode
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
    complete: suspend (String, List<ChatMessage>) -> ChatAnswer = { key, messages -> GeminiClient.complete(key, messages) },
    onPhase: (IntelligencePhase, Float) -> Unit = { _, _ -> },
    active: Boolean = true,
    popup: Boolean = false,
    persistentKey: Boolean = true,
    onExecute: ((String) -> Boolean)? = null,
    onPopupExpanded: (Boolean) -> Unit = {},
    onClose: (() -> Unit)? = null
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
    val vault = remember { GeminiKeyVault(context.applicationContext) }
    var storedKey by remember { mutableStateOf("") }
    var storedConsent by remember { mutableStateOf(false) }
    var showConnection by remember { mutableStateOf(!popup) }
    var keyBusy by remember { mutableStateOf(false) }
    var keyLoaded by remember { mutableStateOf(!persistentKey) }
    LaunchedEffect(persistentKey) {
        if (persistentKey) {
            try {
                val saved = withContext(Dispatchers.IO) { vault.loadCredential() }
                key = saved?.key.orEmpty()
                storedKey = key
                storedConsent = saved?.consent == true
                consent = storedConsent
                if (storedConsent) showConnection = false
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = "保存したキーを読み込めません。再登録してください。" }
            finally { keyLoaded = true }
        }
    }
    var speakReplies by remember { mutableStateOf(false) }
    var voiceConsent by remember { mutableStateOf(false) }
    var voiceConsentAccepted by remember { mutableStateOf(false) }
    var confirmedProposal by remember { mutableStateOf<String?>(null) }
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
    val compact = popup && keyLoaded && !keyBusy && GeminiKeyFormat.isValid(key) && consent && !showConnection &&
        history.isEmpty() && proposal == null && phase == IntelligencePhase.IDLE && !busy &&
        error == null && voice.error == null
    LaunchedEffect(compact) { onPopupExpanded(!compact) }
    val receiveText: (String) -> Unit = { value ->
        if (value.length <= FreeChat.MAX_INPUT) { draft = value; proposal = null; confirmedProposal = null; error = null }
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

    fun updateKey(value: String) {
        if (value.length > 256 || keyBusy || busy || !keyLoaded) return
        val next = value.trim()
        if (next == key) return
        voice.stopSpeech()
        key = next
        consent = false
        history = emptyList()
        proposal = null
        confirmedProposal = null
        error = null
    }

    fun send() {
        if (keyBusy || !keyLoaded || busy || voice.listening || !activeNow || !foreground || !consent || !GeminiKeyFormat.isValid(key) || draft.isBlank() || draft.length > FreeChat.MAX_INPUT) return
        val request = FreeChat.requestHistory(history, draft.trim())
        val requestKey = key
        voice.stopSpeech()
        voice.clearError()
        busy = true
        error = null
        proposal = null
        confirmedProposal = null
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
        if (!activeNow || !foreground || keyBusy || !keyLoaded || busy || !consent || !GeminiKeyFormat.isValid(key)) return
        proposal = null
        confirmedProposal = null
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Hyper Intelligence", style = if (popup) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = c.onBackground, maxLines = 1)
            Text(if (consent && GeminiKeyFormat.isValid(key)) "Gemini · 接続設定済み" else "Gemini · 初回設定",
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (popup) IntelligenceOrb(phase, voice.level, Modifier.size(32.dp))
        IconButton(onClick = { showConnection = !showConnection }, enabled = active && !busy && !voice.listening) {
            Icon(painterResource(R.drawable.ic_ui_settings), contentDescription = "接続設定")
        }
        if (onClose != null) TextButton(onClick = onClose) { Text("閉じる") }
    }
    if (!compact) {
      Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
          verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (showConnection || !GeminiKeyFormat.isValid(key) || !consent) {
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = key, onValueChange = { updateKey(it) }, enabled = keyLoaded && !keyBusy && !busy && !voice.listening, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("Gemini APIキー") }, modifier = Modifier.fillMaxWidth().testTag("free_chat_key"),
                shape = IosContinuousShape(16.dp))
            TextButton(enabled = keyLoaded && !keyBusy && !busy && !voice.listening && foreground, onClick = {
                // Read clipboard only on this explicit foreground user action, never on launch.
                val pasted = runCatching {
                    val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
                    if (clip != null && clip.itemCount == 1) clip.getItemAt(0).text?.toString()?.trim() else null
                }.getOrNull()
                if (pasted != null && GeminiKeyFormat.isValid(pasted)) updateKey(pasted)
                else error = "Gemini APIキーをコピーしてから貼り付けてください。"
            }) { Text("キーを貼り付け") }
            TextButton(enabled = !busy, onClick = {
                runCatching { uriHandler.openUri("https://aistudio.google.com/app/apikey") }
                    .onFailure { error = "ブラウザで aistudio.google.com/app/apikey を開いてください。" }
            }) { Text("無料APIキーを発行") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, enabled = keyLoaded && !keyBusy && !busy && !voice.listening, onCheckedChange = { approved ->
                    consent = approved
                    if (!approved) {
                        voice.cancelRecognition(); voice.stopSpeech(); voice.clearError()
                        history = emptyList(); proposal = null; confirmedProposal = null; draft = ""; error = null
                        if (persistentKey && storedConsent && GeminiKeyFormat.isValid(storedKey)) {
                            val saved = storedKey
                            keyBusy = true
                            scope.launch {
                                try { withContext(Dispatchers.IO) { vault.save(saved, false) }; storedConsent = false }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { error = "同意の保存を解除できませんでした。接続解除を選んでください。" }
                                finally { keyBusy = false }
                            }
                        }
                    }
                }, modifier = Modifier.testTag("free_chat_consent"))
                Text("課金なしのプロジェクトを使用し、入力と直近の会話をGoogle Geminiへ送信することに同意する。",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            }
            Text("保存して開始すると、キーと送信同意を端末内に暗号化保存し、次回から入力不要になります。接続解除で取り消せます。会話は保存しません。課金を無効にしたプロジェクトのみ使用してください。無料枠でも入力がサービス改善に使われる場合があります。個人情報は送信しないでください。",
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            if (persistentKey) {
                IosActionButton("保存して開始", R.drawable.ic_ui_check,
                    keyLoaded && !keyBusy && !busy && !voice.listening && consent && GeminiKeyFormat.isValid(key), true, {
                        val value = key
                        keyBusy = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { vault.save(value, true) }
                                storedKey = value
                                storedConsent = true
                                error = null
                                showConnection = false
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "キーを保存できませんでした。" }
                            finally { keyBusy = false }
                        }
                    }, Modifier.fillMaxWidth().testTag("gemini_save_start"))
                TextButton(enabled = keyLoaded && !keyBusy && !busy && !voice.listening, onClick = {
                    consent = false
                    voice.cancelRecognition(); voice.stopSpeech(); voice.clearError()
                    history = emptyList(); proposal = null; confirmedProposal = null; draft = ""
                    keyBusy = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { vault.clear() }
                            key = ""; storedKey = ""; storedConsent = false; error = null; showConnection = true
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { error = "接続情報を削除できませんでした。" }
                        finally { keyBusy = false }
                    }
                }) { Text("接続解除・キー削除") }
            }
        }
    }

        if (GeminiKeyFormat.isValid(key) && consent) TextButton(enabled = !keyBusy, onClick = { showConnection = false }) { Text("設定を閉じる") }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!popup) IntelligenceOrb(phase, voice.level, Modifier.size(100.dp))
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
            voice.stopSpeech(); history = emptyList(); proposal = null; confirmedProposal = null; draft = ""; error = null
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
                if (popup) PopupCommandSummary(value)
                else Text(value, style = MaterialTheme.typography.titleMedium)
                if (onExecute == null) {
                    IosActionButton("操作画面で確認", R.drawable.ic_ui_check, !busy, false,
                        { onReview(value) }, Modifier.fillMaxWidth().testTag("free_chat_review"))
                } else if (confirmedProposal == value) {
                    IosActionButton("実行", R.drawable.ic_ui_check, !busy && active && foreground && consent && !voice.listening, true, {
                        val accepted = onExecute(value)
                        error = if (accepted) "操作を受け付けました。実際の表示は端末で確認してください。" else "現在の状態では操作できません。"
                        confirmedProposal = null; proposal = null
                    }, Modifier.fillMaxWidth())
                    TextButton(onClick = { confirmedProposal = null }) { Text("キャンセル") }
                } else IosActionButton("操作を確認", R.drawable.ic_ui_check, !busy && active && foreground && consent && !voice.listening, false,
                    { confirmedProposal = value }, Modifier.fillMaxWidth())
                Text("実行には明示的な確認が必要です。", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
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
    } else Spacer(Modifier.weight(1f))
      Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(26.dp),
          modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          BasicTextField(value = draft, onValueChange = { if (it.length <= FreeChat.MAX_INPUT) { draft = it; proposal = null; confirmedProposal = null } },
            enabled = active && !busy && !voice.listening, textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.primary), singleLine = compact, maxLines = if (compact) 1 else 3,
            modifier = Modifier.weight(1f).testTag("free_chat_input"),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
                    contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) Text(if (popup) "検索または質問" else "メッセージを入力", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    inner()
                }
            })
          IconButton(onClick = { if (voiceConsentAccepted) startVoice() else voiceConsent = true },
            enabled = active && !busy && !voice.listening && consent && GeminiKeyFormat.isValid(key),
            modifier = Modifier.size(48.dp).background(c.surfaceVariant, CircleShape).testTag("free_chat_mic")) {
            Icon(painterResource(R.drawable.ic_ui_mic), contentDescription = "音声入力")
          }
          val canSend = keyLoaded && !keyBusy && active && !busy && !voice.listening && consent && GeminiKeyFormat.isValid(key) && draft.isNotBlank()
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

/** Locally typed presentation. No model-provided HTML, links or arbitrary cards. */
@Composable
private fun PopupCommandSummary(raw: String) {
    val c = MaterialTheme.colorScheme
    val command = AssistantParser.parse(raw)
    val (title, value, icon) = when (command) {
        AssistantCommand.Start -> Triple("アイランド", "開始", R.drawable.ic_ui_play)
        AssistantCommand.Stop -> Triple("アイランド", "停止", R.drawable.ic_ui_activity)
        is AssistantCommand.Duration -> Triple("表示時間", "${command.duration.seconds / 60}分", R.drawable.ic_ui_timer)
        is AssistantCommand.Mode -> Triple("表示モード", if (command.mode == DisplayMode.STANDARD) "Standard" else "Always-On", R.drawable.ic_ui_smartphone)
        is AssistantCommand.Label -> Triple("ひとこと", command.label.ifEmpty { "消去" }, R.drawable.ic_ui_message_square)
        is AssistantCommand.Profile -> Triple("プロファイル", command.slot.number.toString(), R.drawable.ic_ui_shapes)
        else -> Triple("操作候補", raw, R.drawable.ic_ui_info)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(38.dp).background(c.surfaceVariant, IosContinuousShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = c.primary)
        }
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        Text(value, Modifier.weight(1f), textAlign = TextAlign.End,
            style = MaterialTheme.typography.titleMedium, color = c.onSurface, fontWeight = FontWeight.SemiBold)
    }
}
