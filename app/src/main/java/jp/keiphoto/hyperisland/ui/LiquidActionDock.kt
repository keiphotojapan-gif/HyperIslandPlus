package jp.keiphoto.hyperisland.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.liquiddroid.portable.RuneBackdrop
import dev.liquiddroid.portable.runeGlass

/** A real LiquidDroid portable lens, kept outside its backdrop source.
 *  Standard Material controls preserve their semantics and existing callbacks.
 */
@Composable
fun LiquidActionDock(
    backdrop: RuneBackdrop?,
    modeLabel: String,
    canStart: Boolean,
    canStop: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surface = MaterialTheme.colorScheme.surface
    Column(
        modifier = modifier.runeGlass(
            backdrop = backdrop,
            shape = RoundedCornerShape(28.dp),
            tint = surface.copy(alpha = .78f),
            fallback = surface,
            blur = 18.dp
        ).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(modeLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onStart, enabled = canStart, modifier = Modifier.weight(1.45f).heightIn(min = 48.dp)) {
                Text("表示を開始")
            }
            OutlinedButton(onClick = onStop, enabled = canStop, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("停止")
            }
        }
    }
}
