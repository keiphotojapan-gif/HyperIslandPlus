package jp.keiphoto.hyperisland.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.Conflict
import jp.keiphoto.hyperisland.core.Decision
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.FocusAccess
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleIcon
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.island.ProbeRuntime
import jp.keiphoto.hyperisland.island.drawableId
import jp.keiphoto.hyperisland.island.label
import jp.keiphoto.hyperisland.platform.BuildIdentity
import dev.liquiddroid.portable.RuneBackdrop
import dev.liquiddroid.portable.runeGlass

@Composable
private fun Glyph(id: Int, tint: Color = MaterialTheme.colorScheme.onSurface, size: Int = 22) {
    Icon(painterResource(id), contentDescription = null, tint = tint, modifier = Modifier.size(size.dp))
}

@Composable
fun IosTabs(page: String, navigate: (String) -> Unit, backdrop: RuneBackdrop?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Row(modifier.runeGlass(backdrop, RoundedCornerShape(36.dp), c.surface.copy(alpha = .76f), c.surface, 18.dp)
        .padding(5.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(Triple("home", "ホーム", R.drawable.ic_ui_house), Triple("settings", "設定", R.drawable.ic_ui_settings)).forEach { (key, title, icon) ->
            val chosen = page == key
            val tint = if (chosen) c.primary else c.onSurfaceVariant
            Column(Modifier.weight(1f).clip(RoundedCornerShape(30.dp))
                .background(if (chosen) c.primary.copy(alpha = .12f) else Color.Transparent)
                .selectable(chosen, role = Role.Tab, onClick = { navigate(key) })
                .heightIn(min = 58.dp).padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Glyph(icon, tint, 24)
                Text(title, color = tint, style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium)
            }
        }
    }
}

@Composable private fun Header(title: String, back: (() -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (back != null) TextButton(onClick = back, contentPadding = PaddingValues(start = 0.dp, end = 12.dp)) {
            Glyph(R.drawable.ic_ui_arrow_left, MaterialTheme.colorScheme.primary, 20)
            Spacer(Modifier.width(5.dp)); Text("設定")
        }
        Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable private fun Group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (title != null) Text(title, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()) {
            Column(content = content)
        }
    }
}

@Composable private fun Separator() {
    HorizontalDivider(Modifier.padding(start = 16.dp), thickness = .5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f))
}

@Composable private fun Item(
    title: String, detail: String? = null, icon: Int? = null, chosen: Boolean? = null,
    enabled: Boolean = true, action: (() -> Unit)? = null
) {
    val c = MaterialTheme.colorScheme
    val tap = when {
        action == null -> Modifier
        chosen != null -> Modifier.selectable(chosen, enabled = enabled, role = Role.RadioButton, onClick = action)
        else -> Modifier.clickable(enabled = enabled, role = Role.Button, onClick = action)
    }
    Row(Modifier.fillMaxWidth().then(tap).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null) Glyph(icon, c.primary, 22)
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) c.onSurface else c.onSurfaceVariant)
        if (detail != null) Text(detail, Modifier.weight(.8f, fill = false), textAlign = TextAlign.End,
            color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        if (chosen == true) Glyph(R.drawable.ic_ui_check, c.primary, 20)
        else if (action != null && chosen == null) Glyph(R.drawable.ic_ui_chevron_right, c.onSurfaceVariant, 16)
    }
}

@Composable private fun Toggle(title: String, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked, change, enabled = enabled, colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = IosPalette.green(isSystemInDarkTheme()),
            checkedBorderColor = Color.Transparent, uncheckedThumbColor = Color.White,
            uncheckedTrackColor = c.surfaceVariant, uncheckedBorderColor = Color.Transparent))
    }
}

@Composable private fun Footnote(value: String) {
    Text(value, Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall)
}

private fun DisplayMode.title() = if (this == DisplayMode.STANDARD) "Standard" else "Always-On"
private fun timeLabel(seconds: Int) = "%d:%02d".format(java.util.Locale.ROOT, seconds.coerceAtLeast(0) / 60, seconds.coerceAtLeast(0) % 60)

