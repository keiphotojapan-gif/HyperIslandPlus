package jp.keiphoto.hyperisland.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.liquiddroid.portable.RuneBackdrop
import dev.liquiddroid.portable.runeGlass
import jp.keiphoto.hyperisland.R

/** App-owned continuous-corner approximation, not Apple's proprietary shape implementation. */
class IosContinuousShape(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = with(density) { radius.toPx() }.coerceIn(0f, minOf(w,h)/2f)
        val k = r * .70f
        return Outline.Generic(Path().apply {
            moveTo(r, 0f); lineTo(w-r, 0f)
            cubicTo(w-r+k, 0f, w, r-k, w, r)
            lineTo(w, h-r); cubicTo(w, h-r+k, w-r+k, h, w-r, h)
            lineTo(r, h); cubicTo(r-k, h, 0f, h-r+k, 0f, h-r)
            lineTo(0f, r); cubicTo(0f, r-k, r-k, 0f, r, 0f)
            close()
        })
    }
}

/** Publicly documented Glasmio reference geometry; independent host implementation. */
object IosSwitchGeometry {
    const val TRACK_WIDTH = 63f
    const val TRACK_HEIGHT = 28f
    const val THUMB_WIDTH = 37f
    const val THUMB_HEIGHT = 24f
    const val INSET = 2f
    const val TRAVEL = TRACK_WIDTH - THUMB_WIDTH - INSET * 2f
    fun dragFraction(start: Float, deltaDp: Float) = (start + deltaDp / TRAVEL).coerceIn(0f, 1f)
    fun selected(fraction: Float) = fraction >= .5f
}

@Composable
fun IosToggleRow(title: String, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var drag by remember(checked, enabled) { mutableStateOf<Float?>(null) }
    val latestChange by rememberUpdatedState(change)
    val latestChecked by rememberUpdatedState(checked)
    val fraction by animateFloatAsState(if (checked) 1f else 0f,
        spring(dampingRatio = .82f, stiffness = 500f), label = "switchPosition")
    val pos = (drag ?: fraction).coerceIn(0f, 1f)
    val color = androidx.compose.ui.graphics.lerp(
        if (dark) Color(0xFF545456) else Color(0xFFD1D1D6), IosPalette.green(dark), pos
    )
    val stretch by animateFloatAsState(if (pressed || drag != null) 2f else 0f,
        spring(dampingRatio = .8f, stiffness = 650f), label = "switchPress")
    Row(Modifier.fillMaxWidth().testTag("ios_toggle_row").toggleable(
        value = checked, enabled = enabled, role = Role.Switch,
        interactionSource = interaction, indication = null, onValueChange = change
    ).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium, color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant)
        Box(Modifier.testTag("ios_toggle_track").size(width = IosSwitchGeometry.TRACK_WIDTH.dp, height = 44.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .5f }
            .pointerInput(enabled, checked, rtl, density) {
                if (enabled) detectHorizontalDragGestures(
                    onDragStart = { drag = if (latestChecked) 1f else 0f },
                    onHorizontalDrag = { event, amount ->
                        event.consume()
                        val delta = with(density) { amount.toDp().value } * if (rtl) -1 else 1
                        drag = IosSwitchGeometry.dragFraction(drag ?: if (latestChecked) 1f else 0f, delta)
                    },
                    onDragCancel = { drag = null },
                    onDragEnd = {
                        val next = IosSwitchGeometry.selected(drag ?: if (latestChecked) 1f else 0f)
                        drag = null
                        if (next != latestChecked) latestChange(next)
                    }
                )
            }, contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(IosSwitchGeometry.TRACK_HEIGHT.dp)
                .clip(CircleShape).background(color)) {
                val thumbWidth = IosSwitchGeometry.THUMB_WIDTH + stretch.coerceIn(0f, 2f)
                val travel = IosSwitchGeometry.TRACK_WIDTH - thumbWidth - IosSwitchGeometry.INSET*2
                Box(Modifier.align(Alignment.CenterStart)
                    .offset(x = (IosSwitchGeometry.INSET + travel * pos).dp)
                    .size(thumbWidth.dp, IosSwitchGeometry.THUMB_HEIGHT.dp)
                    .clip(CircleShape).background(Color.White))
            }
        }
    }
}

@Composable
fun IosActionButton(title: String, icon: Int, enabled: Boolean, prominent: Boolean,
                    onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) .96f else 1f,
        spring(dampingRatio = .8f, stiffness = 500f), label = "buttonPress")
    val bg = if (!enabled) c.surfaceVariant else if (prominent) IosPalette.prominent(dark) else c.surfaceVariant
    val fg = if (!enabled) c.onSurfaceVariant else if (prominent) c.onPrimary else c.onSurface
    Row(modifier.testTag("ios_action").graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else .55f }
        .clip(CircleShape).background(bg).clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick)
        .heightIn(min = 50.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, color = fg, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun IosNavigationBar(title: String, back: () -> Unit, backdrop: RuneBackdrop?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .92f else 1f,
        spring(dampingRatio = .8f, stiffness = 600f), label = "backPress")
    Box(modifier.fillMaxWidth().heightIn(min = 60.dp).background(c.background.copy(alpha = .94f))
        .padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(title, Modifier.padding(horizontal = 58.dp), style = MaterialTheme.typography.titleMedium,
            color = c.onBackground, fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Box(Modifier.align(Alignment.CenterStart).testTag("ios_back").size(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (backdrop != null) Modifier.runeGlass(backdrop, RoundedCornerShape(22.dp),
                c.surface.copy(alpha = .78f), c.surface, 5.dp)
                else Modifier.clip(CircleShape).background(c.surface))
            .clickable(source, null, role = Role.Button, onClick = back), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_ui_chevron_right), contentDescription = "戻る",
                tint = c.onSurface, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = 180f })
        }
    }
}
