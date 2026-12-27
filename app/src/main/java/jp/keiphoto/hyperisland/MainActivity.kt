package jp.keiphoto.hyperisland

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clipToBounds
import dev.liquiddroid.portable.rememberRuneBackdrop
import dev.liquiddroid.portable.runeSource
import dev.liquiddroid.portable.runeGlass
import jp.keiphoto.hyperisland.ui.LiquidScene
import jp.keiphoto.hyperisland.ui.LiquidSection
import jp.keiphoto.hyperisland.ui.LiquidChoiceCard
import jp.keiphoto.hyperisland.ui.LiquidActionDock
import androidx.compose.ui.unit.sp
import jp.keiphoto.hyperisland.core.Conflict
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.DisplayOptions
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.core.IdleIcon
import jp.keiphoto.hyperisland.island.drawableId
import jp.keiphoto.hyperisland.core.Decision
import jp.keiphoto.hyperisland.core.FocusAccess
import jp.keiphoto.hyperisland.island.ProbeRuntime
import jp.keiphoto.hyperisland.island.label
import jp.keiphoto.hyperisland.platform.ProbeStore
import jp.keiphoto.hyperisland.platform.BuildIdentity
import jp.keiphoto.hyperisland.platform.IslandListener
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var listenerGranted by mutableStateOf<Boolean?>(null)
    private fun refreshListenerGrant() {
        listenerGranted = runCatching {
            requireNotNull(getSystemService(NotificationManager::class.java)).isNotificationListenerAccessGranted(ComponentName(this, IslandListener::class.java))
        }.getOrNull()
    }
    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ProbeRuntime.refresh(this) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT))
        ProbeRuntime.initialize(this)
        val store = ProbeStore(applicationContext)
        val identity = BuildIdentity.read(applicationContext)
        refreshListenerGrant()
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFF8FA8FF), background = Color(0xFF101114), surface = Color(0xFF181A20)) else lightColorScheme(primary = Color(0xFF2850E8), background = Color(0xFFF5F6FA), surface = Color.White)) {
                val state by ProbeRuntime.state.collectAsState()
                val observation by store.observation.collectAsState(initial = "読み込み中")
                val selectedMode by store.displayMode.collectAsState(initial = DisplayMode.STANDARD)
                val idleSettings by store.idleSettings.collectAsState(initial = IdleSettings())
                val liquidGlass by store.liquidGlass.collectAsState(initial = false)
                val backdrop = rememberRuneBackdrop()
                val sceneBackdrop = rememberRuneBackdrop()
                var dockHeightPx by remember { mutableIntStateOf(0) }
                val density = LocalDensity.current
                val dockHeight = if (dockHeightPx > 0) with(density) { dockHeightPx.toDp() } else 120.dp
                var savingGlass by remember { mutableStateOf(false) }
                var savingMode by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                var error by remember { mutableStateOf<String?>(null) }
                val snack = remember { SnackbarHostState() }
                LaunchedEffect(error) { error?.let { snack.showSnackbar(it); error = null } }
                val canStart = state.decision == Decision.READY && !state.running && !state.refreshPending && !savingMode
                val canStop = state.running || state.refreshPending
                val startProbe = { ProbeRuntime.start(this@MainActivity, DisplayOptions.from(selectedMode, idleSettings)) }
                val stopProbe = { ProbeRuntime.stop(this@MainActivity) }
                val useLens = liquidGlass && Build.VERSION.SDK_INT >= 31
                val panelBackdrop = if (useLens) sceneBackdrop else null
                val previewActive by animateFloatAsState(if (state.running && !state.waitingForRestore) 1f else 0f, tween(220), label = "requestPreview")
                Scaffold { insets ->
                  BoxWithConstraints(Modifier.fillMaxSize().padding(insets).clipToBounds()) {
                    // Independent scene and scroll sources; no lens samples itself.
                    val useDock = maxHeight >= 300.dp && maxWidth >= 280.dp && density.fontScale <= 1.5f
                    val compactChoices = maxWidth < 350.dp || density.fontScale >= 1.5f
                    val capture = if (useLens && useDock) Modifier.runeSource(backdrop) else Modifier
                    val sceneCapture = if (useLens) Modifier.runeSource(sceneBackdrop) else Modifier
                    LiquidScene(dark, useLens, Modifier.matchParentSize().then(sceneCapture))
                    Box(Modifier.fillMaxSize().then(capture)) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 18.dp, bottom = if (useDock) dockHeight + 16.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("HYPER  /  DEVELOPMENT", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Text("Hyper Island+", fontSize = 34.sp, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
                        Text("M1 · 純正待機表示の開発版", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Box(Modifier.fillMaxWidth().runeGlass(
                            backdrop = panelBackdrop, shape = RoundedCornerShape(28.dp),
                            tint = Color(0xFF10131B).copy(alpha = .88f), fallback = Color(0xFF10131B), blur = 18.dp
                        )) {
                            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Canvas(Modifier.fillMaxWidth().height(80.dp)) {
                                    val w = size.width * (.43f + .10f * previewActive); val h = 30.dp.toPx()
                                    val x = (size.width-w)/2; val y = (size.height-h)/2
                                    drawRoundRect(Color(0xFF000000), Offset(x,y), Size(w,h), CornerRadius(h/2))
                                    drawCircle(Color(0xFF30333F), 4.dp.toPx(), Offset(size.width/2, size.height/2))
                                    drawCircle(Color(0xFF5178FF), 4.dp.toPx(), Offset(x+16.dp.toPx(),size.height/2))
                                }
                                Text(when {
                                    state.waitingForRestore -> "純正優先・復帰待ち"
                                    state.running -> "表示要求中"
                                    else -> "Native focus"
                                }, color = Color.White, fontWeight = FontWeight.Medium)
                                Text("アプリ内の状態イメージ。実際の純正描画はOSが担当", color = Color(0xFFB4B8C4), fontSize = 11.sp)
                            }
                        }
                        LiquidSection("00  外観", panelBackdrop) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text("Liquid Glass", fontWeight = FontWeight.Medium)
                                    Text(if (Build.VERSION.SDK_INT >= 33) "LiquidDroid · GPUぼかしと屈折" else if (Build.VERSION.SDK_INT >= 31) "LiquidDroid · GPUぼかし" else "このAndroidでは不透明表示", style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = liquidGlass, enabled = !savingGlass, onCheckedChange = { enabled ->
                                    savingGlass = true
                                    scope.launch {
                                        try { store.saveLiquidGlass(enabled) } catch (_: Exception) { error = "外観設定を保存できませんでした" } finally { savingGlass = false }
                                    }
                                })
                            }
                            Text("設定パネルはアプリ内の背景を、操作バーはスクロール内容を直接サンプリングします。OFFで不透明に戻ります。純正アイランドはOSが描画します。", style = MaterialTheme.typography.bodySmall)
                            Text("LiquidDroid portable / Apache-2.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LiquidSection("01  互換性と権限", panelBackdrop) {
                            Detail("端末", "${Build.MANUFACTURER} ${Build.MODEL}")
                            Detail("Android", "${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
                            Detail("ROMビルド", Build.DISPLAY)
                            Detail("Focusプロトコル", state.capability?.protocol?.toString() ?: "未確認")
                            Detail("Focus通知", when(state.capability?.focus) { FocusAccess.GRANTED -> "許可済み"; FocusAccess.DENIED -> "未許可"; else -> "不明" })
                            Detail("アプリ通知", when(state.capability?.notifications) { true -> "有効"; false -> "無効"; null -> "未確認" })
                            Detail("通知アクセス", if (state.connected) "接続済み" else "未接続")
                            Detail("通知アクセスの許可", when { state.connected -> "許可済み"; listenerGranted == true -> "許可済み"; listenerGranted == false -> "未許可"; else -> "未確認" })
                            Detail("競合候補", when(state.conflict) { Conflict.CLEAR -> "観測範囲でなし"; Conflict.RESERVED -> "あり（純正優先）"; Conflict.UNKNOWN -> "不明" })
                            Text("通知の本文・送信者・楽曲名などは保存しません。純正アイランドの実描画を直接検出する機能ではありません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(onClick = { if (Build.VERSION.SDK_INT >= 33 && state.capability?.notifications != true) requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) else openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("アプリ通知の設定") }
                            if (!state.connected && listenerGranted != true) {
                                OutlinedButton(onClick = { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("通知アクセスを設定") }
                                Text("Androidが制限付き設定を表示する場合は、アプリ情報から自分で許可してください。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }) { Text("アプリ情報を開く") }
                            } else if (!state.connected) {
                                Text("通知アクセスは許可済みです。サービスが未接続のため診断情報を更新してください。許可をやり直す必要があるとは限りません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { openSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) { Text("接続設定を確認") }
                            }
                            TextButton(onClick = { openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }) { Text("Focus通知・チャンネルの設定を確認") }
                        }
                        LiquidSection("02  表示モード", panelBackdrop) {
                            DisplayMode.entries.chunked(if (compactChoices) 1 else 2).forEach { group ->
                              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                group.forEach { mode ->
                                    LiquidChoiceCard(chosen = selectedMode == mode, onClick = {
                                        savingMode = true
                                        scope.launch {
                                            try { store.saveMode(mode) } catch (_: Exception) { error = "設定を保存できませんでした" } finally { savingMode = false }
                                        }
                                    }, enabled = !state.running && !state.refreshPending && !savingMode, modifier = Modifier.weight(1f)) {
                                        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                            Canvas(Modifier.fillMaxWidth().height(76.dp)) {
                                                val w = size.width * .64f; val h = 68.dp.toPx()
                                                val x = (size.width-w)/2; val y = (size.height-h)/2
                                                drawRoundRect(Color(0xFF344B7D), Offset(x,y), Size(w,h), CornerRadius(12.dp.toPx()))
                                                if (mode == DisplayMode.ALWAYS_ON) {
                                                    val pill = w * .70f
                                                    drawRoundRect(Color.Black, Offset((size.width-pill)/2,y+5.dp.toPx()), Size(pill,12.dp.toPx()), CornerRadius(6.dp.toPx()))
                                                }
                                                drawCircle(Color.Black, 3.dp.toPx(), Offset(size.width/2,y+11.dp.toPx()))
                                            }
                                            Text(if (mode == DisplayMode.STANDARD) "Standard" else "Always-On", fontWeight = FontWeight.SemiBold, color = if (selectedMode == mode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                            Text(if (mode == DisplayMode.STANDARD) "60秒" else "10〜60分", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                              }
                            }
                            if (selectedMode == DisplayMode.ALWAYS_ON) {
                                val editable = !state.running && !state.refreshPending && !savingMode
                                Text("待機アイコン", fontWeight = FontWeight.Medium)
                                IdleIcon.entries.chunked(if (compactChoices) 1 else 2).forEach { group ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        group.forEach { icon ->
                                            val selected = idleSettings.icon == icon
                                            LiquidChoiceCard(chosen = selected, onClick = {
                                                savingMode = true
                                                scope.launch {
                                                    try { store.saveIdleIcon(icon) } catch (_: Exception) { error = "設定を保存できませんでした" } finally { savingMode = false }
                                                }
                                            }, enabled = editable, modifier = Modifier.weight(1f)) {
                                                Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Surface(color = Color.Black, shape = RoundedCornerShape(18.dp)) {
                                                        Box(Modifier.size(width = 76.dp, height = 36.dp), contentAlignment = Alignment.Center) {
                                                            Image(painterResource(icon.drawableId()), contentDescription = null, modifier = Modifier.size(24.dp))
                                                        }
                                                    }
                                                    Text(icon.label(), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                                                    if (selected) Text("選択中", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                                Text("選択した画像を純正Focus通知に送信します。Standardは従来アイコン固定。実際の見え方はOSによって異なります。", style = MaterialTheme.typography.bodySmall)
                                Text("表示要求時間", fontWeight = FontWeight.Medium)
                                IdleDuration.entries.chunked(if (compactChoices) 1 else 3).forEach { group ->
                                  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    group.forEach { duration ->
                                        FilterChip(selected = idleSettings.duration == duration, enabled = editable, onClick = {
                                            savingMode = true
                                            scope.launch {
                                                try { store.saveIdleDuration(duration) } catch (_: Exception) { error = "設定を保存できませんでした" } finally { savingMode = false }
                                            }
                                        }, label = { Text("${duration.seconds / 60}分") }, modifier = Modifier.weight(1f))
                                    }
                                  }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Column(Modifier.weight(1f)) {
                                        Text("純正機能の終了後に復帰", fontWeight = FontWeight.Medium)
                                        Text("初期OFF・最大3回・同じ試験期限内", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = idleSettings.autoResume, enabled = editable, onCheckedChange = { enabled ->
                                        savingMode = true
                                        scope.launch {
                                            try { store.saveAutoResume(enabled) } catch (_: Exception) { error = "設定を保存できませんでした" } finally { savingMode = false }
                                        }
                                    })
                                }
                                Text("既存の競合判定が予約中からREADYに戻り、権限を再確認できた場合だけ復帰します。通知消去、消灯、権限喪失、期限切れでは終了します。", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("実際のアイランド描画と表示時間はHyperOSが決定します。永久表示ではありません。", style = MaterialTheme.typography.bodySmall)
                        }
                        LiquidSection("03  純正表示テスト", panelBackdrop) {
                            Text(state.decision?.label() ?: "端末状態を確認してください", fontWeight = FontWeight.Medium)
                            Text(state.status, style = MaterialTheme.typography.bodyMedium)
                            if (state.running) {
                                if (state.waitingForRestore) Text("純正優先・復帰待ち", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                Text("${state.secondsRemaining / 60}:${(state.secondsRemaining % 60).toString().padStart(2, '0')}", fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                                if (state.mode == DisplayMode.ALWAYS_ON) Text("復帰 ${state.restoreCount} / 3 回", style = MaterialTheme.typography.bodySmall)
                                LinearProgressIndicator(progress = { (state.secondsRemaining.toFloat() / state.sessionDurationSeconds).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            }
                            if (!useDock) {
                                Button(onClick = startProbe, enabled = canStart, modifier = Modifier.fillMaxWidth()) { Text(if (selectedMode == DisplayMode.STANDARD) "60秒の純正表示テストを開始" else "待機表示を開始（${idleSettings.duration.seconds / 60}分）") }
                                OutlinedButton(onClick = stopProbe, enabled = canStop, modifier = Modifier.fillMaxWidth()) { Text("停止") }
                            } else {
                                Text("画面下部の操作バーから開始・停止できます。", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { refreshListenerGrant(); ProbeRuntime.refresh(this@MainActivity) }, enabled = !state.refreshPending) { Text("診断情報を更新") }
                            Text("ホームで純正表示を確認。音楽などの競合時は初期版の判定で自通知を取り下げます。復帰がOFFの場合はそのまま終了します。ONでも消灯・通知消去・期限切れ後の再投稿は行いません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LiquidSection("04  実機観測結果", panelBackdrop) {
                            Text(observation, style = MaterialTheme.typography.bodyMedium)
                            Text("通知送信と純正描画は別です。実際に見えた結果だけを記録してください。", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { scope.launch { runCatching { store.record(true) }.onFailure { error = "保存できませんでした" } } }, enabled = state.canRecordResult, modifier = Modifier.weight(1f)) { Text("表示された") }
                                OutlinedButton(onClick = { scope.launch { runCatching { store.record(false) }.onFailure { error = "保存できませんでした" } } }, enabled = state.canRecordResult, modifier = Modifier.weight(1f)) { Text("表示なし") }
                            }
                            TextButton(onClick = { scope.launch { runCatching { store.clear() }.onFailure { error = "消去できませんでした" } } }) { Text("観測結果を消去") }
                        }
                        LiquidSection("05  アプリの更新情報", panelBackdrop) {
                            Detail("バージョン", identity?.versionName ?: "取得不可")
                            Detail("バージョンコード", identity?.versionCode?.toString() ?: "取得不可")
                            Detail("パッケージ", packageName)
                            Detail("ビルド種別", when (identity?.debuggable) { true -> "デバッグ"; false -> "非デバッグ"; null -> "取得不可" })
                            Text("署名証明書 SHA-256", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SelectionContainer {
                                Text(identity?.certificateSha256?.ifEmpty { listOf("取得不可") }?.joinToString("\n") ?: "取得不可", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("前後のAPKでパッケージ名と署名証明書が一致し、バージョンコードが増加していれば通常の上書き更新が可能です。表示しているのは公開証明書の指紋であり、秘密鍵ではありません。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("M1 開発版：待機アイコン・表示時間・任意の復帰制御を検証。永久表示・AI・特権化は未実装。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("非公式・独立した開発プロジェクト / 0.1.0-m1-alpha07", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    }
                    if (useDock) {
                        LiquidActionDock(
                            backdrop = if (useLens) backdrop else null,
                            modeLabel = if (state.running) {
                                if (state.waitingForRestore) "純正優先・復帰待ち" else "表示要求中 · ${state.secondsRemaining}秒"
                            } else if (selectedMode == DisplayMode.STANDARD) "Standard · 60秒" else "Always-On · ${idleSettings.duration.seconds / 60}分",
                            canStart = canStart, canStop = canStop,
                            onStart = startProbe, onStop = stopProbe,
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .onSizeChanged { dockHeightPx = it.height }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    SnackbarHost(snack, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (useDock) dockHeight else 0.dp))
                  }
                }
            }
        }
    }
    override fun onResume() { super.onResume(); refreshListenerGrant(); ProbeRuntime.refresh(this) }
    private fun openSettings(action: String) {
        val intent = Intent(action).apply { if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) putExtra(Settings.EXTRA_APP_PACKAGE, packageName); if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) data = Uri.parse("package:$packageName") }
        runCatching { startActivity(intent) }.onFailure { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) } }
    }
}
@Composable private fun Detail(key: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(key, Modifier.weight(.42f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(.58f), style = MaterialTheme.typography.bodyMedium)
    }
}