@Composable
fun HomePage(state: ProbeRuntime.Snapshot, mode: DisplayMode, idle: IdleSettings, canStart: Boolean, canStop: Boolean,
             start: () -> Unit, stop: () -> Unit, settings: () -> Unit, diagnostics: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val widthFraction by animateFloatAsState(if (state.running && !state.waitingForRestore) .68f else .48f,
        spring(dampingRatio = .85f, stiffness = 300f), label = "preview")
    val status = when {
        state.waitingForRestore -> "復帰待ち"
        state.running -> "表示要求中"
        state.refreshPending -> "確認中"
        state.decision == Decision.READY -> "準備完了"
        else -> "設定を確認"
    }
    Header("Hyper Island+")
    Surface(color = c.surface, shape = RoundedCornerShape(30.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth(widthFraction).height(48.dp).clip(CircleShape).background(Color.Black)) {
                    val icon = if (mode == DisplayMode.STANDARD) IdleIcon.CLASSIC else idle.icon
                    Image(painterResource(icon.drawableId()), null, Modifier.align(Alignment.CenterStart).padding(start = 15.dp).size(23.dp))
                    Box(Modifier.align(Alignment.Center).size(9.dp).background(Color(0xFF27272A), CircleShape))
                }
            }
            Text(status, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            if (state.running) Text(timeLabel(state.secondsRemaining), style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.SemiBold)
            else Text("プレビュー", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            Button(onClick = if (canStop) stop else start, enabled = canStop || canStart,
                shape = CircleShape, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (canStop) c.surfaceVariant else IosPalette.prominent(isSystemInDarkTheme()),
                    contentColor = if (canStop) c.onSurface else c.onPrimary)) {
                Glyph(if (canStop) R.drawable.ic_ui_square else R.drawable.ic_ui_power,
                    if (canStop) c.onSurface else c.onPrimary, 20)
                Spacer(Modifier.width(8.dp))
                Text(if (canStop) "停止" else "開始", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    Group {
        Item("表示モード", mode.title(), icon = R.drawable.ic_ui_settings, action = settings)
        if (mode == DisplayMode.ALWAYS_ON) {
            Separator()
            Item("表示時間", "${idle.duration.seconds / 60}分", action = settings)
        }
    }
    if (state.decision != Decision.READY && !state.running && !state.refreshPending) {
        Group { Item("通知と接続を確認", icon = R.drawable.ic_ui_activity, action = diagnostics) }
    }
}

@Composable
fun SettingsPage(mode: DisplayMode, idle: IdleSettings, glass: Boolean, editable: Boolean, canSave: Boolean,
                 setMode: (DisplayMode) -> Unit, setDuration: (IdleDuration) -> Unit, setIcon: (IdleIcon) -> Unit,
                 setRestore: (Boolean) -> Unit, setGlass: (Boolean) -> Unit, diagnostics: () -> Unit, about: () -> Unit) {
    Header("設定")
    Group("表示モード") {
        Column(Modifier.selectableGroup()) {
            DisplayMode.entries.forEachIndexed { i, value ->
                if (i > 0) Separator()
                Item(value.title(), if (value == DisplayMode.STANDARD) "60秒" else "10〜60分",
                    chosen = mode == value, enabled = editable, action = { setMode(value) })
            }
        }
    }
    if (mode == DisplayMode.ALWAYS_ON) {
        Group("表示時間") {
            Column(Modifier.selectableGroup()) {
                IdleDuration.entries.forEachIndexed { i, value ->
                    if (i > 0) Separator()
                    Item("${value.seconds / 60}分", chosen = idle.duration == value,
                        enabled = editable, action = { setDuration(value) })
                }
            }
        }
        Group("アイコン") {
            Column(Modifier.selectableGroup()) {
                IdleIcon.entries.forEachIndexed { i, value ->
                    if (i > 0) Separator()
                    Item(value.label(), icon = value.drawableId(), chosen = idle.icon == value,
                        enabled = editable, action = { setIcon(value) })
                }
            }
        }
        Group { Toggle("自動復帰", idle.autoResume, editable, setRestore) }
        Footnote("純正機能の終了後、設定した時間内で最大3回復帰します。")
    }
    Group("外観") {
        Toggle("Liquid Glass", glass, canSave, setGlass)
    }
    Group("その他") {
        Item("通知・診断", icon = R.drawable.ic_ui_activity, action = diagnostics)
        Separator()
        Item("このアプリについて", action = about)
    }
}

@Composable
fun DiagnosticsPage(state: ProbeRuntime.Snapshot, listenerGranted: Boolean?, observation: String, identity: BuildIdentity?,
                    packageName: String, back: () -> Unit, refresh: () -> Unit, appNotifications: () -> Unit,
                    listenerSettings: () -> Unit, appInfo: () -> Unit, focusSettings: () -> Unit,
                    record: (Boolean) -> Unit, clear: () -> Unit) {
    Header("通知・診断", back)
    Group("状態") {
        Item("Focusプロトコル", state.capability?.protocol?.toString() ?: "未確認")
        Separator()
        Item("Focus通知", when (state.capability?.focus) { FocusAccess.GRANTED -> "許可済み"; FocusAccess.DENIED -> "未許可"; else -> "不明" })
        Separator()
        Item("アプリ通知", when (state.capability?.notifications) { true -> "有効"; false -> "無効"; null -> "未確認" })
        Separator()
        Item("通知アクセス", if (state.connected) "接続済み" else "未接続")
        Separator()
        Item("アクセス許可", when { state.connected || listenerGranted == true -> "許可済み"; listenerGranted == false -> "未許可"; else -> "不明" })
        Separator()
        Item("競合候補", when (state.conflict) { Conflict.CLEAR -> "観測範囲でなし"; Conflict.RESERVED -> "純正優先"; Conflict.UNKNOWN -> "不明" })
        Separator()
        Item("診断情報を更新", enabled = !state.refreshPending, action = refresh)
    }
    Footnote((state.decision?.label() ?: "端末状態を確認してください") + "\n" + state.status)
    if (state.running && state.mode == DisplayMode.ALWAYS_ON) Footnote("復帰 ${state.restoreCount} / 3 回")
    Group("権限") {
        Item("アプリ通知", action = appNotifications)
        Separator()
        Item("通知アクセス", action = listenerSettings)
        Separator()
        Item("アプリ情報・制限付き設定", action = appInfo)
        Separator()
        Item("Focus通知・チャンネル", action = focusSettings)
    }
    Footnote("制限付き設定はAndroidのアプリ情報から許可してください。")
    Group("実機観測") {
        Item("表示された", enabled = state.canRecordResult, action = { record(true) })
        Separator()
        Item("表示なし", enabled = state.canRecordResult, action = { record(false) })
        Separator()
        Item("観測結果を消去", action = clear)
    }
    Footnote(observation + "\n通知要求と実際の純正描画は別です。")
    Group("端末・更新情報") {
        Item("端末", "${Build.MANUFACTURER} ${Build.MODEL}")
        Separator()
        Item("Android", "${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
        Separator()
        Item("ROM", Build.DISPLAY)
        Separator()
        Item("バージョン", identity?.versionName ?: "取得不可")
        Separator()
        Item("コード", identity?.versionCode?.toString() ?: "取得不可")
        Separator()
        Item("ビルド", when (identity?.debuggable) { true -> "デバッグ"; false -> "非デバッグ"; null -> "取得不可" })
        Separator()
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("パッケージ", style = MaterialTheme.typography.bodySmall)
            SelectionContainer { Text(packageName, style = MaterialTheme.typography.bodyMedium) }
            Text("署名証明書 SHA-256", style = MaterialTheme.typography.bodySmall)
            SelectionContainer { Text(identity?.certificateSha256?.ifEmpty { listOf("取得不可") }?.joinToString("\n") ?: "取得不可",
                fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall) }
        }
    }
    Footnote("通知の本文・送信者・曲名は保存しません。純正アイランドの実際の描画時間はHyperOSが決定します。")
}

@Composable
fun AboutPage(version: String, back: () -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf<String?>(null) }
    Header("このアプリについて", back)
    Group {
        Item("Hyper Island+", version)
        Separator()
        Item("独立したAndroidアプリ")
    }
    Footnote("Apple・Xiaomiの公式アプリではありません。")
    Group("オープンソースライセンス") {
        listOf("LiquidDroid" to "LiquidDroid-LICENSE.txt", "Glasmio" to "Glasmio-LICENSE.txt",
            "Glasmio 第三者通知" to "Glasmio-NOTICES.txt", "Inter" to "Inter-OFL.txt",
            "Lucide" to "Lucide-LICENSE.txt").forEachIndexed { i, (name, file) ->
            if (i > 0) Separator()
            Item(name, action = { expanded = if (expanded == file) null else file })
            if (expanded == file) {
                val license = remember(file) { runCatching { context.assets.open("licenses/$file").bufferedReader().use { it.readText() } }.getOrDefault("ライセンスを読み込めませんでした") }
                SelectionContainer { Text(license, Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
