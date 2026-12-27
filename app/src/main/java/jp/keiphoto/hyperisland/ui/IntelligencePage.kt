package jp.keiphoto.hyperisland.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.AssistantAvailability
import jp.keiphoto.hyperisland.core.AssistantCommand
import jp.keiphoto.hyperisland.core.AssistantParser
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.core.ProfileSlot
import jp.keiphoto.hyperisland.island.ProbeRuntime

private fun AssistantCommand.summary(): String = when (this) {
    AssistantCommand.Start -> "現在の設定で表示を開始"
    AssistantCommand.Stop -> "表示を停止"
    AssistantCommand.Status -> "現在の状態を確認"
    AssistantCommand.Help -> "利用可能な操作"
    is AssistantCommand.Mode -> if (mode == DisplayMode.STANDARD) "Standardに変更" else "Always-Onに変更"
    is AssistantCommand.Duration -> "表示時間を ${duration.seconds / 60}分 に変更"
    is AssistantCommand.Label -> if (label.isEmpty()) "ひとことを消去" else "ひとことを「$label」に変更"
    is AssistantCommand.Profile -> "プロファイル ${slot.number} を適用"
}

@Composable
fun IntelligencePage(
    state: ProbeRuntime.Snapshot,
    idle: IdleSettings,
    availability: AssistantAvailability,
    initialDraft: String = "",
    onOpenChat: (() -> Unit)? = null,
    onDraftConsumed: () -> Unit = {},
    onExecute: (AssistantCommand) -> Boolean
) {
    val c = MaterialTheme.colorScheme
    // No saved-state bundle or history for transcripts, and no automatic command execution.
    var draft by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<AssistantCommand?>(null) }
    var response by remember { mutableStateOf("アイランドの操作を入力してください。") }
    var consent by remember { mutableStateOf(false) }
    var voiceOpen by remember { mutableStateOf(false) }
    fun update(value: String) {
        draft = value
        pending = null
        response = "内容を確認してから実行します。"
    }
    LaunchedEffect(initialDraft) {
        if (initialDraft.isNotEmpty()) {
            update(initialDraft)
            onDraftConsumed()
        }
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        voiceOpen = false
        if (result.resultCode == Activity.RESULT_OK) {
            val value = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (value.isNullOrBlank()) response = "音声を認識できませんでした。文字でも入力できます。"
            else if (value.length > 256) response = "認識した文章が長すぎます。短い操作を入力してください。"
            else update(value)
        } else {
            response = "音声入力を終了しました。"
        }
    }
    fun review() {
        pending = null
        when (val command = AssistantParser.parse(draft)) {
            null -> response = "対応していない操作です。下の例から選べます。"
            AssistantCommand.Help -> response = "開始・停止、状態確認、モード、10/30/60分、ひとこと、プロファイル1〜3に対応しています。"
            AssistantCommand.Status -> response = if (state.running) "表示要求中。残り ${state.secondsRemaining}秒。純正の実際の描画は端末で確認してください。"
                else if (state.refreshPending) "端末状態を確認しています。" else "表示要求は停止中です。"
            else -> {
                pending = command
                response = if (availability.allows(command)) "次の操作を実行しますか？" else "現在の状態ではこの操作を実行できません。"
            }
        }
    }
    Text("Intelligence", style = MaterialTheme.typography.headlineLarge, color = c.onBackground,
        fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(30.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val energy by animateFloatAsState(if (pending != null) 1f else if (draft.isNotBlank()) .65f else .35f,
                spring(.85f, 280f), label = "intelligenceOrb")
            Canvas(Modifier.size(116.dp)) {
                val e = energy.coerceIn(0f, 1f)
                val r = size.minDimension * .47f
                drawCircle(Brush.radialGradient(listOf(Color(0xFF167EFF).copy(alpha = .26f + .32f * e), Color.Transparent),
                    center = center, radius = r), radius = r)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFB0F4FF), Color(0xFF2979FF), Color(0xFF7851DC), Color(0xFF17203D)),
                    center = Offset(center.x - r * .22f, center.y - r * .31f), radius = r),
                    radius = r * (.68f + .12f * e))
            }
            Text("Hyper Intelligence", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("端末内コマンドアシスタント", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Text(response, Modifier.fillMaxWidth().testTag("assistant_response"), color = c.onSurface,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (onOpenChat != null) IosActionButton("AIと会話", R.drawable.ic_ui_message_square, !voiceOpen,
        false, onOpenChat, Modifier.fillMaxWidth())
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp),
        modifier = Modifier.fillMaxWidth()) {
        BasicTextField(value = draft, onValueChange = {
            if (it.length <= 256) update(it)
            else { draft = ""; pending = null; response = "256文字以内で入力してください。" }
        }, singleLine = true, enabled = !voiceOpen, textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.primary), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().testTag("assistant_input"),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) Text("例：30分にして", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    inner()
                }
            })
    }
    IosActionButton("音声入力", R.drawable.ic_ui_mic, !voiceOpen, false, { consent = true }, Modifier.fillMaxWidth())
    IosActionButton("確認", R.drawable.ic_ui_check, draft.isNotBlank() && !voiceOpen, true, { review() }, Modifier.fillMaxWidth())
    pending?.let { command ->
        Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(command.summary(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.testTag("assistant_review"))
                IosActionButton("実行", R.drawable.ic_ui_play, availability.allows(command) && !voiceOpen, true, {
                    val accepted = availability.allows(command) && onExecute(command)
                    response = if (accepted) "操作を受け付けました。下の設定・表示要求状態を確認してください。" else "現在の状態では実行できません。"
                    if (accepted) { pending = null; draft = "" }
                }, Modifier.fillMaxWidth())
                TextButton(onClick = { pending = null; response = "操作をキャンセルしました。" }) { Text("キャンセル") }
            }
        }
    }
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("現在の設定", style = MaterialTheme.typography.titleMedium)
            Text(if (availability.mode == DisplayMode.STANDARD) "Standard · 60秒" else
                "Always-On · ${idle.duration.seconds / 60}分 · ${idle.label.ifEmpty { "待機" }}",
                style = MaterialTheme.typography.bodyMedium)
            Text(when { state.running -> "表示要求中"; state.refreshPending -> "確認中"; else -> "停止中" },
                color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
    Text("操作の例", Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            listOf("状態を教えて", "常時表示にして", "30分にして", "ひとことを「撮影中」にして",
                "プロファイル1を適用", "開始して", "停止して").forEach { example ->
                TextButton(onClick = { update(example) }, enabled = !voiceOpen, modifier = Modifier.fillMaxWidth()) {
                    Text(example, color = c.primary)
                }
            }
        }
    }
    Text("この操作画面は端末内で対応コマンドを解釈します。自由会話は「AIと会話」から利用できます。音声は端末の認識サービスに渡り、サービスによって外部送信される場合があります。入力履歴はこのアプリに保存しません。",
        color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 4.dp))
    if (consent) {
        AlertDialog(onDismissRequest = { consent = false },
            title = { Text("音声入力") },
            text = { Text("端末の音声認識サービスを起動します。オフライン認識を優先しますが、サービスによって音声が外部に送信される場合があります。認識結果は確認してから実行できます。") },
            confirmButton = {
                TextButton(onClick = {
                    consent = false
                    pending = null
                    draft = ""
                    response = "音声認識サービスを起動しています。"
                    voiceOpen = true
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
                        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Hyper Intelligence")
                    }
                    runCatching { speech.launch(intent) }.onFailure {
                        voiceOpen = false
                        response = "音声認識サービスを利用できません。文字で入力してください。"
                    }
                }) { Text("音声入力を開始") }
            },
            dismissButton = { TextButton(onClick = { consent = false }) { Text("キャンセル") } })
    }
}
