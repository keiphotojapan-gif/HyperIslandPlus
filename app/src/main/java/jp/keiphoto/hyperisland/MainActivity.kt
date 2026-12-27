package jp.keiphoto.hyperisland

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.keiphoto.hyperisland.core.Conflict
import jp.keiphoto.hyperisland.core.ConflictReason
import jp.keiphoto.hyperisland.core.Decision
import jp.keiphoto.hyperisland.core.FocusAccess
import jp.keiphoto.hyperisland.island.ProbeRuntime
import jp.keiphoto.hyperisland.island.label
import jp.keiphoto.hyperisland.platform.ProbeStore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ProbeRuntime.refresh(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        ProbeRuntime.initialize(this)
        val store = ProbeStore(applicationContext)
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFF8FA8FF), background = Color(0xFF101114), surface = Color(0xFF181A20)) else lightColorScheme(primary = Color(0xFF2850E8), background = Color(0xFFF5F6FA), surface = Color.White)) {
                val state by ProbeRuntime.state.collectAsState()
                val observation by store.observation.collectAsState(initial = "読み込み中")
                val scope = rememberCoroutineScope()
                var error by remember { mutableStateOf<String?>(null) }
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(error) { error?.let { snack.showSnackbar(it); error = null } }
                Scaffold(snackbarHost = { SnackbarHost(snack) }) { insets ->
                    Column(Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("HYPER  /  DEVELOPMENT", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Hyper Island+", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
                        Text("M0 · 純正アイランド技術検証", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Surface(color = Color(0xFF10131B), shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                                    val w = size.width * .53f; val h = 30.dp.toPx()
                                    val x = (size.width-w)/2; val y = (size.height-h)/2
                                    drawRoundRect(Color(0xFF000000), Offset(x,y), Size(w,h), CornerRadius(h/2))
                                    drawCircle(Color(0xFF30333F), 4.dp.toPx(), Offset(size.width/2, size.height/2))
                                    drawCircle(Color(0xFF5178FF), 4.dp.toPx(), Offset(x+16.dp.toPx(),size.height/2))
                                }
                                Text("Native focus probe", color = Color.White, fontWeight = FontWeight.Medium)
                                Text("イメージ図：純正UIの実際の描画はOSが担当", color = Color(0xFFB4B8C4), fontSize = 11.sp)
                            }
                        }
                        Section("01  互換性と権限") {
                            Detail("端末", "${Build.MANUFACTURER} ${Build.MODEL}")
                            Detail("Android", "${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
                            Detail("ROMビルド", Build.DISPLAY)
                            Detail("Focusプロトコル", state.capability?.protocol?.toString() ?: "未確認")
                            Detail("Focus通知", when(state.capability?.focus) { FocusAccess.GRANTED -> "許可済み"; FocusAccess.DENIED -> "未許可"; else -> "不明" })
                            Detail("アプリ通知", when(state.capability?.notifications) { true -> "有効"; false -> "無効"; null -> "未確認" })
                            Detail("通知アクセス", if (state.connected) "接続済み" else "未接続")
                            Detail("競合候補", when(state.conflict) { Conflict.CLEAR -> "観測範囲でなし"; Conflict.RESERVED -> "あり（純正優先）"; Conflict.UNKNOWN -> "不明" })
                            Detail("判定理由", when(state.conflictReason) { ConflictReason.CLEAR -> "観測信号なし"; ConflictReason.AUDIO_ACTIVE -> "音声再生中"; ConflictReason.CALL_OR_AUDIO_MODE -> "通話・音声モード"; ConflictReason.MEDIA_NOTIFICATION -> "停止後・残存カードの確認中"; ConflictReason.MEDIA_SESSION -> "メディア再生動作中"; ConflictReason.MEDIA_IDLE -> "残存カードのみ（再生なし）"; ConflictReason.NATIVE_FOCUS -> "他のFocus通知"; ConflictReason.SYSTEM_EVENT -> "システムイベント"; ConflictReason.SETTLING -> "安定確認中（2秒）"; ConflictReason.OBSERVATION_UNAVAILABLE -> "観測不可" })
                            if (state.conflictReason == ConflictReason.MEDIA_NOTIFICATION || state.conflictReason == ConflictReason.SETTLING) Text("音楽の停止・残存通知を確認中です。状態が安定すると自動的に再判定します。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("通知の本文・送信者・楽曲名などは保存しません。純正アイランドの実描画を直接検出する機能ではありません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { if (Build.VERSION.SDK_INT >= 33 && state.capability?.notifications != true) requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("アプリ通知の設定") }
                            OutlinedButton(onClick = { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("通知アクセスを設定") }
                            TextButton(onClick = { openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }) { Text("Focus通知・チャンネルの設定を確認") }
                        }
                        Section("02  純正表示テスト") {
                            Text(state.decision?.label() ?: "端末状態を確認してください", fontWeight = FontWeight.Medium)
                            Text("前回の処理：" + state.status, style = MaterialTheme.typography.bodyMedium)
                            if (state.running) {
                                Text("${state.secondsRemaining} 秒", fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                                LinearProgressIndicator(progress = { state.secondsRemaining / 60f }, modifier = Modifier.fillMaxWidth())
                            }
                            Button(onClick = { ProbeRuntime.start(this@MainActivity) }, enabled = state.decision == Decision.READY && !state.running && !state.refreshPending, modifier = Modifier.fillMaxWidth()) { Text("60秒の純正表示テストを開始") }
                            OutlinedButton(onClick = { ProbeRuntime.stop(this@MainActivity) }, enabled = state.running || state.refreshPending, modifier = Modifier.fillMaxWidth()) { Text("停止") }
                            TextButton(onClick = { ProbeRuntime.refresh(this@MainActivity) }, enabled = !state.refreshPending) { Text("診断情報を更新") }
                            Text("送信後にホームへ戻り、パンチホール付近を確認。音楽再生などを開始した場合は、検知できた競合に限り自アプリの通知を停止します。自動再投稿は行いません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Section("03  実機観測結果") {
                            Text(observation, style = MaterialTheme.typography.bodyMedium)
                            Text("通知送信と純正描画は別です。実際に見えた結果だけを記録してください。", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { scope.launch { runCatching { store.record(true) }.onFailure { error = "保存できませんでした" } } }, enabled = state.canRecordResult, modifier = Modifier.weight(1f)) { Text("表示された") }
                                OutlinedButton(onClick = { scope.launch { runCatching { store.record(false) }.onFailure { error = "保存できませんでした" } } }, enabled = state.canRecordResult, modifier = Modifier.weight(1f)) { Text("表示なし") }
                            }
                            TextButton(onClick = { scope.launch { runCatching { store.clear() }.onFailure { error = "消去できませんでした" } } }) { Text("観測結果を消去") }
                        }
                        Text("M1：Standard / Always-On、復帰制御はM0実機合格後に実装。AI・オーバーレイ・特権化はこの版に含みません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("非公式・独立した開発プロジェクト / 0.0.3-m0", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); ProbeRuntime.refresh(this) }
    private fun openSettings(action: String) {
        val intent = Intent(action).apply { if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) putExtra(Settings.EXTRA_APP_PACKAGE, packageName) }
        runCatching { startActivity(intent) }.onFailure { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) } }
    }
}
@Composable private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
@Composable private fun Detail(key: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(key, Modifier.weight(.42f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(.58f), style = MaterialTheme.typography.bodyMedium)
    }
}
