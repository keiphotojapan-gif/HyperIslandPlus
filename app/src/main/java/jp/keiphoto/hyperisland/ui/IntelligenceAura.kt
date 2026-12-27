package jp.keiphoto.hyperisland.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

enum class IntelligencePhase { IDLE, LISTENING, THINKING, SPEAKING }

private val colors = listOf(Color(0xFF64D8FF), Color(0xFF497CFF), Color(0xFF8E5AFF),
    Color(0xFFF36AB6), Color(0xFFFFA16D), Color(0xFF64D8FF))

@Composable
private fun auraMotion(phase: IntelligencePhase): androidx.compose.runtime.State<Float> {
    if (phase == IntelligencePhase.IDLE) return androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "intelligenceMotion")
    val motion = transition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(if (phase == IntelligencePhase.THINKING) 1600 else 2400, easing = LinearEasing)),
        label = "auraPhase")
    return motion
}

/** Drawn inside this Activity only; does not create an overlay or alter HyperOS. */
@Composable
fun IntelligenceEdge(phase: IntelligencePhase, microphoneLevel: Float, modifier: Modifier = Modifier) {
    val motion = auraMotion(phase)
    val strength by animateFloatAsState(
        when (phase) {
            IntelligencePhase.IDLE -> 0f
            IntelligencePhase.LISTENING -> .55f + .45f * microphoneLevel.coerceIn(0f, 1f)
            IntelligencePhase.THINKING -> .72f
            IntelligencePhase.SPEAKING -> .82f
        }, tween(180), label = "edgeStrength")
    Canvas(modifier) {
        if (strength <= .01f || size.minDimension <= 32.dp.toPx()) return@Canvas
        val shifted = List(6) { i ->
            val pos = (i % 5 + motion.value * 5) % 5
            val index = pos.toInt()
            lerp(colors[index], colors[index + 1], pos - index)
        }
        val brush = Brush.sweepGradient(shifted + shifted.first(), center = center)
        val inset = 13.dp.toPx()
        val rect = Size(size.width - inset * 2, size.height - inset * 2)
        for ((width, opacity) in listOf(26f to .035f, 18f to .06f, 11f to .12f, 5f to .35f, 2f to .85f)) {
            drawRoundRect(brush, topLeft = Offset(inset, inset), size = rect,
                cornerRadius = CornerRadius(28.dp.toPx()), alpha = strength * opacity,
                style = Stroke(width.dp.toPx()))
        }
    }
}

@Composable
fun IntelligenceOrb(phase: IntelligencePhase, microphoneLevel: Float, modifier: Modifier = Modifier) {
    val motion = auraMotion(phase)
    val strength by animateFloatAsState(
        if (phase == IntelligencePhase.LISTENING) microphoneLevel.coerceIn(0f, 1f)
        else if (phase == IntelligencePhase.IDLE) 0f else .55f,
        spring(.86f, 360f), label = "orbStrength")
    Canvas(modifier) {
        if (size.minDimension <= 0f) return@Canvas
        val r = size.minDimension * .35f
        val wave = if (phase == IntelligencePhase.IDLE) 0f else sin(motion.value * 2f * PI).toFloat()
        val radius = r * (1f + .16f * strength + .045f * wave)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF6E82FF).copy(alpha = .38f), Color.Transparent),
            center = center, radius = r * 1.45f), radius = r * 1.45f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB7F5FF), Color(0xFF4489FF),
            Color(0xFF7B56E8), Color(0xFF282C62)), center = Offset(center.x - r*.38f, center.y - r*.36f),
            radius = radius * 1.45f), radius = radius)
        for (i in 0..2) {
            val angle = motion.value * 2 * PI + i * 2 * PI / 3
            val point = Offset(center.x + (sin(angle) * r * .36).toFloat(),
                center.y + (sin(angle + PI/2) * r * .32).toFloat())
            drawCircle(Brush.radialGradient(listOf(colors[i*2].copy(alpha=.55f), Color.Transparent),
                center = point, radius = r*.6f), radius = r*.6f, center = point)
        }
    }
}
