package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import jp.keiphoto.hyperisland.R
import jp.keiphoto.hyperisland.core.LiveLabel

/** Editing never posts a notification. The saved value is captured only at the next manual start. */
@Composable
fun LiveLabelPage(savedLabel: String, editable: Boolean, onSave: (String) -> Unit) {
    val c = MaterialTheme.colorScheme
    var draft by rememberSaveable(savedLabel) { mutableStateOf(savedLabel) }
    val normalized = LiveLabel.normalize(draft)
    val dirty = normalized != savedLabel
    val count = draft.trim().codePointCount(0, draft.trim().length)
    Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(26.dp),
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.fillMaxWidth().background(Color.Black, CircleShape).heightIn(min = 48.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(normalized?.ifEmpty { "待機" } ?: "待機", color = Color.White,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("表示イメージ", color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("メッセージ", Modifier.padding(horizontal = 16.dp),
            color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
        Surface(color = c.surface, contentColor = c.onSurface, shape = IosContinuousShape(24.dp),
            modifier = Modifier.fillMaxWidth()) {
            BasicTextField(
                value = draft, onValueChange = { draft = it }, enabled = editable, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.onSurface),
                cursorBrush = SolidColor(c.primary), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().testTag("live_label_input"),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 14.dp),
                        contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) Text("例：撮影中", color = c.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge)
                        inner()
                    }
                }
            )
        }
        Text(if (normalized == null) "12文字以内の1行にしてください" else "$count / ${LiveLabel.MAX_CODE_POINTS}",
            Modifier.padding(horizontal = 16.dp), color = if (normalized == null) c.error else c.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
    }
    IosActionButton("保存", R.drawable.ic_ui_check, editable && dirty && normalized != null,
        true, { normalized?.let(onSave) }, Modifier.fillMaxWidth())
    Text("Always-Onの次回開始時に反映します。空欄で標準の「待機」に戻ります。",
        Modifier.padding(horizontal = 16.dp), color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    Text("通知に表示される可能性があります。個人情報や秘密の内容は入力しないでください。実際の表示範囲はHyperOSが決定します。",
        Modifier.padding(horizontal = 16.dp), color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    if (!editable) Text("表示停止後に変更できます。", Modifier.padding(horizontal = 16.dp),
        color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}
