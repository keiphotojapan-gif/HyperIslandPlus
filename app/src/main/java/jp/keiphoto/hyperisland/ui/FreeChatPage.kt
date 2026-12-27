package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.*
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
    complete: suspend (String, List<ChatMessage>) -> ChatAnswer = { key, messages -> OpenRouterClient.complete(key, messages) }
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

    fun send() {
        if (busy || !consent || !FreeChat.validKey(key) || draft.isBlank() || draft.length > FreeChat.MAX_INPUT) return
        val request = FreeChat.requestHistory(history, draft.trim())
        val requestKey = key
        busy = true
        error = null
        proposal = null
        scope.launch {
            try {
                val answer = complete(requestKey, request)
                history = (request + ChatMessage(ChatRole.ASSISTANT, answer.text)).takeLast(FreeChat.MAX_HISTORY)
                proposal = answer.proposal
                draft = ""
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

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Hyper Intelligence", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = c.onBackground)
            Text("OpenRouter · 無料モデルのみ", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(enabled = !busy, onClick = { history = emptyList(); proposal = null; draft = ""; error = null }) { Text("履歴消去") }
    }
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = key, onValueChange = {
                if (it.length <= 256) { key = it.trim(); history = emptyList(); proposal = null; error = null }
            }, enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                label = { Text("OpenRouter APIキー") }, modifier = Modifier.fillMaxWidth().testTag("free_chat_key"),
                shape = IosContinuousShape(16.dp))
            TextButton(enabled = !busy, onClick = {
                runCatching { uriHandler.openUri("https://openrouter.ai/keys") }
                    .onFailure { error = "ブラウザで openrouter.ai/keys を開いてください。" }
            }) { Text("無料APIキーを発行") }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, enabled = !busy, onCheckedChange = {
                    consent = it
                    if (!it) { history = emptyList(); proposal = null; draft = ""; error = null }
                }, modifier = Modifier.testTag("free_chat_consent"))
                Text("入力と直近の会話をOpenRouterおよびAI提供元へ送信することに同意する。",
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
            }
            Text("キー・履歴は画面を離れると破棄します。個人情報や秘密は入力しないでください。",
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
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
    OutlinedTextField(value = draft, onValueChange = { if (it.length <= FreeChat.MAX_INPUT) draft = it },
        enabled = !busy, label = { Text("メッセージ") }, minLines = 1, maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("free_chat_input"), shape = IosContinuousShape(22.dp))
    IosActionButton("送信", R.drawable.ic_ui_play, !busy && consent && FreeChat.validKey(key) && draft.isNotBlank(),
        true, { send() }, Modifier.fillMaxWidth())
    Text("無料モデルが利用できない場合は停止します。端末内の文字操作は通信なしでも利用できます。音声認識は端末の認識サービスに依存します。",
        color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}
