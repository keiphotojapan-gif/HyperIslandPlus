package jp.keiphoto.hyperisland.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.Conflict
import jp.keiphoto.hyperisland.core.Decision
import jp.keiphoto.hyperisland.core.DisplayMode
import jp.keiphoto.hyperisland.core.FocusAccess
import jp.keiphoto.hyperisland.core.IdleDuration
import jp.keiphoto.hyperisland.core.IdleIcon
import jp.keiphoto.hyperisland.core.IdleSettings
import jp.keiphoto.hyperisland.core.ProfileSlot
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
    val shell = if (backdrop != null) Modifier.runeGlass(backdrop, RoundedCornerShape(36.dp), c.surface.copy(alpha = .76f), c.surface, 5.dp)
        else Modifier.clip(RoundedCornerShape(36.dp)).background(c.surface)
    BoxWithConstraints(modifier.then(shell).padding(5.dp)) {
        val segmentWidth = ((maxWidth - 8.dp) / 3).coerceAtLeast(0.dp)
        val selectedIndex = when (page) { "intelligence" -> 1; "settings" -> 2; else -> 0 }
        val selectionX by animateDpAsState((segmentWidth + 4.dp) * selectedIndex,
            spring(dampingRatio = .85f, stiffness = 420f), label = "tabSelection")
        Box(Modifier.matchParentSize()) {
            Box(Modifier.offset(x = selectionX).width(segmentWidth).fillMaxHeight()
                .clip(CircleShape).background(c.surfaceVariant))
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(Triple("home", "ホーム", R.drawable.ic_ui_house),
                Triple("intelligence", "AI操作", R.drawable.ic_idle_spark),
                Triple("settings", "設定", R.drawable.ic_ui_settings)).forEach { (key, title, icon) ->
                val chosen = page == key
                val tint = if (chosen) c.primary else c.onSurfaceVariant
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(if (pressed) .94f else 1f, spring(.8f, 500f), label = "tabPress")
                Column(Modifier.weight(1f).testTag("tab_$key")
                    .graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
                    .selectable(chosen, interactionSource = interaction, indication = null, role = Role.Tab, onClick = { navigate(key) })
                    .heightIn(min = 56.dp).padding(vertical = 7.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Glyph(icon, tint, 23)
                    Text(title, color = tint, style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}

@Composable private fun Header(title: String) {
    Text(title, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable private fun Group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (title != null) Text(title, Modifier.padding(start = 16.dp, bottom = 1.dp), style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface,
            shape = IosContinuousShape(26.dp),
            modifier = Modifier.fillMaxWidth()) {
            Column(content = content)
        }
    }
}

@Composable private fun Separator(withIcon: Boolean = false) {
    HorizontalDivider(Modifier.padding(start = if (withIcon) 62.dp else 20.dp, end = 20.dp),
        thickness = .5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .82f))
}

@Composable private fun IconTile(icon: Int, color: Color) {
    Box(Modifier.size(30.dp).clip(IosContinuousShape(8.dp)).background(color), contentAlignment = Alignment.Center) {
        // Choose a contrasting glyph on bright yellow/green/cyan tiles, white on darker tones.
        Glyph(icon, if (color.red * .2126f + color.green * .7152f + color.blue * .0722f > .67f) Color.Black else Color.White, 19)
    }
}

/** Every interactive row reserves the same 20dp accessory column, even an unchecked choice.
 *  Value text fills its assigned width and aligns at the END, never the row's intrinsic midpoint.
 */
@Composable private fun Item(
    title: String, detail: String? = null, icon: Int? = null, chosen: Boolean? = null,
    enabled: Boolean = true, action: (() -> Unit)? = null, iconColor: Color? = null
) {
    val c = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val highlight by animateFloatAsState(if (pressed && enabled) 1f else 0f, label = "rowHighlight")
    val tap = when {
        action == null -> Modifier
        chosen != null -> Modifier.selectable(chosen, interactionSource = interaction, indication = null, enabled = enabled, role = Role.RadioButton, onClick = action)
        else -> Modifier.clickable(interaction, null, enabled = enabled, role = Role.Button, onClick = action)
    }
    val titleColor = if (enabled) c.onSurface else c.onSurfaceVariant
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal, fontFeatureSettings = "tnum")
    Row(Modifier.fillMaxWidth().background(c.surfaceVariant.copy(alpha = .65f * highlight.coerceIn(0f, 1f)))
        .then(tap).heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null) IconTile(icon, iconColor ?: c.primary)
        BoxWithConstraints(Modifier.weight(1f)) {
            val stack = detail != null && (maxWidth < 200.dp || LocalDensity.current.fontScale >= 1.5f)
            if (stack) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
                    Text(requireNotNull(detail), Modifier.fillMaxWidth().testTag("ios_row_value"),
                        color = c.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            } else if (detail != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium, color = titleColor)
                    Text(detail, Modifier.weight(.92f, fill = true).testTag("ios_row_value"), textAlign = TextAlign.End,
                        color = c.onSurfaceVariant, style = valueStyle)
                }
            } else {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
            }
        }
        if (chosen != null || action != null) {
            Box(Modifier.width(20.dp).heightIn(min = 24.dp).testTag("ios_row_accessory"),
                contentAlignment = Alignment.CenterEnd) {
                if (chosen == true) Glyph(R.drawable.ic_ui_check, c.primary, 20)
                else if (chosen == null && action != null) Glyph(R.drawable.ic_ui_chevron_right, c.onSurfaceVariant.copy(alpha = .75f), 16)
            }
        }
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
             start: () -> Unit, stop: () -> Unit, settings: () -> Unit, durationSettings: () -> Unit, diagnostics: () -> Unit, labelSettings: () -> Unit, profileSettings: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val widthFraction by animateFloatAsState(if (state.running && !state.waitingForRestore) .68f else .48f,
        spring(dampingRatio = .85f, stiffness = 300f), label = "preview")
    val dark = isSystemInDarkTheme()
    val status = when {
        state.waitingForRestore -> "復帰待ち"
        state.running -> "表示要求中"
        state.refreshPending -> "確認中"
        state.decision == Decision.READY -> "準備完了"
        else -> "設定を確認"
    }
    val statusIcon = when {
        state.waitingForRestore || state.refreshPending -> R.drawable.ic_ui_refresh_cw
        state.running -> R.drawable.ic_ui_activity
        state.decision == Decision.READY -> R.drawable.ic_ui_circle_check
        else -> R.drawable.ic_ui_info
    }
    val statusTint = when {
        state.waitingForRestore || state.refreshPending -> c.onSurfaceVariant
        state.running -> c.primary
        state.decision == Decision.READY -> IosPalette.green(dark)
        else -> IosPalette.orange(dark)
    }
    Header("Hyper Island+")
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(30.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth(widthFraction.coerceIn(.4f, .75f)).height(48.dp).clip(CircleShape).background(Color.Black)) {
                    val icon = if (mode == DisplayMode.STANDARD) IdleIcon.CLASSIC else idle.icon
                    Image(painterResource(icon.drawableId()), null, Modifier.align(Alignment.CenterStart).padding(start = 15.dp).size(23.dp))
                    Box(Modifier.align(Alignment.Center).size(9.dp).background(Color(0xFF27272A), CircleShape))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Glyph(statusIcon, statusTint, 20)
                Text(status, style = MaterialTheme.typography.headlineSmall,
                    color = c.onSurface, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
            if (state.running) Text(timeLabel(state.secondsRemaining),
                style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum"),
                color = c.onSurface, fontWeight = FontWeight.SemiBold)
            else Text("プレビュー", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            IosActionButton(if (canStop) "停止" else "開始",
                if (canStop) R.drawable.ic_ui_square else R.drawable.ic_ui_power,
                canStop || canStart, !canStop, if (canStop) stop else start, Modifier.fillMaxWidth())
        }
    }
    Group {
        Item("表示モード", mode.title(), icon = R.drawable.ic_ui_smartphone, action = settings, iconColor = IosPalette.indigo(dark))
        if (mode == DisplayMode.ALWAYS_ON) {
            Separator(withIcon = true)
            Item("表示時間", "${idle.duration.seconds / 60}分", icon = R.drawable.ic_ui_timer, action = durationSettings, iconColor = IosPalette.orange(dark))
            Separator(withIcon = true)
            Item("ひとこと", idle.label.ifEmpty { "未設定" }, icon = R.drawable.ic_ui_message_square,
                action = labelSettings, iconColor = IosPalette.teal(dark))
            Separator(withIcon = true)
            Item("プロファイル", icon = R.drawable.ic_ui_shapes, action = profileSettings, iconColor = IosPalette.indigo(dark))
        }
    }
    if (state.decision != Decision.READY && !state.running && !state.refreshPending) {
        Group { Item("通知と接続を確認", icon = R.drawable.ic_ui_bell, action = diagnostics, iconColor = IosPalette.red(dark)) }
    }
}

@Composable
fun SettingsPage(mode: DisplayMode, idle: IdleSettings, glass: Boolean,
                 open: (String) -> Unit) {
    val dark = isSystemInDarkTheme()
    Header("設定")
    Group("アイランド") {
        Item("表示モード", mode.title(), icon = R.drawable.ic_ui_smartphone,
            action = { open("mode") }, iconColor = IosPalette.indigo(dark))
        if (mode == DisplayMode.ALWAYS_ON) {
            Separator(withIcon = true)
            Item("表示時間", "${idle.duration.seconds / 60}分", icon = R.drawable.ic_ui_timer,
                action = { open("duration") }, iconColor = IosPalette.orange(dark))
            Separator(withIcon = true)
            Item("アイコン", idle.icon.label(), icon = R.drawable.ic_ui_shapes,
                action = { open("icons") }, iconColor = IosPalette.purple(dark))
            Separator(withIcon = true)
            Item("ひとこと", idle.label.ifEmpty { "未設定" }, icon = R.drawable.ic_ui_message_square,
                action = { open("label") }, iconColor = IosPalette.teal(dark))
            Separator(withIcon = true)
            Item("自動復帰", if (idle.autoResume) "オン" else "オフ", icon = R.drawable.ic_ui_refresh_cw,
                action = { open("recovery") }, iconColor = IosPalette.green(dark))
            Separator(withIcon = true)
            Item("プロファイル", icon = R.drawable.ic_ui_shapes, action = { open("profiles") }, iconColor = IosPalette.indigo(dark))
        }
    }
    Group {
        Item("外観", if (glass) "Liquid Glass" else "不透明", icon = R.drawable.ic_ui_palette,
            action = { open("appearance") }, iconColor = IosPalette.teal(dark))
    }
    Group("その他") {
        Item("通知・診断", icon = R.drawable.ic_ui_bell, action = { open("diagnostics") }, iconColor = IosPalette.red(dark))
        Separator(withIcon = true)
        Item("このアプリについて", icon = R.drawable.ic_ui_info, action = { open("about") }, iconColor = IosPalette.blue(dark))
    }
}

/** Selecting a saved profile only changes local preferences; publication stays on Home. */
@Composable
fun LiveProfilesPage(
    current: IdleSettings, profiles: Map<ProfileSlot, IdleSettings>, editable: Boolean,
    onSave: (ProfileSlot, Boolean) -> Unit, onApply: (ProfileSlot) -> Unit, onDelete: (ProfileSlot) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var pending by remember { mutableStateOf<Pair<ProfileSlot, Boolean>?>(null) }
    Group("現在の設定") {
        Item(current.label.ifEmpty { "待機" }, "${current.duration.seconds / 60}分",
            icon = current.icon.drawableId(), iconColor = Color.Black)
        Separator(withIcon = true)
        Item("自動復帰", if (current.autoResume) "オン" else "オフ")
    }
    ProfileSlot.entries.forEach { slot ->
        val profile = profiles[slot]
        Group("プロファイル ${slot.number}") {
            if (profile == null) {
                Item("現在の設定を保存", icon = R.drawable.ic_ui_shapes,
                    enabled = editable, action = { onSave(slot, false) },
                    iconColor = IosPalette.indigo(dark))
            } else {
                Item(profile.label.ifEmpty { "待機" }, "${profile.duration.seconds / 60}分",
                    icon = profile.icon.drawableId(), iconColor = Color.Black)
                Separator(withIcon = true)
                Item("自動復帰", if (profile.autoResume) "オン" else "オフ")
                Separator()
                Item(if (profile == current) "適用済み" else "適用", enabled = editable && profile != current,
                    action = { onApply(slot) })
                Separator()
                Item("現在の設定で上書き", enabled = editable && profile != current,
                    action = { pending = slot to false })
                Separator()
                Item("削除", enabled = editable, action = { pending = slot to true })
            }
        }
    }
    Footnote(if (editable) "保存・適用だけではアイランドは起動しません。ホームの開始から表示します。"
        else "Always-Onの停止中にプロファイルを変更できます。")
    val confirmation = pending
    if (confirmation != null) {
        val (slot, deleting) = confirmation
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(if (deleting) "プロファイルを削除しますか？" else "プロファイルを上書きしますか？") },
            text = { Text("プロファイル ${slot.number} の保存内容だけが変更されます。") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    if (editable) { if (deleting) onDelete(slot) else onSave(slot, true) }
                }, enabled = editable) {
                    Text(if (deleting) "削除" else "上書き", color = if (deleting) c.error else c.primary)
                }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("キャンセル") } }
        )
    }
}

