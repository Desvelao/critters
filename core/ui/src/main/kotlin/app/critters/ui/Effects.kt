package app.critters.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.critters.sim.Season
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SparkleColors = listOf(Color(0xFFFFD166), Color(0xFFFF8FB1), Color(0xFF8FD3FF), Color(0xFFB5E48C))

/** A burst of stars when something big happens, such as hatching or growing up. */
@Composable
fun Sparkles(trigger: Int, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val progress = remember0()
    LaunchedEffect(trigger) {
        if (trigger > 0 && !reduced) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1300, easing = LinearEasing))
        }
    }
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val c = Offset(size.width / 2, size.height / 2)
        val reach = size.minDimension * 0.48f * p
        for (i in 0 until 14) {
            val a = 2 * PI * i / 14
            val at = Offset(c.x + cos(a).toFloat() * reach, c.y + sin(a).toFloat() * reach)
            drawCircle(SparkleColors[i % SparkleColors.size].copy(alpha = 1f - p), radius = 9f * (1f - p * 0.5f), center = at)
        }
    }
}

@Composable
private fun remember0() = remember { Animatable(0f) }

private fun glyph(season: Season) = when (season) {
    Season.Spring -> "🌸"
    Season.Summer -> "🦋"
    Season.Autumn -> "🍂"
    Season.Winter -> "❄"
}

/** Gently drifting seasonal decoration (petals, butterflies, leaves, snow). Still when animations are off. */
@Composable
fun SeasonOverlay(season: Season, modifier: Modifier = Modifier) {
    if (rememberReducedMotion()) return
    val measurer = rememberTextMeasurer()
    val t = rememberInfiniteTransition(label = "season")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart), label = "fall")
    val text = glyph(season)
    Canvas(modifier) {
        for (i in 0 until 6) {
            val offset = (phase + i / 6f) % 1f
            val x = size.width * (0.08f + 0.84f * ((i * 0.37f) % 1f)) + sin((offset * 2 * PI + i).toFloat()) * 18f
            val y = size.height * offset - 24f
            drawText(measurer, text, Offset(x, y), style = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, color = Color.White.copy(alpha = 0.85f)))
        }
    }
}