@Composable
fun PreferencePage(page: String, mode: DisplayMode, idle: IdleSettings, glass: Boolean,
                   editable: Boolean, canSave: Boolean, setMode: (DisplayMode) -> Unit,
                   setDuration: (IdleDuration) -> Unit, setIcon: (IdleIcon) -> Unit,
                   setRestore: (Boolean) -> Unit, setGlass: (Boolean) -> Unit) {
    val dark = isSystemInDarkTheme()
    when (page) {
        "mode" -> {
            Group {
                Column(Modifier.selectableGroup()) {
                    DisplayMode.entries.forEachIndexed { i, value ->
                        if (i > 0) Separator(withIcon = true)
                        Item(value.title(), if (value == DisplayMode.STANDARD) "60秒" else "10〜60分",
                            icon = if (value == DisplayMode.STANDARD) R.drawable.ic_ui_smartphone else R.drawable.ic_ui_activity,
                            chosen = mode == value, enabled = editable, action = { setMode(value) },
                            iconColor = if (value == DisplayMode.STANDARD) IosPalette.indigo(dark) else IosPalette.blue(dark))
                    }
                }
            }
            Footnote("Standardは60秒、Always-Onは最大60分の表示を要求します。")
        }
        "duration" -> {
            Group {
                Column(Modifier.selectableGroup()) {
                    IdleDuration.entries.forEachIndexed { i, value ->
                        if (i > 0) Separator()
                        Item("${value.seconds / 60}分", chosen = idle.duration == value,
                            enabled = editable, action = { setDuration(value) })
                    }
                }
            }
            Footnote("実際の表示時間はHyperOSが決定します。")
        }
        "icons" -> {
            Group {
                Column(Modifier.selectableGroup()) {
                    IdleIcon.entries.forEachIndexed { i, value ->
                        if (i > 0) Separator(withIcon = true)
                        Item(value.label(), icon = value.drawableId(), chosen = idle.icon == value,
                            enabled = editable, action = { setIcon(value) }, iconColor = Color.Black)
                    }
                }
            }
        }
        "recovery" -> {
            Group { IosToggleRow("自動復帰", idle.autoResume, editable, setRestore) }
            Footnote("純正機能の終了後、設定した時間内で最大3回復帰します。")
        }
        "appearance" -> {
            Group { IosToggleRow("Liquid Glass", glass, canSave, setGlass) }
            Footnote("ナビゲーションの透明感を変更します。")
        }
    }
}

@Composable
fun DiagnosticsPage(state: ProbeRuntime.Snapshot, listenerGranted: Boolean?, observation: String, identity: BuildIdentity?,
                    packageName: String, refresh: () -> Unit, appNotifications: () -> Unit,
                    listenerSettings: () -> Unit, appInfo: () -> Unit, focusSettings: () -> Unit,
                    record: (Boolean) -> Unit, clear: () -> Unit) {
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
fun AboutPage(version: String) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf<String?>(null) }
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
